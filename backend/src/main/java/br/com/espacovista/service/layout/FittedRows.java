package br.com.espacovista.service.layout;

/**
 * Divide a altura da etiqueta entre as linhas, com uma faixa maior para o nome do produto,
 * e escolhe a maior letra que cabe em cada faixa.
 */
final class FittedRows {
    static final int LINE_GAP = 4;
    private static final int PRODUCT_MAX_FONT = 40;
    private static final int LINE_MAX_FONT = 26;

    private FittedRows() { }

    record Row(int y, int font, int lines) { }

    static Row[] rows(Sticker sticker, int width, int usable, int productBand, int fontScale, char family) {
        int count = sticker.lines().size();
        int lineBand = (usable - productBand) / (count - 1);
        int top = (sticker.height() - usable) / 2;
        Row[] rows = new Row[count];
        for (int i = 0; i < count; i++) {
            boolean product = i == sticker.productLine();
            int band = product ? productBand : lineBand;
            int maxFont = product ? PRODUCT_MAX_FONT : LINE_MAX_FONT;
            Row fit = fit(sticker.lines().get(i), width, band - LINE_GAP, maxFont * Math.max(100, fontScale) / 100, family);
            int font = fontScale < 100 ? snap(fit.font() * fontScale / 100, family) : fit.font();
            rows[i] = new Row(top + (band - font * fit.lines()) / 2, font, fit.lines());
            top += band;
        }
        return rows;
    }

    /** Maior letra em que o texto, quebrado por palavras, cabe na faixa. */
    private static Row fit(String text, int width, int height, int maxFont, char family) {
        int step = LabelFont.step(family);
        int min = LabelFont.minimum(family);
        for (int font = snap(Math.min(maxFont, height), family); font >= min; font -= step) {
            int lines = lineCount(text, font, width, family);
            if (lines * font <= height) return new Row(0, font, lines);
        }
        return new Row(0, min, Math.max(1, height / min));
    }

    private static int snap(int font, char family) {
        int step = LabelFont.step(family);
        return Math.max(LabelFont.minimum(family), font / step * step);
    }

    static int lineCount(String text, int font, int width, char family) {
        double limit = width * 0.95 / font;
        double space = LabelFont.textWidth(" ", family);
        double used = 0;
        int lines = 1;
        for (String word : text.split(" ")) {
            double size = LabelFont.textWidth(word, family);
            if (used > 0 && used + space + size > limit) { lines++; used = 0; }
            used += (used > 0 ? space : 0) + size;
            // Palavra maior que a linha: a impressora a parte em pedaços.
            while (used > limit) { lines++; used -= limit; }
        }
        return lines;
    }
}
