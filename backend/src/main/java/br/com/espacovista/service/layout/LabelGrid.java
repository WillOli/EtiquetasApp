package br.com.espacovista.service.layout;

/**
 * Grade única de todas as etiquetas.
 * Margem lateral de 3 mm e faixas horizontais iguais, para o texto não invadir
 * a faixa seguinte nem a borda do corte. Só o {@link LabelRenderer} usa esta conta;
 * a prévia do navegador recebe o resultado pronto pelo endpoint /preview.
 */
public final class LabelGrid {
    public static final int MARGIN = 24;
    private static final int TOP = 8;
    private static final int BOTTOM = 6;
    private static final int MAX_FONT = 22;
    private static final int MIN_FONT = 8;

    private LabelGrid() { }

    public static int contentWidth(int stickerWidth) {
        return Math.max(1, stickerWidth - MARGIN * 2);
    }

    static int bandHeight(int stickerHeight, int rows) {
        int inner = Math.max(rows, stickerHeight - TOP - BOTTOM);
        return Math.max(1, inner / Math.max(1, rows));
    }

    static int[] rows(int stickerHeight, int count) {
        int band = bandHeight(stickerHeight, count);
        int inner = Math.max(count, stickerHeight - TOP - BOTTOM);
        int origin = TOP + (inner - band * count) / 2;
        int[] y = new int[count];
        for (int i = 0; i < count; i++) y[i] = origin + i * band;
        return y;
    }

    /**
     * Maior fonte que cabe na faixa. Prefere uma linha enquanto a fonte ficar legível (10 dots ou mais);
     * senão quebra o texto em várias linhas dentro da mesma faixa.
     */
    static Placement place(String text, int fieldWidth, int band) {
        String value = text == null ? "" : text;
        int room = Math.max(MIN_FONT, band - 4);
        int maxFont = Math.max(MIN_FONT, Math.min(MAX_FONT, room));
        for (int font = maxFont; font >= 10; font--) {
            if (lineCount(value, font, fieldWidth) == 1) return new Placement(font, 1);
        }
        for (int font = maxFont; font >= MIN_FONT; font--) {
            int needed = lineCount(value, font, fieldWidth);
            if (needed * font <= room) return new Placement(font, needed);
        }
        int lines = Math.min(lineCount(value, MIN_FONT, fieldWidth), Math.max(1, room / MIN_FONT));
        return new Placement(MIN_FONT, Math.max(1, lines));
    }

    /** Estimativa de largura da fonte 0 da Zebra: cerca de 64% da altura por caractere. */
    private static int lineCount(String value, int font, int width) {
        if (value.isBlank()) return 1;
        int chars = Math.max(1, (int) Math.floor(width * 0.90 / (font * 0.64)));
        return Math.max(1, (int) Math.ceil(value.length() / (double) chars));
    }

    record Placement(int font, int lines) { }
}
