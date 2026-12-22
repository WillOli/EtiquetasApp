package br.com.espacovista.service.layout;

import br.com.espacovista.model.*;
import br.com.espacovista.service.PrinterStrategyFactory;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Dupla de 40 × 25 mm com as medidas do rolo usado na ZD230. */
class Pair40Test {
    private static final String LONG = "Bolo de chocolate belga com recheio de doce de leite argentino e castanhas do Pa";

    private static List<LabelDocument> everyModule(String product) {
        var type = PrintRequest.LabelType.STANDARD;
        PrintRequest simple = new PrintRequest();
        simple.setText(product); simple.setSetor("Confeitaria"); simple.setDataFabricacao("2026-12-22");
        simple.setDataValidade("2026-12-23"); simple.setQuantity(1); simple.setLabelType(type);
        ValidadePrintRequest validity = new ValidadePrintRequest();
        validity.setProductName(product); validity.setDataFabricacao("2026-12-22"); validity.setDataAbertura("2026-12-22");
        validity.setDataValidade("2026-12-23"); validity.setQuantity(1); validity.setLabelType(type);
        ImmediateConsumptionRequest immediate = new ImmediateConsumptionRequest();
        immediate.setProductName(product); immediate.setDataFabricacao("2026-12-22"); immediate.setValidade("2026-12-24");
        immediate.setQuantity(1); immediate.setLabelType(type);
        ProductionRequest production = new ProductionRequest();
        production.setProductName(product); production.setDataPreparacao("2026-12-22"); production.setDataValidade("2026-12-24");
        production.setHorarioPreparo("10:00"); production.setHorarioDescarte("18:30:00"); production.setQuantity(1);
        production.setLabelType(type);
        return List.of(PrinterStrategyFactory.getStrategy(simple, 270).document(), PrinterStrategyFactory.getStrategy(validity).document(),
                PrinterStrategyFactory.getStrategy(immediate).document(), PrinterStrategyFactory.getStrategy(production).document());
    }

    @Test void pageMatchesTheRealRoll() {
        for (LabelDocument document : everyModule("Bolo de coco")) {
            PlacedPage page = LabelRenderer.place(document, null).get(0);
            assertEquals(664, page.width(), "40 + 3 + 40 mm");
            assertEquals(344, page.stickers().get(1).x());
            assertEquals(344, page.borders().get(1).x());
            assertTrue(LabelRenderer.toZpl(page).contains("^LT14"));
        }
    }

    @Test void productIsTheLargestTextAndNothingIsTooSmall() {
        for (LabelDocument document : everyModule("Bolo de coco")) {
            List<PlacedField> fields = LabelRenderer.place(document, null).get(0).fields();
            PlacedField product = fields.stream().filter(f -> f.text().equals("BOLO DE COCO")).findFirst().orElseThrow();
            for (PlacedField field : fields) {
                assertTrue(field.font() <= product.font(), field.toString());
                assertTrue(field.font() >= 20, "Pelo menos 2,5 mm: " + field);
            }
        }
        for (LabelDocument document : everyModule(LONG)) {
            PlacedField product = LabelRenderer.place(document, null).get(0).fields().stream()
                    .filter(f -> f.text().equals(LONG.toUpperCase())).findFirst().orElseThrow();
            assertTrue(product.font() >= 14, "Nome de 80 caracteres continua legível: " + product);
        }
    }

    @Test void everyLaboratoryOptionKeepsTheTextInsideTheLabel() {
        for (String product : new String[]{"Pão", "Hambúrguer salmão 100g", LONG, "W".repeat(80)})
            for (int scale : new int[]{80, 100, 125}) for (String spacing : new String[]{"compact", "normal", "relaxed"})
                for (double offset : new double[]{-10, 0, 10}) {
                    LabelStyle style = new LabelStyle();
                    style.setFontScale(scale); style.setSpacing(spacing); style.setOffsetXmm(offset);
                    for (LabelDocument document : everyModule(product)) for (PlacedField f : LabelRenderer.place(document, style).get(0).fields()) {
                        int left = f.sticker() * 344;
                        assertTrue(f.x() >= left && f.x() + f.width() <= left + 320, f.toString());
                        assertTrue(f.y() >= 0 && f.y() + f.font() * f.lines() <= 200, f.toString());
                        assertTrue(FittedRows.lineCount(f.text(), f.font(), f.width(), '0') <= f.lines(), "Texto cortado: " + f);
                    }
                }
    }

    /** Larguras medidas na foto das amostras: 115 dots com fonte 19 e 103 dots com fonte 12. */
    @Test void textWidthMatchesThePrintedSamples() {
        assertEquals(115, LabelFont.textWidth("BOLO DE COCO", '0') * 19, 4);
        assertEquals(103, LabelFont.textWidth("SETOR: CONFEITARIA", '0') * 12, 4);
    }
}
