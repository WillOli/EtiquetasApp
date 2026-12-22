package br.com.espacovista.service;

import br.com.espacovista.model.ImmediateConsumptionRequest;
import br.com.espacovista.model.LabelStyle;
import br.com.espacovista.model.PrintRequest;
import br.com.espacovista.model.ProductionRequest;
import br.com.espacovista.model.ValidadePrintRequest;
import br.com.espacovista.service.strategies.ImmediateConsumptionLayoutStrategy;
import br.com.espacovista.service.strategies.ImmediateConsumptionStandardStrategy;
import br.com.espacovista.service.strategies.ProductionLayoutStrategy;
import br.com.espacovista.service.strategies.SimpleLayoutStrategy;
import br.com.espacovista.service.strategies.SimpleStandardStrategy;
import br.com.espacovista.service.strategies.ValidadeLayoutStrategy;
import br.com.espacovista.service.strategies.ValidadeStandardStrategy;

import org.junit.jupiter.api.Test;
import br.com.espacovista.service.layout.LabelRenderer;
import br.com.espacovista.service.strategies.ILabelStrategy;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Cada módulo, em cada formato, usa a mesma margem e não deixa uma linha invadir a outra. */
class AlignedLayoutTest {
    private static final Pattern FIELD = Pattern.compile(
            "\\^FO(-?\\d+),(-?\\d+)\\^A0N,(\\d+),(\\d+)\\^FB(\\d+),(\\d+),\\d+,([LCR]),\\d+\\^FD");

    @Test
    void everyModuleStaysInsideItsLabel() {
        LabelStyle style = new LabelStyle();
        for (PrintRequest.LabelType type : PrintRequest.LabelType.values()) {
            for (String mode : new String[] {"simple", "validity", "immediate", "production"}) {
                String styled = LabelRenderer.render(strategy(mode, type).document(), style);
                assertTrue(styled.contains(type == PrintRequest.LabelType.STANDARD ? "^LH0,0^LS0^LT14"
                        : type == PrintRequest.LabelType.SIXTY_TWO_MM ? "^LH0,0^LS0^LT8" : "^LH0,0^LS0^LT0"), mode + " " + type + "\n" + styled);
                for (String page : styled.split("(?=\\^XA)")) {
                    if (page.isBlank()) continue;
                    assertPage(mode, type, page);
                }
            }
        }
    }

    private static void assertPage(String mode, PrintRequest.LabelType type, String page) {
        int pageWidth = number(page, "\\^PW(\\d+)");
        int pageLength = number(page, "\\^LL(\\d+)");
        List<int[]> fields = new ArrayList<>();
        Matcher matcher = FIELD.matcher(page);
        while (matcher.find()) {
            int font = Integer.parseInt(matcher.group(3));
            int fontWidth = Integer.parseInt(matcher.group(4));
            fields.add(new int[] {
                    Integer.parseInt(matcher.group(1)),
                    Integer.parseInt(matcher.group(2)),
                    font,
                    Integer.parseInt(matcher.group(5)),
                    Integer.parseInt(matcher.group(6))
            });
            assertTrue(font == fontWidth, mode + " " + type + " fonte proporcional\n" + page);
        }
        assertFalse(fields.isEmpty(), mode + " " + type);
        fields.sort((a, b) -> a[0] == b[0] ? Integer.compare(a[1], b[1]) : Integer.compare(a[0], b[0]));
        int margin = 24;
        for (int i = 0; i < fields.size(); i++) {
            int[] field = fields.get(i);
            int x = field[0];
            int y = field[1];
            int font = field[2];
            int width = field[3];
            int lines = field[4];
            assertTrue(x >= margin, mode + " " + type + " x=" + x);
            assertTrue(x + width <= pageWidth - margin, mode + " " + type + " direita " + (x + width) + "\n" + page);
            assertTrue(y >= 0 && y + font * lines <= pageLength, mode + " " + type + " y=" + y + " fonte=" + font);
            for (int j = i + 1; j < fields.size(); j++) {
                if (fields.get(j)[0] != x) continue;
                assertTrue(y + font * lines <= fields.get(j)[1],
                        mode + " " + type + " sobreposição em x=" + x + "\n" + page);
                break;
            }
        }
        if (pageWidth == 420 || pageWidth == 664) {
            long columns = fields.stream().mapToInt(field -> field[0]).distinct().count();
            assertTrue(columns == 2, mode + " " + type + " colunas " + columns + "\n" + page);
        }
    }

    private static int number(String page, String pattern) {
        Matcher matcher = Pattern.compile(pattern).matcher(page);
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : 0;
    }

    private static ILabelStrategy strategy(String mode, PrintRequest.LabelType type) {
        if (mode.equals("simple")) {
            if (type.isDoubleLabel()) {
                return new SimpleStandardStrategy("Bolo de chocolate", "Confeitaria", "2026-08-01", "2026-08-02", 1L, 1,
                        type.getWidthMm());
            }
            if (type == PrintRequest.LabelType.SIXTY_TWO_MM) {
                return new SimpleLayoutStrategy("Bolo de chocolate", 1, "Confeitaria", "2026-08-01", "2026-08-02", 1L);
            }
            return new SimpleLayoutStrategy("Bolo de chocolate", 1, "Confeitaria", "2026-08-01", "2026-08-02", 1L,
                    type.getWidthMm(), type.getHeightMm());
        }
        if (mode.equals("validity")) {
            ValidadePrintRequest request = new ValidadePrintRequest();
            request.setProductName("Bolo de chocolate");
            request.setDataFabricacao("2026-08-01");
            request.setDataAbertura("2026-08-02");
            request.setDataValidade("2026-08-05");
            request.setQuantity(1);
            request.setLabelType(type);
            if (type.isDoubleLabel()) return new ValidadeStandardStrategy(request);
            if (type == PrintRequest.LabelType.SIXTY_TWO_MM) return new ValidadeLayoutStrategy(request);
            return new ValidadeLayoutStrategy(request, type.getWidthMm(), type.getHeightMm());
        }
        if (mode.equals("immediate")) {
            ImmediateConsumptionRequest request = new ImmediateConsumptionRequest();
            request.setProductName("Bolo de Chocolate");
            request.setDataFabricacao("2026-08-01");
            request.setValidade("2026-08-02");
            request.setQuantity(1);
            request.setLabelType(type);
            if (type.isDoubleLabel()) return new ImmediateConsumptionStandardStrategy(request);
            if (type == PrintRequest.LabelType.SIXTY_TWO_MM) return new ImmediateConsumptionLayoutStrategy(request);
            return new ImmediateConsumptionLayoutStrategy(request, type.getWidthMm(), type.getHeightMm());
        }
        ProductionRequest request = new ProductionRequest();
        request.setProductName("Frango Picado Temperado");
        request.setDataPreparacao("2026-08-31");
        request.setDataValidade("2026-09-05");
        request.setHorarioPreparo("14:30");
        request.setHorarioDescarte("18:30");
        request.setQuantity(1);
        request.setLabelType(type);
        return new ProductionLayoutStrategy(request);
    }
}
