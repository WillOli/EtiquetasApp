package br.com.espacovista.service.layout;

import br.com.espacovista.model.LabelStyle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static br.com.espacovista.service.ZplConstants.DOTS_PER_MM;
import static br.com.espacovista.service.layout.LabelGrid.MARGIN;

/**
 * Único lugar que transforma um {@link LabelDocument} em posições e ZPL.
 * Aplica a grade ({@link LabelGrid}) e as opções do laboratório de estilo; a prévia do navegador
 * desenha exatamente as {@link PlacedPage} produzidas aqui.
 */
public final class LabelRenderer {
    private static final int GAP_BEFORE_NEXT_ROW = 4;

    private LabelRenderer() { }

    /** ZPL final. Estilo nulo equivale ao estilo padrão. */
    public static String render(LabelDocument document, LabelStyle style) {
        StringBuilder zpl = new StringBuilder();
        for (PlacedPage page : place(document, style)) zpl.append(toZpl(page));
        return zpl.toString();
    }

    public static List<PlacedPage> place(LabelDocument document, LabelStyle style) {
        LabelStyle effective = style == null ? new LabelStyle() : style;
        List<PlacedPage> pages = new ArrayList<>(document.pages().size());
        for (LabelPage page : document.pages()) pages.add(place(page, effective));
        return pages;
    }

    public static PlacedPage place(LabelPage page, LabelStyle style) {
        Geometry geometry = Geometry.of(page);
        double spacing = switch (style.getSpacing()) {
            case "compact" -> 0.8;
            case "relaxed" -> 1.05;
            default -> 1.0;
        };
        int offsetX = dots(style.getOffsetXmm());
        int offsetY = dots(style.getOffsetYmm());

        String family = printableFamily(page, style, geometry);

        List<PlacedField> fields = new ArrayList<>();
        for (int index = 0; index < page.stickers().size(); index++) {
            Sticker sticker = page.stickers().get(index);
            boolean second = sticker.x() > 0;
            String alignment = page.independentAlignment()
                    ? valueOr(second ? style.getSecondLabelAlignment() : style.getFirstLabelAlignment(), style.getAlignment())
                    : style.getAlignment();
            // Só a dupla de 25 mm tem ajuste próprio por posição; os demais formatos usam o ajuste geral.
            int stickerOffsetX = geometry == Geometry.DOUBLE_25 ? dots(valueOr(second
                    ? style.getSecondLabelOffsetXmm() : style.getFirstLabelOffsetXmm(), style.getOffsetXmm())) : offsetX;
            int stickerOffsetY = geometry == Geometry.DOUBLE_25 ? dots(valueOr(second
                    ? style.getSecondLabelOffsetYmm() : style.getFirstLabelOffsetYmm(), style.getOffsetYmm())) : offsetY;

            int count = sticker.lines().size();
            int[] rows = LabelGrid.rows(sticker.height(), count);
            int band = LabelGrid.bandHeight(sticker.height(), count);
            int gridWidth = LabelGrid.contentWidth(sticker.width());
            FittedRows.Row[] fitted = fittedRows(geometry, sticker, style, family.charAt(0));
            if (geometry == Geometry.SINGLE_50) stickerOffsetY = Single50.clampOffset(fitted, stickerOffsetY, page.height());
            for (int row = 0; row < count; row++) {
                String text = sticker.lines().get(row);
                int font;
                int lines;
                int top;
                if (fitted != null) {
                    font = fitted[row].font();
                    lines = fitted[row].lines();
                    top = fitted[row].y();
                } else {
                    LabelGrid.Placement placement = LabelGrid.place(text, gridWidth, band);
                    font = Math.max(8, (int) Math.round(placement.font() * style.getFontScale() / 100.0));
                    lines = placement.lines();
                    top = (int) Math.round(rows[row] * spacing);
                }
                int x;
                int width;
                switch (geometry) {
                    case DOUBLE_25, DOUBLE_40, SINGLE_50 -> {
                        // A caixa conserva a largura útil e só se move até a margem, nunca para fora da etiqueta.
                        x = sticker.x() + MARGIN + clamp(stickerOffsetX, -MARGIN, MARGIN);
                        width = gridWidth;
                    }
                    case CONTINUOUS_80X25 -> {
                        x = sticker.x() + MARGIN + offsetX;
                        width = Math.max(1, gridWidth - offsetX);
                    }
                    default -> {
                        x = sticker.x() + MARGIN + offsetX;
                        width = gridWidth;
                    }
                }
                int y = top + stickerOffsetY;
                if (geometry.isDouble()) {
                    y = clamp(y, 0, Math.max(0, page.height() - font * lines));
                }
                fields.add(new PlacedField(index, x, y, font, width, lines, alignment, text));
            }
        }
        fields = shrinkFontsBeforeTheNextRow(fields, page.height());

        List<PlacedPage.Box> borders = new ArrayList<>();
        for (Sticker sticker : page.stickers()) {
            borders.add(new PlacedPage.Box(sticker.x(), sticker.width(), page.height()));
        }
        return new PlacedPage(page.width(), page.height(),
                geometry == Geometry.DOUBLE_40 ? Pair40.TOP_CORRECTION : 0, family,
                "solid".equals(style.getBorder()), page.stickers(), borders, fields);
    }

    public static String toZpl(PlacedPage page) {
        StringBuilder zpl = new StringBuilder(256 + page.fields().size() * 64);
        zpl.append("^XA\n^CI28\n^PW").append(page.width()).append("\n^LL").append(page.height()).append('\n');
        zpl.append("^LH0,0^LS0^LT").append(page.topDots()).append('\n');
        for (PlacedField field : page.fields()) {
            zpl.append("^FO").append(field.x()).append(',').append(field.y())
                    .append("^A").append(page.fontFamily()).append("N,").append(field.font()).append(',')
                    .append(LabelFont.width(page.fontFamily().charAt(0), field.font()))
                    .append("^FB").append(field.width()).append(',').append(field.lines()).append(",0,")
                    .append(alignmentCode(field.alignment())).append(",0")
                    .append("^FD").append(field.text()).append("^FS\n");
        }
        if (page.border()) {
            for (PlacedPage.Box box : page.borders()) {
                zpl.append("^FO").append(box.x()).append(",0^GB").append(box.width()).append(',')
                        .append(box.height()).append(",1^FS");
            }
        }
        return zpl.append("^XZ\n").toString();
    }

    private static FittedRows.Row[] fittedRows(Geometry geometry, Sticker sticker, LabelStyle style, char family) {
        int width = LabelGrid.contentWidth(sticker.width());
        return switch (geometry) {
            case DOUBLE_40 -> Pair40.rows(sticker, width, style.getSpacing(), style.getFontScale(), family);
            case SINGLE_50 -> Single50.rows(sticker, width, style.getSpacing(), style.getFontScale(), family);
            default -> null;
        };
    }

    /** A fonte D não diminui: se um nome longo não couber nela, a página usa a A, também monoespaçada e menor. */
    private static String printableFamily(LabelPage page, LabelStyle style, Geometry geometry) {
        if (!"D".equals(style.getFontFamily())) return style.getFontFamily();
        for (Sticker sticker : page.stickers()) {
            FittedRows.Row[] rows = fittedRows(geometry, sticker, style, 'D');
            if (rows == null) return "D";
            int width = LabelGrid.contentWidth(sticker.width());
            for (int i = 0; i < rows.length; i++) {
                if (FittedRows.lineCount(sticker.lines().get(i), rows[i].font(), width, 'D') > rows[i].lines()) return "A";
            }
        }
        return "D";
    }

    /**
     * Depois da escala e do espaçamento do laboratório, reduz a fonte que cruzaria a linha seguinte
     * da mesma coluna ou o fim da etiqueta.
     */
    private static List<PlacedField> shrinkFontsBeforeTheNextRow(List<PlacedField> fields, int pageHeight) {
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < fields.size(); i++) order.add(i);
        order.sort(Comparator.<Integer>comparingInt(i -> fields.get(i).x()).thenComparingInt(i -> fields.get(i).y()));
        List<PlacedField> result = new ArrayList<>(fields);
        for (int k = 0; k < order.size(); k++) {
            PlacedField field = fields.get(order.get(k));
            PlacedField next = k + 1 < order.size() ? fields.get(order.get(k + 1)) : null;
            int nextY = next != null && next.x() == field.x() ? next.y() : pageHeight;
            int maxFont = Math.max(8, (nextY - field.y() - GAP_BEFORE_NEXT_ROW) / Math.max(1, field.lines()));
            if (field.font() > maxFont) {
                result.set(order.get(k), new PlacedField(field.sticker(), field.x(), field.y(), maxFont,
                        field.width(), field.lines(), field.alignment(), field.text()));
            }
        }
        return result;
    }

    /** Formatos físicos com regras próprias de posicionamento. */
    private enum Geometry {
        DOUBLE_25, DOUBLE_40, SINGLE_50, CONTINUOUS_80X25, CONTINUOUS_80X30;

        boolean isDouble() {
            return this == DOUBLE_25 || this == DOUBLE_40;
        }

        static Geometry of(LabelPage page) {
            int width = page.stickerWidth();
            if (page.columns() > 1) return width <= 25 * DOTS_PER_MM ? DOUBLE_25 : DOUBLE_40;
            if (width == 50 * DOTS_PER_MM) return SINGLE_50;
            return page.height() == 25 * DOTS_PER_MM ? CONTINUOUS_80X25 : CONTINUOUS_80X30;
        }
    }

    private static int dots(double millimeters) {
        return (int) Math.round(millimeters * DOTS_PER_MM);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double valueOr(Double value, double fallback) {
        return value == null ? fallback : value;
    }

    private static String valueOr(String value, String fallback) {
        return value == null ? fallback : value;
    }

    private static char alignmentCode(String alignment) {
        return switch (alignment) {
            case "right" -> 'R';
            case "center" -> 'C';
            default -> 'L';
        };
    }
}
