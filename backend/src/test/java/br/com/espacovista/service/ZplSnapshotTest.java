package br.com.espacovista.service;

import br.com.espacovista.model.*;
import org.junit.jupiter.api.Test;
import br.com.espacovista.service.strategies.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Retrato do ZPL de 1.600 combinações (modo × formato × texto × quantidade × estilo do laboratório).
 * Protege as coordenadas já homologadas na Zebra: qualquer mudança de layout aparece aqui.
 * Mudança intencional: rode com UPDATE_ZPL_SNAPSHOT=1, confira o diff e imprima uma amostra física.
 */
class ZplSnapshotTest {
    private static final Path SNAPSHOT = Path.of("src/test/resources/zpl-snapshot.txt.gz");

    @Test
    void layoutsMatchTheApprovedSnapshot() throws Exception {
        String current = snapshot();
        if (System.getenv("UPDATE_ZPL_SNAPSHOT") != null) {
            try (var out = new GZIPOutputStream(Files.newOutputStream(SNAPSHOT))) {
                out.write(current.getBytes(StandardCharsets.UTF_8));
            }
        }
        String approved;
        try (var in = new GZIPInputStream(Files.newInputStream(SNAPSHOT))) {
            approved = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        if (approved.equals(current)) return;
        String[] expected = approved.split("(?=### )");
        String[] actual = current.split("(?=### )");
        for (int i = 0; i < Math.min(expected.length, actual.length); i++) {
            assertEquals(expected[i], actual[i], "Layout mudou. Se for intencional, use UPDATE_ZPL_SNAPSHOT=1.");
        }
        assertEquals(expected.length, actual.length, "Quantidade de combinações mudou.");
    }

    private static String snapshot() {
        StringBuilder all = new StringBuilder();
        String[] products = {"Bolo", "Pão de queijo recheado com goiabada cascão e muito queijo da serra mineira!!"};
        for (String mode : new String[] {"simple", "validity", "immediate", "production"}) {
            for (PrintRequest.LabelType type : PrintRequest.LabelType.values()) {
                for (String product : products) {
                    for (int quantity : new int[] {1, 3}) {
                        int index = 0;
                        for (LabelStyle style : styles()) {
                            all.append("### ").append(mode).append(' ').append(type).append(' ')
                                    .append(product.length()).append(' ').append(quantity).append(" style#").append(index++).append('\n');
                            all.append(render(strategy(mode, type, product, quantity), style)).append('\n');
                        }
                    }
                }
            }
        }
        return all.toString();
    }

    private static String render(ILabelStrategy strategy, LabelStyle style) {
        return br.com.espacovista.service.layout.LabelRenderer.render(strategy.document(), style);
    }

    private static List<LabelStyle> styles() {
        List<LabelStyle> list = new ArrayList<>();
        list.add(null);
        list.add(new LabelStyle());
        for (int scale : new int[] {80, 125}) { LabelStyle s = new LabelStyle(); s.setFontScale(scale); list.add(s); }
        for (String a : new String[] {"left", "right"}) { LabelStyle s = new LabelStyle(); s.setAlignment(a); list.add(s); }
        for (double x : new double[] {-5, 4}) for (double y : new double[] {-3, 0, 2}) {
            LabelStyle s = new LabelStyle(); s.setOffsetXmm(x); s.setOffsetYmm(y); list.add(s);
        }
        for (String sp : new String[] {"compact", "relaxed"}) { LabelStyle s = new LabelStyle(); s.setSpacing(sp); list.add(s); }
        for (String f : new String[] {"A", "D"}) { LabelStyle s = new LabelStyle(); s.setFontFamily(f); list.add(s); }
        LabelStyle border = new LabelStyle(); border.setBorder("solid"); list.add(border);
        LabelStyle individual = new LabelStyle();
        individual.setFirstLabelOffsetXmm(-6.0); individual.setFirstLabelOffsetYmm(3.0);
        individual.setSecondLabelOffsetXmm(2.0); individual.setSecondLabelOffsetYmm(-2.0);
        individual.setFirstLabelAlignment("left"); individual.setSecondLabelAlignment("right");
        list.add(individual);
        LabelStyle mixed = new LabelStyle();
        mixed.setFontScale(125); mixed.setSpacing("compact"); mixed.setAlignment("right");
        mixed.setOffsetXmm(-10); mixed.setOffsetYmm(10); mixed.setBorder("solid"); mixed.setFontFamily("D");
        list.add(mixed);
        LabelStyle mixed2 = new LabelStyle();
        mixed2.setFontScale(120); mixed2.setSpacing("relaxed"); mixed2.setAlignment("left");
        mixed2.setOffsetXmm(10); mixed2.setOffsetYmm(-10);
        list.add(mixed2);
        return list;
    }

    private static ILabelStrategy strategy(String mode, PrintRequest.LabelType type, String product, int quantity) {
        switch (mode) {
            case "simple" -> {
                PrintRequest r = new PrintRequest();
                r.setText(product); r.setSetor("Confeitaria"); r.setDataFabricacao("2026-08-01");
                r.setDataValidade("2026-08-02"); r.setQuantity(quantity); r.setLabelType(type);
                if (type == PrintRequest.LabelType.SIXTY_TWO_MM)
                    return new SimpleLayoutStrategy(product, quantity, "Confeitaria", "2026-08-01", "2026-08-02", 7L);
                if (type == PrintRequest.LabelType.STANDARD)
                    return new SimpleStandardStrategy(product, "Confeitaria", "2026-08-01", "2026-08-02", 7L, quantity);
                if (type.isDoubleLabel())
                    return new SimpleStandardStrategy(product, "Confeitaria", "2026-08-01", "2026-08-02", 7L, quantity, type.getWidthMm());
                return new SimpleLayoutStrategy(product, quantity, "Confeitaria", "2026-08-01", "2026-08-02", 7L,
                        type.getWidthMm(), type.getHeightMm());
            }
            case "validity" -> {
                ValidadePrintRequest r = new ValidadePrintRequest();
                r.setProductName(product); r.setDataFabricacao("2026-08-01"); r.setDataAbertura("2026-08-02");
                r.setDataValidade("2026-08-05"); r.setQuantity(quantity); r.setLabelType(type);
                return PrinterStrategyFactory.getStrategy(r);
            }
            case "immediate" -> {
                ImmediateConsumptionRequest r = new ImmediateConsumptionRequest();
                r.setProductName(product); r.setDataFabricacao("2026-08-01"); r.setValidade("2026-08-02");
                r.setQuantity(quantity); r.setLabelType(type);
                return PrinterStrategyFactory.getStrategy(r);
            }
            default -> {
                ProductionRequest r = new ProductionRequest();
                r.setProductName(product); r.setDataPreparacao("2026-08-31"); r.setDataValidade("2026-09-05");
                r.setHorarioPreparo("14:30"); r.setHorarioDescarte("18:30"); r.setQuantity(quantity); r.setLabelType(type);
                return PrinterStrategyFactory.getStrategy(r);
            }
        }
    }
}
