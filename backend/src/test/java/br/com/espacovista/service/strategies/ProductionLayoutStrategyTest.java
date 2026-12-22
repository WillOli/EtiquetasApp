package br.com.espacovista.service.strategies;

import br.com.espacovista.model.ProductionRequest;
import br.com.espacovista.model.PrintRequest;
import org.junit.jupiter.api.Test;
import br.com.espacovista.service.strategies.ProductionLayoutStrategy;

import static org.junit.jupiter.api.Assertions.*;

public class ProductionLayoutStrategyTest {

    @Test
    public void testGenerateZplForProductionLabel() {
        ProductionRequest request = new ProductionRequest();
        request.setProductName("Frango Picado Temperado");
        request.setDataPreparacao("2026-08-31");
        request.setHorarioPreparo("14:30");
        request.setHorarioDescarte("18:30");
        request.setDataValidade("2026-09-05");
        request.setQuantity(1);
        request.setLabelType(PrintRequest.LabelType.SIXTY_TWO_MM);

        ProductionLayoutStrategy strategy = new ProductionLayoutStrategy(request);
        String zpl = strategy.generateZpl();

        assertNotNull(zpl);
        assertTrue(zpl.contains("^XA"));
        assertTrue(zpl.contains("^PW640"));
        assertTrue(zpl.contains("^LL200"));
        assertTrue(zpl.contains("ETIQUETA DE PRODUÇÃO"));
        assertTrue(zpl.contains("Produto: Frango Picado Temperado"));
        assertTrue(zpl.contains("Data Prep: 31/08/2026"));
        assertTrue(zpl.contains("Validade: 05/09/2026"));
        assertTrue(zpl.contains("Hora Prep: 14h 30min"));
        assertTrue(zpl.contains("Descarte: 18h 30min"));
        assertTrue(zpl.contains("^XZ"));
    }

    @Test
    public void doubleSquareKeepsTheProductInsideItsOwnRows() {
        ProductionRequest request = new ProductionRequest();
        request.setProductName("Frango Picado Temperado");
        request.setDataPreparacao("2026-08-31");
        request.setHorarioPreparo("14:30");
        request.setHorarioDescarte("18:30");
        request.setDataValidade("2026-09-05");
        request.setQuantity(1);
        request.setLabelType(PrintRequest.LabelType.DOUBLE_25X25);

        String zpl = new ProductionLayoutStrategy(request).generateZpl();
        java.util.regex.Matcher product = java.util.regex.Pattern
                .compile("\\^FO24,39\\^A0N,(\\d+),\\1\\^FB152,(\\d+),0,C,0\\^FDProduto: Frango Picado Temperado\\^FS")
                .matcher(zpl);
        java.util.regex.Matcher next = java.util.regex.Pattern
                .compile("\\^FO24,70\\^A0N,(\\d+),\\1\\^FB152,1,0,C,0\\^FDPrep\\.: 31/08/2026\\^FS")
                .matcher(zpl);

        assertTrue(product.find(), zpl);
        assertTrue(next.find(), zpl);
        int font = Integer.parseInt(product.group(1));
        int lines = Integer.parseInt(product.group(2));
        assertTrue(lines >= 2, "O nome longo precisa quebrar em vez de ser cortado.");
        assertTrue(39 + lines * font <= 70, "O produto não pode alcançar a linha de preparação.");
        assertEquals(2, count(zpl, "Produto: Frango Picado Temperado"));
    }

    private int count(String text, String value) {
        return text.split(java.util.regex.Pattern.quote(value), -1).length - 1;
    }
}