package br.com.espacovista.service.layout;

import br.com.espacovista.model.FreeLabelRequest;
import br.com.espacovista.model.FreeLabelRequest.Element;
import br.com.espacovista.model.PrintRequest.LabelType;
import br.com.espacovista.validation.PrintRequestValidator;
import br.com.espacovista.validation.RequestValidationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FreeLabelRendererTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 30, 9, 5);

    private static Element text(String text, double x, double y, double width, double size) {
        return new Element("text", text, x, y, width, 0, size, "0", "left", false, 0);
    }

    private static FreeLabelRequest request(LabelType type, Element... elements) {
        FreeLabelRequest request = new FreeLabelRequest();
        request.setLabelType(type); request.setQuantity(1); request.setElements(new ArrayList<>(List.of(elements)));
        return request;
    }

    @Test void everythingPrintsExactlyWhereTheUserPlacedIt() {
        String zpl = FreeLabelRenderer.render(request(LabelType.SIXTY_TWO_MM,
                text("Promoção", 10, 5, 40, 4),
                new Element("hline", null, 2, 12, 76, 0, 0, null, null, false, 4),
                new Element("vline", null, 60, 2, 0, 20, 0, null, null, false, 2),
                new Element("box", null, 1, 1, 78, 23, 0, null, null, false, 8)), NOW);
        assertTrue(zpl.contains("^PW640\n^LL200\n^LH0,0^LS0^LT8"), zpl);
        assertTrue(zpl.contains("^FO80,40^A0N,32,32^FB320,1,0,L,0^FDPromoção^FS"), zpl);
        assertTrue(zpl.contains("^FO16,96^GB608,4,4^FS"), zpl);
        assertTrue(zpl.contains("^FO480,16^GB2,160,2^FS"), zpl);
        assertTrue(zpl.contains("^FO8,8^GB624,184,8^FS"), zpl);
    }

    @Test void doubleLabelRepeatsTheDesignAndQuantityRepeatsThePage() {
        FreeLabelRequest request = request(LabelType.STANDARD, text("Oi", 2, 3, 30, 3));
        request.setQuantity(3);
        String zpl = FreeLabelRenderer.render(request, NOW);
        assertEquals(4, zpl.split("\\^XA", -1).length);
        assertTrue(zpl.contains("^PW664") && zpl.contains("^LT14") && zpl.contains("^FO16,24") && zpl.contains("^FO360,24"), zpl);
    }

    @Test void datesAndTimeAreFilledWhenPrinting() {
        assertEquals("Fab. 30/12/2026 Val. 02/01/2027 às 09:05",
                FreeLabelRenderer.resolve("Fab. {hoje} Val. {HOJE + 3} às {hora}", NOW));
        assertEquals("{ontem} {hoje-1}", FreeLabelRenderer.resolve("{ontem} {hoje-1}", NOW));
    }

    @Test void userTextNeverBecomesPrinterCommand() {
        String zpl = FreeLabelRenderer.render(request(LabelType.SINGLE_25X50, text("A^XZ~JR\\&\nB", 1, 1, 45, 3)), NOW);
        assertTrue(zpl.contains("^FDA XZ JR & B^FS"), zpl);
        assertEquals(2, zpl.split("\\^XZ", -1).length);
    }

    @Test void boldRepeatsTheTextAndBitmapFontsKeepTheirProportion() {
        String bold = FreeLabelRenderer.render(request(LabelType.SINGLE_25X50,
                new Element("text", "Oi", 1, 1, 40, 0, 6, "0", "center", true, 0)), NOW);
        assertTrue(bold.contains("^FO8,8^A0N,48,48") && bold.contains("^FO10,8^A0N,48,48"), bold);
        String compact = FreeLabelRenderer.render(request(LabelType.SINGLE_25X50,
                new Element("text", "Oi", 1, 1, 40, 0, 3, "A", "left", false, 0)), NOW);
        assertTrue(compact.contains("^AAN,27,15"), compact);
    }

    @Test void whatWouldBeCutIsShownInThePreviewAndRefusedWhenPrinting() {
        FreeLabelRequest tall = request(LabelType.SINGLE_25X50, text("Texto que ocupa várias linhas nesta etiqueta", 1, 15, 20, 5));
        PrintRequestValidator.validatePreview(tall);
        assertTrue(FreeLabelRenderer.place(tall, NOW).items().get(0).overflow());
        assertTrue(assertThrows(RequestValidationException.class, () -> PrintRequestValidator.validate(tall)).getMessage().contains("não cabe"));
        FreeLabelRequest outside = request(LabelType.SINGLE_25X50, text("Oi", 40, 1, 20, 3));
        assertThrows(RequestValidationException.class, () -> PrintRequestValidator.validate(outside));
    }

    @Test void emptyAndInvalidDesignsAreRefused() {
        assertRefused(request(LabelType.SINGLE_25X50));
        assertRefused(request(LabelType.SINGLE_25X50, text("  ", 1, 1, 20, 3)));
        assertRefused(request(LabelType.SINGLE_25X50, text("x".repeat(121), 1, 1, 20, 3)));
        assertRefused(request(LabelType.SINGLE_25X50, text("Oi", 1, 1, 20, 0.5)));
        assertRefused(request(LabelType.SINGLE_25X50, text("Oi", Double.NaN, 1, 20, 3)));
        assertRefused(request(LabelType.SINGLE_25X50, new Element("image", "x", 1, 1, 5, 5, 3, "0", "left", false, 2)));
        assertRefused(request(LabelType.SINGLE_25X50, new Element("box", null, 1, 1, 5, 5, 0, null, null, false, 0)));
        assertRefused(request(LabelType.SINGLE_25X50, Collections.nCopies(21, text("Oi", 1, 1, 20, 3)).toArray(Element[]::new)));
        assertRefused(request(null, text("Oi", 1, 1, 20, 3)));
        FreeLabelRequest missing = request(LabelType.SINGLE_25X50); missing.setElements(null); assertRefused(missing);
        FreeLabelRequest hole = request(LabelType.SINGLE_25X50); hole.getElements().add(null); assertRefused(hole);
        FreeLabelRequest many = request(LabelType.SINGLE_25X50, text("Oi", 1, 1, 20, 3)); many.setQuantity(51); assertRefused(many);
    }

    @Test void historyNameComesFromTheFirstTextWhenTheUserGivesNone() {
        FreeLabelRequest request = request(LabelType.SINGLE_25X50, text("Festa junina", 1, 1, 40, 3));
        PrintRequestValidator.validate(request);
        assertEquals("Festa junina", request.getTitle());
        request.setTitle("Minha etiqueta");
        PrintRequestValidator.validate(request);
        assertEquals("Minha etiqueta", request.getTitle());
    }

    private static void assertRefused(FreeLabelRequest request) {
        assertThrows(RequestValidationException.class, () -> PrintRequestValidator.validate(request));
    }
}
