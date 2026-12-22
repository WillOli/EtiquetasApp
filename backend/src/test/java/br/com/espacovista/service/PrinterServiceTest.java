package br.com.espacovista.service;

import br.com.espacovista.model.*;
import org.junit.jupiter.api.Test;
import javax.print.*;
import javax.print.attribute.standard.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PrinterServiceTest {
    private PrintService printer(String name) {
        PrintService p = mock(PrintService.class); when(p.getName()).thenReturn(name); return p;
    }
    private ProductionRequest valid() {
        ProductionRequest r = new ProductionRequest(); r.setProductName("Café"); r.setQuantity(3);
        r.setDataPreparacao("2026-10-02"); r.setDataValidade("2099-10-02");
        r.setHorarioPreparo("10:00"); r.setHorarioDescarte("12:00"); r.setLabelType(PrintRequest.LabelType.SIXTY_TWO_MM); return r;
    }
    @Test void selectsConfiguredPrinterEvenWhenAnotherIsFirst() throws Exception {
        PrintService zebra = printer("Zebra"); PrinterService.Sender sender = mock(PrinterService.Sender.class);
        PrinterService service = new PrinterService(() -> "Zebra", () -> new PrintService[]{printer("Office"), zebra}, sender);
        service.printProductionLabel(valid());
        verify(sender).send(eq(zebra), argThat(zpl -> zpl.split("\\^XA", -1).length == 4 && zpl.contains("Café")));
    }
    @Test void missingOrBlankPrinterDoesNotSend() {
        for (String name : new String[]{"", "missing"}) {
            PrinterService.Sender sender = mock(PrinterService.Sender.class);
            PrinterService service = new PrinterService(() -> name, () -> new PrintService[]{printer("Office")}, sender);
            assertThrows(PrinterService.PrinterServiceException.class, () -> service.printProductionLabel(valid()));
            verifyNoInteractions(sender);
        }
    }
    @Test void acceptsInternalCupsQueueName() {
        PrintService p = printer("Nome amigável");
        when(p.getAttribute(PrinterName.class)).thenReturn(new PrinterName("Zebra_internal", null));
        assertSame(p, new PrinterService(() -> "Zebra_internal", () -> new PrintService[]{p}, null).selectPrinter());
    }
    @Test void stoppedOrRejectingPrinterDoesNotSend() {
        PrintService p = printer("Zebra"); PrinterService.Sender sender = mock(PrinterService.Sender.class);
        PrinterService service = new PrinterService(() -> "Zebra", () -> new PrintService[]{p}, sender);
        when(p.getAttribute(PrinterState.class)).thenReturn(PrinterState.STOPPED);
        assertThrows(PrinterService.PrinterServiceException.class, () -> service.printProductionLabel(valid()));
        when(p.getAttribute(PrinterState.class)).thenReturn(PrinterState.IDLE);
        when(p.getAttribute(PrinterIsAcceptingJobs.class)).thenReturn(PrinterIsAcceptingJobs.NOT_ACCEPTING_JOBS);
        assertThrows(PrinterService.PrinterServiceException.class, () -> service.printProductionLabel(valid()));
        verifyNoInteractions(sender);
    }
    @Test void retainsCauseAndInterruptFlag() {
        PrintService p = printer("Zebra"); InterruptedException cause = new InterruptedException("transport");
        PrinterService service = new PrinterService(() -> "Zebra", () -> new PrintService[]{p}, (printer, zpl) -> { throw cause; });
        try {
            var failure = assertThrows(PrinterService.PrinterServiceException.class, () -> service.printProductionLabel(valid()));
            assertSame(cause, failure.getCause()); assertTrue(Thread.currentThread().isInterrupted());
        } finally { Thread.interrupted(); }
    }
    @Test void invalidProductionNeverTouchesPrinter() {
        ProductionRequest r = valid(); r.setLabelType(null);
        PrinterService.Sender sender = mock(PrinterService.Sender.class);
        PrinterService service = new PrinterService(() -> { fail("Printer should not be looked up"); return ""; }, () -> new PrintService[0], sender);
        assertThrows(br.com.espacovista.validation.RequestValidationException.class, () -> service.printProductionLabel(r)); verifyNoInteractions(sender);
    }
    private PrintRequest simple(int quantity, PrintRequest.LabelType type) {
        PrintRequest r = new PrintRequest(); r.setText("Pão"); r.setSetor("Cozinha"); r.setQuantity(quantity);
        r.setDataFabricacao("2026-10-02"); r.setDataValidade("2099-10-02"); r.setLabelType(type); return r;
    }
    @Test void reservesOneRegistrationPerPhysicalLabelAndRecordsTheRange() {
        PrintService p = printer("Zebra");
        for (int quantity : new int[]{1, 2, 3}) for (var type : PrintRequest.LabelType.values()) {
            int physical = type.isDoubleLabel() ? quantity * 2 : quantity;
            var sent = new java.util.ArrayList<String>(); var records = new java.util.ArrayList<PrintRecord>();
            try (var sequence = mockStatic(SequenceManager.class)) {
                sequence.when(() -> SequenceManager.getNextSequenceAndIncrement(physical)).thenReturn(100L);
                new PrinterService(() -> "Zebra", () -> new PrintService[]{p}, (target, zpl) -> sent.add(zpl), records::add)
                        .printLabels(simple(quantity, type));
                sequence.verify(() -> SequenceManager.getNextSequenceAndIncrement(physical));
            }
            for (int i = 0; i < physical; i++) assertTrue(sent.get(0).contains(String.format("REG.: %05d", 100 + i)));
            assertEquals(1, records.size());
            assertEquals(100L, records.get(0).firstRegistration());
            assertEquals(100L + physical - 1, records.get(0).lastRegistration());
            assertTrue(records.get(0).sent());
        }
    }
    @Test void failedSendIsRecordedAsNotSent() {
        PrintService p = printer("Zebra"); var records = new java.util.ArrayList<PrintRecord>();
        PrinterService service = new PrinterService(() -> "Zebra", () -> new PrintService[]{p},
                (target, zpl) -> { throw new java.io.IOException("offline"); }, records::add);
        assertThrows(PrinterService.PrinterServiceException.class, () -> service.printProductionLabel(valid()));
        assertEquals(1, records.size()); assertFalse(records.get(0).sent()); assertNull(records.get(0).firstRegistration());
    }
    @Test void historyFailureDoesNotLookLikeAPrintFailure() {
        PrintService p = printer("Zebra"); var sent = new java.util.ArrayList<String>();
        PrinterService service = new PrinterService(() -> "Zebra", () -> new PrintService[]{p}, (target, zpl) -> sent.add(zpl),
                record -> { throw new IllegalStateException("disk full"); });
        assertDoesNotThrow(() -> service.printProductionLabel(valid()));
        assertEquals(1, sent.size());
    }
    @Test void sequenceFailurePreventsAnySend() {
        PrintService p = printer("Zebra"); PrinterService.Sender sender = mock(PrinterService.Sender.class);
        PrintRequest r = new PrintRequest(); r.setText("Pão"); r.setSetor("Cozinha"); r.setQuantity(1);
        r.setDataFabricacao("2026-10-02"); r.setDataValidade("2099-10-02"); r.setLabelType(PrintRequest.LabelType.SIXTY_TWO_MM);
        try (var sequence = mockStatic(SequenceManager.class)) {
            sequence.when(() -> SequenceManager.getNextSequenceAndIncrement(1)).thenThrow(new SequenceException("disk failure"));
            assertThrows(SequenceException.class, () -> new PrinterService(() -> "Zebra", () -> new PrintService[]{p}, sender).printLabels(r));
            verifyNoInteractions(sender);
        }
    }
    private static FreeLabelRequest free(PrintRequest.LabelType type, FreeLabelRequest.Element... elements) {
        FreeLabelRequest r = new FreeLabelRequest(); r.setQuantity(2); r.setLabelType(type);
        r.setElements(java.util.Arrays.asList(elements)); return r;
    }
    private static FreeLabelRequest.Element text(String text, double size) {
        return new FreeLabelRequest.Element("text", text, 2, 2, 36, 5, size, "0", "left", false, 2);
    }
    private static FreeLabelRequest.Element shape(String type, double width, double height, int thickness) {
        return new FreeLabelRequest.Element(type, null, 2, 10, width, height, 0, null, null, false, thickness);
    }
    @Test void freeLabelReachesThePrinterInEveryFormatWithoutUsingRegistrations() {
        PrintService p = printer("Zebra");
        for (var type : PrintRequest.LabelType.values()) {
            if (type == PrintRequest.LabelType.DOUBLE_25X25) continue; // Formato antigo, fora da tela: o desenho não cabe.
            var sent = new java.util.ArrayList<String>(); var records = new java.util.ArrayList<PrintRecord>();
            try (var sequence = mockStatic(SequenceManager.class)) {
                new PrinterService(() -> "Zebra", () -> new PrintService[]{p}, (target, zpl) -> sent.add(zpl), records::add)
                        .printFreeLabel(free(type, text("FESTA {hoje}", 3), shape("hline", 30, 0, 2)));
                sequence.verifyNoInteractions();
            }
            assertEquals(1, sent.size());
            assertTrue(sent.get(0).startsWith("^XA") && sent.get(0).contains("FESTA ") && sent.get(0).contains("^GB"), type.name());
            assertFalse(sent.get(0).contains("{hoje}"), "A data deve ser preenchida na impressão");
            PrintRecord record = records.get(0);
            assertEquals(LabelModule.FREE, record.module()); assertEquals(type, record.labelType()); assertEquals(2, record.quantity());
            assertNull(record.firstRegistration()); assertTrue(record.sent());
            assertTrue(record.requestJson().contains("FESTA {hoje}"), "O histórico guarda o texto original");
        }
    }
    @Test void invalidFreeLabelsNeverReachThePrinter() {
        PrinterService.Sender sender = mock(PrinterService.Sender.class);
        PrinterService service = new PrinterService(() -> "Zebra", () -> new PrintService[]{printer("Zebra")}, sender);
        var type = PrintRequest.LabelType.STANDARD;
        for (FreeLabelRequest r : new FreeLabelRequest[]{free(type), free(type, text("", 3)), free(type, text("Oi", 1)),
                free(type, text("Oi", 21)), free(type, text("x".repeat(121), 3)), free(type, text("PROMOÇÃO DE SEXTA", 15)),
                free(type, shape("hline", 0.1, 0, 2)), free(type, shape("vline", 0, 0.1, 2)), free(type, shape("box", 10, 5, 0)),
                free(type, shape("box", 10, 5, 17)), free(type, shape("box", 60, 5, 2)), free(type, shape("circle", 10, 5, 2)),
                free(type, (FreeLabelRequest.Element) null),
                free(type, java.util.Collections.nCopies(21, text("Oi", 3)).toArray(new FreeLabelRequest.Element[0]))})
            assertThrows(br.com.espacovista.validation.RequestValidationException.class, () -> service.printFreeLabel(r));
        verifyNoInteractions(sender);
    }
    @Test void validityAndImmediateConsumptionReachThePrinterAndTheHistory() {
        PrintService p = printer("Zebra"); var sent = new java.util.ArrayList<String>(); var records = new java.util.ArrayList<PrintRecord>();
        PrinterService service = new PrinterService(() -> "Zebra", () -> new PrintService[]{p}, (target, zpl) -> sent.add(zpl), records::add);
        for (var type : PrintRequest.LabelType.values()) {
            ValidadePrintRequest validity = new ValidadePrintRequest(); validity.setProductName("Molho"); validity.setQuantity(1);
            validity.setDataFabricacao("2026-10-01"); validity.setDataAbertura("2026-10-02"); validity.setDataValidade("2099-10-02");
            validity.setLabelType(type); service.printValidadeLabel(validity);
            ImmediateConsumptionRequest immediate = new ImmediateConsumptionRequest(); immediate.setProductName("Bolo"); immediate.setQuantity(1);
            immediate.setDataFabricacao("2026-10-02"); immediate.setValidade("2099-10-02");
            immediate.setLabelType(type); service.printImmediateConsumptionLabel(immediate);
        }
        assertEquals(2 * PrintRequest.LabelType.values().length, sent.size());
        for (int i = 0; i < sent.size(); i++) {
            assertTrue(sent.get(i).toUpperCase().contains(i % 2 == 0 ? "MOLHO" : "BOLO"));
            assertEquals(i % 2 == 0 ? LabelModule.VALIDITY : LabelModule.IMMEDIATE_CONSUMPTION, records.get(i).module());
        }
    }
}
