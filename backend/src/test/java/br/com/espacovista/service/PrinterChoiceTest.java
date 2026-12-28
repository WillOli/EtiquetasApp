package br.com.espacovista.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.print.PrintService;
import javax.print.attribute.standard.PrinterName;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PrinterChoiceTest {
    @TempDir Path dir;

    private PrintService printer(String name) {
        PrintService p = mock(PrintService.class); when(p.getName()).thenReturn(name); return p;
    }

    @Test void savedChoiceWinsOverConfigurationAndSurvivesRestart() {
        PrintService zebra = printer("ZDesigner ZD230"), cupom = printer("EPSON TM-T20");
        Path file = dir.resolve("data/impressora.txt");
        PrinterChoice choice = new PrinterChoice(file, () -> "Antiga", () -> new PrintService[]{cupom, zebra}, () -> cupom);
        assertEquals("ZDesigner ZD230", choice.current());
        choice.choose(" ZDesigner ZD230 ");
        assertEquals("ZDesigner ZD230", new PrinterChoice(file, () -> "Antiga", () -> new PrintService[0], () -> null).current());
        var listed = choice.available();
        assertTrue(listed.get(0).systemDefault());
        assertFalse(listed.get(0).selected());
        assertTrue(listed.get(1).selected());
    }

    @Test void neverChangesTheSystemDefault() {
        PrintService zebra = printer("Zebra"), cupom = printer("Cupom");
        PrinterChoice choice = new PrinterChoice(dir.resolve("impressora.txt"), () -> "",
                () -> new PrintService[]{cupom, zebra}, () -> cupom);
        choice.choose("Zebra");
        assertTrue(choice.available().stream().anyMatch(p -> p.name().equals("Cupom") && p.systemDefault() && !p.selected()));
        verify(cupom, never()).createPrintJob();
        verify(zebra, never()).createPrintJob();
    }

    @Test void rejectsUnknownOrBlankNamesWithoutWriting() {
        Path file = dir.resolve("impressora.txt");
        PrinterChoice choice = new PrinterChoice(file, () -> "", () -> new PrintService[]{printer("Laser")}, () -> null);
        for (String name : new String[]{null, "", "  ", "Outra", "Laser\nX"})
            assertThrows(IllegalArgumentException.class, () -> choice.choose(name), String.valueOf(name));
        assertFalse(Files.exists(file));
        assertEquals("", choice.current());
    }

    @Test void internalQueueNameMarksTheSelection() {
        PrintService p = printer("Nome amigável");
        when(p.getAttribute(PrinterName.class)).thenReturn(new PrinterName("Zebra_internal", null));
        PrinterChoice choice = new PrinterChoice(dir.resolve("x.txt"), () -> "Zebra_internal", () -> new PrintService[]{p}, () -> null);
        assertTrue(choice.available().get(0).selected());
    }

    @Test void findsTheZebraByDriverAndIgnoresTheDefault() {
        PrintService cupom = printer("EPSON TM-T20X"), zebra = printer("ZDesigner ZD230-203dpi ZPL");
        PrinterChoice choice = new PrinterChoice(dir.resolve("impressora.txt"), () -> "Zebra_do_Mac",
                () -> new PrintService[]{cupom, zebra}, () -> cupom);
        assertEquals("ZDesigner ZD230-203dpi ZPL", choice.current());
        assertTrue(choice.automatic());
        choice.choose("EPSON TM-T20X");
        assertEquals("EPSON TM-T20X", choice.current());
        assertFalse(choice.automatic());
    }

    @Test void twoZebrasOrNoneMeanTheOperatorChooses() {
        PrinterChoice two = new PrinterChoice(dir.resolve("a.txt"), () -> "",
                () -> new PrintService[]{printer("ZDesigner A"), printer("ZDesigner B")}, () -> null);
        assertEquals("", two.current());
        PrinterChoice none = new PrinterChoice(dir.resolve("b.txt"), () -> "Configurada",
                () -> new PrintService[]{printer("EPSON")}, () -> null);
        assertEquals("Configurada", none.current());
        assertFalse(none.automatic());
    }
}
