package br.com.espacovista.service.layout;

import br.com.espacovista.model.*;
import br.com.espacovista.service.PrinterStrategyFactory;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** Contínua de 80 mm e horizontal de 50 mm nos quatro módulos, com os casos que saíram errados na amostra impressa. */
class SingleLabelTest {
    private static final String LONG = "Bolo de chocolate belga com recheio de doce de leite argentino e castanhas do Pa";
    private static final PrintRequest.LabelType[] TYPES = {PrintRequest.LabelType.SIXTY_TWO_MM,
            PrintRequest.LabelType.SINGLE_25X50, PrintRequest.LabelType.SINGLE_30X50};

    private static List<LabelDocument> everyModule(String product, PrintRequest.LabelType type) {
        PrintRequest simple = new PrintRequest();
        simple.setText(product); simple.setSetor("Confeitaria"); simple.setDataFabricacao("2026-12-22");
        simple.setDataValidade("2026-12-23"); simple.setQuantity(1); simple.setLabelType(type);
        ValidadePrintRequest validity = new ValidadePrintRequest();
        validity.setProductName(product); validity.setDataFabricacao("2026-12-22"); validity.setDataAbertura("2026-12-22");
        validity.setDataValidade("2026-12-25"); validity.setQuantity(1); validity.setLabelType(type);
        ImmediateConsumptionRequest immediate = new ImmediateConsumptionRequest();
        immediate.setProductName(product); immediate.setDataFabricacao("2026-12-22"); immediate.setValidade("2026-12-23");
        immediate.setQuantity(1); immediate.setLabelType(type);
        ProductionRequest production = new ProductionRequest();
        production.setProductName(product); production.setDataPreparacao("2026-12-22"); production.setDataValidade("2026-12-23");
        production.setHorarioPreparo("11:33"); production.setHorarioDescarte("10:35"); production.setQuantity(1);
        production.setLabelType(type);
        return List.of(PrinterStrategyFactory.getStrategy(simple, 274).document(), PrinterStrategyFactory.getStrategy(validity).document(),
                PrinterStrategyFactory.getStrategy(immediate).document(), PrinterStrategyFactory.getStrategy(production).document());
    }

    @Test void everyLaboratoryOptionKeepsTheTextInsideAndApart() {
        for (PrintRequest.LabelType type : TYPES) for (String family : new String[]{"0", "A", "D"})
            for (String product : new String[]{"teste", "Chips de batata doce", LONG, "W".repeat(80)})
                for (int scale : new int[]{80, 100, 125}) for (String spacing : new String[]{"compact", "normal", "relaxed"})
                    for (double offset : new double[]{-10, -5.5, 0, 3.5, 10}) {
                        LabelStyle style = new LabelStyle();
                        style.setFontFamily(family); style.setFontScale(scale); style.setSpacing(spacing);
                        style.setOffsetXmm(offset); style.setOffsetYmm(offset);
                        for (LabelDocument document : everyModule(product, type)) {
                            PlacedPage page = LabelRenderer.place(document, style).get(0);
                            int previousEnd = 0;
                            for (PlacedField f : page.fields()) {
                                String context = type + " " + scale + " " + spacing + " " + offset + " " + page.fontFamily() + " " + f;
                                assertTrue(f.x() >= 0 && f.x() + f.width() <= page.width(), context);
                                assertTrue(f.y() >= previousEnd, "Linha sobre linha: " + context);
                                previousEnd = f.y() + f.font() * f.lines();
                                assertTrue(previousEnd <= page.height(), context);
                                assertTrue(FittedRows.lineCount(f.text(), f.font(), f.width(), page.fontFamily().charAt(0)) <= f.lines(),
                                        "Texto cortado: " + context);
                            }
                        }
                    }
    }

    /** Na amostra, a fonte A saiu com 24 pontos por letra e uma linha impressa sobre a outra. */
    @Test void compactFontKeepsItsNaturalProportion() {
        LabelStyle style = new LabelStyle();
        style.setFontFamily("A"); style.setFontScale(115);
        for (PrintRequest.LabelType type : TYPES) for (LabelDocument document : everyModule("teste", type)) {
            Matcher font = Pattern.compile("\\^AAN,(\\d+),(\\d+)").matcher(LabelRenderer.render(document, style));
            int found = 0;
            while (font.find()) {
                int magnification = Integer.parseInt(font.group(1)) / 9;
                assertEquals(9 * magnification, Integer.parseInt(font.group(1)));
                assertEquals(5 * magnification, Integer.parseInt(font.group(2)));
                found++;
            }
            assertTrue(found >= 4);
        }
    }

    @Test void productStandsOutAndEveryLineIsReadable() {
        for (PrintRequest.LabelType type : TYPES) for (LabelDocument document : everyModule("Chips de batata doce", type)) {
            List<PlacedField> fields = LabelRenderer.place(document, null).get(0).fields();
            int product = fields.stream().filter(f -> f.text().toUpperCase().contains("CHIPS")).findFirst().orElseThrow().font();
            for (PlacedField field : fields) {
                assertTrue(field.font() <= product, field.toString());
                assertTrue(field.font() >= 19, "Pelo menos 2,4 mm: " + field);
            }
        }
    }

    /** Na amostra, a Produção contínua foi montada com 30 mm e o descarte caiu fora do papel de 25 mm. */
    @Test void continuousLabelHasTheRealHeightInEveryModule() {
        for (LabelDocument document : everyModule("teste", PrintRequest.LabelType.SIXTY_TWO_MM)) {
            PlacedPage page = LabelRenderer.place(document, null).get(0);
            assertEquals(640, page.width());
            assertEquals(200, page.height());
        }
        String production = LabelRenderer.render(everyModule("teste", PrintRequest.LabelType.SIXTY_TWO_MM).get(3), null);
        assertTrue(production.contains("Descarte: 10h 35min"), production);
        assertTrue(production.contains("ETIQUETA DE PRODUÇÃO"), production);
    }
}
