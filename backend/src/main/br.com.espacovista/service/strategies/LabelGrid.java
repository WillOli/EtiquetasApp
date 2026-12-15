package service.strategies;

/**
 * Grade única de todas as etiquetas.
 * Margem lateral de 3 mm e faixas horizontais iguais, para o texto não invadir
 * a faixa seguinte nem a borda do corte. A prévia em labelPreview.js repete esta conta.
 */
public final class LabelGrid {
    public static final int MARGIN = 24;
    private static final int TOP = 8;
    private static final int BOTTOM = 6;
    private static final int MAX_FONT = 22;

    private LabelGrid() { }

    public static String home() {
        return "^LH0,0^LS0^LT0\n";
    }

    public static int contentWidth(int stickerWidth) {
        return Math.max(1, stickerWidth - MARGIN * 2);
    }

    public static int bandHeight(int stickerHeight, int rows) {
        int inner = Math.max(rows, stickerHeight - TOP - BOTTOM);
        return Math.max(1, inner / Math.max(1, rows));
    }

    public static int[] rows(int stickerHeight, int count) {
        int band = bandHeight(stickerHeight, count);
        int inner = Math.max(count, stickerHeight - TOP - BOTTOM);
        int origin = TOP + (inner - band * count) / 2;
        int[] y = new int[count];
        for (int i = 0; i < count; i++) y[i] = origin + i * band;
        return y;
    }

    public static void append(StringBuilder zpl, int columnStart, int stickerWidth, int stickerHeight,
                               String[] lines, int fontScale) {
        if (lines == null || lines.length == 0) return;
        int x = columnStart + MARGIN;
        int width = contentWidth(stickerWidth);
        int[] y = rows(stickerHeight, lines.length);
        int band = bandHeight(stickerHeight, lines.length);
        for (int i = 0; i < lines.length; i++) {
            Placement place = place(lines[i], width, band, fontScale);
            zpl.append(String.format("^FO%d,%d^A0N,%d,%d^FB%d,%d,0,C,0^FD%s^FS\n",
                    x, y[i], place.font, place.font, width, place.lines, lines[i] == null ? "" : lines[i]));
        }
    }

    static Placement place(String text, int fieldWidth, int band, int fontScale) {
        String value = text == null ? "" : text;
        int scale = Math.max(1, fontScale);
        int room = Math.max(8, band - 4);
        int maxEmit = Math.max(8, Math.min(MAX_FONT, room) * 100 / scale);
        int oneLine = 0;
        for (int font = maxEmit; font >= 8; font--) {
            int printed = printed(font, scale);
            if (printed > room) continue;
            if (lineCount(value, printed, fieldWidth) == 1) {
                oneLine = font;
                break;
            }
        }
        if (oneLine >= 10) return new Placement(oneLine, 1);
        for (int font = maxEmit; font >= 8; font--) {
            int printed = printed(font, scale);
            if (printed > room) continue;
            int needed = lineCount(value, printed, fieldWidth);
            if (needed >= 1 && needed * printed <= room) return new Placement(font, needed);
        }
        int printed = printed(8, scale);
        int lines = Math.max(1, Math.min(lineCount(value, printed, fieldWidth), Math.max(1, room / Math.max(1, printed))));
        return new Placement(8, lines);
    }

    private static int printed(int font, int fontScale) {
        return Math.max(8, (int) Math.round(font * fontScale / 100.0));
    }

    private static int lineCount(String value, int printedFont, int width) {
        if (value == null || value.isBlank() || printedFont <= 0) return 1;
        int chars = Math.max(1, (int) Math.floor(width * 0.90 / (printedFont * 0.64)));
        return Math.max(1, (int) Math.ceil(value.length() / (double) chars));
    }

    static final class Placement {
        final int font;
        final int lines;

        Placement(int font, int lines) {
            this.font = font;
            this.lines = lines;
        }
    }
}
