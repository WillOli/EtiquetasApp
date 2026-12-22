package br.com.espacovista.service;

import br.com.espacovista.model.ImmediateConsumptionRequest;
import br.com.espacovista.model.LabelStyle;
import br.com.espacovista.model.PrintRequest;
import br.com.espacovista.model.ProductionRequest;
import br.com.espacovista.model.ValidadePrintRequest;
import org.junit.jupiter.api.Test;
import br.com.espacovista.service.layout.LabelRenderer;
import br.com.espacovista.service.layout.PlacedField;
import br.com.espacovista.service.layout.PlacedPage;
import br.com.espacovista.service.strategies.ILabelStrategy;
import br.com.espacovista.service.strategies.ImmediateConsumptionStandardStrategy;
import br.com.espacovista.service.strategies.ProductionLayoutStrategy;
import br.com.espacovista.service.strategies.SimpleLayoutStrategy;
import br.com.espacovista.service.strategies.SimpleStandardStrategy;
import br.com.espacovista.service.strategies.ValidadeStandardStrategy;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LabelRendererTest {
    @Test
    void rightAlignmentUsesLaboratoryHorizontalOffset() {
        String styled = render(single50x25(), style("right", 2));

        assertTrue(styled.contains("^PW400"), styled);
        assertTrue(styled.contains("^LS0^LT0"), "O ^LS positivo andaria para a esquerda, ao contrário da prévia.");
        assertEquals(5, countFields(styled, 40, 352, 'R'), "+2 mm anda 16 pontos para a direita\n" + styled);
    }

    @Test
    void centerAlignmentUsesPhysicalCenterOnHorizontalSingleLabel() {
        String styled = render(single50x25(), style("center", 0));

        assertTrue(styled.contains("^LS0^LT0"), styled);
        assertEquals(5, countFields(styled, 24, 352, 'C'), styled);
    }

    @Test
    void leftAlignmentStartsAtLabelMarginOnHorizontalSingleLabel() {
        assertEquals(5, countFields(render(single50x25(), style("left", 0)), 24, 352, 'L'));
    }

    @Test
    void rightAlignmentPreservesIndependentDoubleLabelColumns() {
        String styled = render(new SimpleStandardStrategy("Produto", "Setor", "2026-08-01", "2026-08-02", 1L, 1, 25),
                style("right", 0));

        assertEquals(5, countFields(styled, 24, 'R'), styled);
        assertEquals(5, countFields(styled, 234, 'R'), styled);
    }

    @Test
    void validityDoubleAppliesLeftAlignmentToAllPositionOneFieldsOnly() {
        LabelStyle style = new LabelStyle();
        style.setFirstLabelAlignment("left");
        style.setSecondLabelAlignment("right");
        String styled = render(new ValidadeStandardStrategy(validity25("Bolo de teste")), style);

        assertEquals(4, countFields(styled, 24, 'L'), styled);
        assertEquals(4, countFields(styled, 234, 'R'), styled);
    }

    @Test
    void validityDoubleUsesTheSharedAlignmentWhenEachSideHasNoChoice() {
        String styled = render(new ValidadeStandardStrategy(validity25("Bolo de teste")), style("center", 0));

        assertEquals(4, countFields(styled, 24, 'C'), styled);
        assertEquals(4, countFields(styled, 234, 'C'), styled);
    }

    @Test
    void validityDoubleAppliesTheSameAlignmentWithinBothLabelMargins() {
        for (String alignment : new String[] {"left", "center", "right"}) {
            LabelStyle style = new LabelStyle();
            style.setFirstLabelAlignment(alignment);
            style.setSecondLabelAlignment(alignment);
            String styled = render(new ValidadeStandardStrategy(validity25("Produto para alinhamento")), style);
            char code = code(alignment);

            assertEquals(4, countFields(styled, 24, code), "Posição 1: " + alignment + "\n" + styled);
            assertEquals(4, countFields(styled, 234, code), "Posição 2: " + alignment + "\n" + styled);
        }
    }

    @Test
    void sharedAlignmentIgnoresPerPositionChoicesOutsideValidityDouble() {
        LabelStyle style = new LabelStyle();
        style.setAlignment("center");
        style.setFirstLabelAlignment("left");
        style.setSecondLabelAlignment("right");
        String styled = render(doubleLabel("simple"), style);

        assertEquals(5, countFields(styled, 24, 'C'), styled);
        assertEquals(5, countFields(styled, 234, 'C'), styled);
    }

    @Test
    void every25MmDoubleModeUsesOneAlignmentForBothPhysicalLabels() {
        String[] modes = {"simple", "validity", "immediate", "production"};
        int[] fieldsPerLabel = {5, 4, 4, 6};
        for (int modeIndex = 0; modeIndex < modes.length; modeIndex++) {
            for (String alignment : new String[] {"left", "center", "right"}) {
                LabelStyle style = new LabelStyle();
                style.setAlignment(alignment);
                style.setFirstLabelAlignment(alignment);
                style.setSecondLabelAlignment(alignment);
                String styled = render(doubleLabel(modes[modeIndex]), style);
                char code = code(alignment);

                assertEquals(fieldsPerLabel[modeIndex], countFields(styled, 24, code),
                        modes[modeIndex] + " posição 1, " + alignment + "\n" + styled);
                assertEquals(fieldsPerLabel[modeIndex], countFields(styled, 234, code),
                        modes[modeIndex] + " posição 2, " + alignment + "\n" + styled);
            }
        }
    }

    @Test
    void doubleLabel25MmPositionOffsetsStopAtTheLabelMargin() {
        LabelStyle style = new LabelStyle();
        style.setFirstLabelOffsetXmm(-6.0);
        style.setSecondLabelOffsetXmm(6.0);
        String styled = render(doubleLabel("simple"), style);

        assertEquals(5, countFields(styled, 0, 'C'), styled);
        assertEquals(5, countFields(styled, 258, 'C'), styled);
    }

    @Test
    void legacy40MmDoubleKeepsBothTextBlocksInsideTheirLabelEdges() {
        String styled = render(new SimpleStandardStrategy("Produto", "Setor", "2026-08-01", "2026-08-02", 1L, 1),
                style("right", 0));

        assertEquals(5, countFields(styled, 24, 272, 'R'), styled);
        assertEquals(5, countFields(styled, 368, 272, 'R'), styled);
    }

    @Test
    void legacy40MmDoubleValidityAndImmediateLabelsShareTheSameAlignment() {
        ValidadePrintRequest validity = validity25("Produto");
        validity.setLabelType(PrintRequest.LabelType.STANDARD);
        ImmediateConsumptionRequest immediate = new ImmediateConsumptionRequest();
        immediate.setProductName("Produto"); immediate.setDataFabricacao("2026-08-01");
        immediate.setValidade("2026-08-02"); immediate.setQuantity(1);
        immediate.setLabelType(PrintRequest.LabelType.STANDARD);

        String validityZpl = render(new ValidadeStandardStrategy(validity), style("left", 0));
        String immediateZpl = render(new ImmediateConsumptionStandardStrategy(immediate), style("left", 0));
        assertEquals(5, countFields(validityZpl, 24, 272, 'L'), validityZpl);
        assertEquals(5, countFields(validityZpl, 368, 272, 'L'), validityZpl);
        assertEquals(4, countFields(immediateZpl, 24, 272, 'L'), immediateZpl);
        assertEquals(4, countFields(immediateZpl, 368, 272, 'L'), immediateZpl);
    }

    @Test
    void solidBorderOutlinesEveryPositionOfTheDoublePage() {
        LabelStyle style = new LabelStyle();
        style.setBorder("solid");
        String styled = render(doubleLabel("simple"), style);

        assertTrue(styled.contains("^FO0,0^GB200,200,1^FS^FO210,0^GB200,200,1^FS^XZ"), styled);
    }

    @Test
    void fontFamilyAndScaleReachEveryField() {
        LabelStyle style = new LabelStyle();
        style.setFontFamily("D");
        style.setFontScale(80);
        String styled = render(single50x25(), style);

        assertTrue(styled.contains("^ADN,"), styled);
        assertTrue(!styled.contains("^A0N,"), styled);
    }

    @Test
    void largerFontNeverReachesTheNextRow() {
        LabelStyle style = new LabelStyle();
        style.setFontScale(125);
        style.setSpacing("compact");
        PlacedPage page = LabelRenderer.place(doubleLabel("production").document(), style).get(0);

        for (PlacedField field : page.fields()) {
            int nextY = page.fields().stream()
                    .filter(other -> other.x() == field.x() && other.y() > field.y())
                    .mapToInt(PlacedField::y).min().orElse(page.height());
            assertTrue(field.y() + field.font() * field.lines() <= nextY, field + " invade " + nextY);
        }
    }

    @Test
    void previewPlacementIsExactlyWhatGoesToThePrinter() {
        ILabelStrategy strategy = doubleLabel("validity");
        LabelStyle style = style("right", 2);
        List<PlacedPage> pages = LabelRenderer.place(strategy.document(), style);
        StringBuilder fromPreview = new StringBuilder();
        for (PlacedPage page : pages) fromPreview.append(LabelRenderer.toZpl(page));

        assertEquals(LabelRenderer.render(strategy.document(), style), fromPreview.toString());
        assertEquals(2, pages.get(0).stickers().size());
        assertEquals(8, pages.get(0).fields().size());
    }

    @Test
    void nullStyleIsTheDefaultStyle() {
        ILabelStrategy strategy = doubleLabel("immediate");
        assertEquals(LabelRenderer.render(strategy.document(), new LabelStyle()),
                LabelRenderer.render(strategy.document(), null));
    }

    private static ILabelStrategy single50x25() {
        return new SimpleLayoutStrategy("Produto", 1, "Setor", "2026-08-01", "2026-08-02", 1L, 50, 25);
    }

    private static ValidadePrintRequest validity25(String product) {
        ValidadePrintRequest request = new ValidadePrintRequest();
        request.setProductName(product);
        request.setDataFabricacao("2026-08-01");
        request.setDataAbertura("2026-08-02");
        request.setDataValidade("2026-08-03");
        request.setQuantity(1);
        request.setLabelType(PrintRequest.LabelType.DOUBLE_25X25);
        return request;
    }

    private static ILabelStrategy doubleLabel(String mode) {
        if (mode.equals("simple")) {
            return new SimpleStandardStrategy("Produto", "Setor", "2026-08-01", "2026-08-02", 1L, 1, 25);
        }
        if (mode.equals("validity")) return new ValidadeStandardStrategy(validity25("Produto"));
        if (mode.equals("immediate")) {
            ImmediateConsumptionRequest request = new ImmediateConsumptionRequest();
            request.setProductName("Produto"); request.setDataFabricacao("2026-08-01");
            request.setValidade("2026-08-02"); request.setQuantity(1);
            request.setLabelType(PrintRequest.LabelType.DOUBLE_25X25);
            return new ImmediateConsumptionStandardStrategy(request);
        }
        ProductionRequest request = new ProductionRequest();
        request.setProductName("Produto"); request.setDataPreparacao("2026-08-01");
        request.setHorarioPreparo("10:00"); request.setHorarioDescarte("12:00");
        request.setDataValidade("2026-08-02"); request.setQuantity(1);
        request.setLabelType(PrintRequest.LabelType.DOUBLE_25X25);
        return new ProductionLayoutStrategy(request);
    }

    private static String render(ILabelStrategy strategy, LabelStyle style) {
        return LabelRenderer.render(strategy.document(), style);
    }

    private static LabelStyle style(String alignment, double offsetXmm) {
        LabelStyle style = new LabelStyle();
        style.setAlignment(alignment);
        style.setOffsetXmm(offsetXmm);
        return style;
    }

    private static char code(String alignment) {
        return alignment.equals("left") ? 'L' : alignment.equals("right") ? 'R' : 'C';
    }

    private static int countFields(String zpl, int x, char alignment) {
        return countFields(zpl, x, 152, alignment);
    }

    private static int countFields(String zpl, int x, int width, char alignment) {
        Matcher fields = Pattern.compile("\\^FO" + x + ",\\d+\\^A[^\\^]+\\^FB" + width + ",\\d+,0," + alignment + ",0\\^FD")
                .matcher(zpl);
        int count = 0;
        while (fields.find()) count++;
        return count;
    }
}
