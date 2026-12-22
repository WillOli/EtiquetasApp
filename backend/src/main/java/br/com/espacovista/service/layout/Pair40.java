package br.com.espacovista.service.layout;

import static br.com.espacovista.service.ZplConstants.DOTS_PER_MM;

/**
 * Etiqueta dupla de 40 × 25 mm. Medidas tiradas das amostras impressas na ZD230 em 22/12/2026.
 * O nome do produto recebe um terço da altura; as outras linhas dividem o restante por igual.
 */
final class Pair40 {
    /** Espaço físico entre as duas etiquetas do rolo: 3 mm. */
    static final int GAP = 3 * DOTS_PER_MM;
    /** A impressão saía cerca de 1,75 mm acima do início da etiqueta; o ^LT desce o conteúdo todo. */
    static final int TOP_CORRECTION = 14;
    private static final int PRODUCT_MAX_FONT = 40;
    private static final int LINE_MAX_FONT = 26;
    private static final int MIN_FONT = 8;
    private static final int LINE_GAP = 4;

    private Pair40() { }

    record Row(int y, int font, int lines) { }

    static Row[] rows(Sticker sticker, int width, String spacing, int fontScale) {
        int usable = switch (spacing) {
            case "compact" -> 144;
            case "relaxed" -> 184;
            default -> 168;
        };
        int count = sticker.lines().size();
        int productBand = usable / 3;
        int lineBand = (usable - productBand) / (count - 1);
        int top = (sticker.height() - usable) / 2;
        Row[] rows = new Row[count];
        for (int i = 0; i < count; i++) {
            boolean product = i == sticker.productLine();
            int band = product ? productBand : lineBand;
            int maxFont = product ? PRODUCT_MAX_FONT : LINE_MAX_FONT;
            Row fit = fit(sticker.lines().get(i), width, band - LINE_GAP, maxFont * Math.max(100, fontScale) / 100);
            int font = fontScale < 100 ? Math.max(MIN_FONT, fit.font() * fontScale / 100) : fit.font();
            rows[i] = new Row(top + (band - font * fit.lines()) / 2, font, fit.lines());
            top += band;
        }
        return rows;
    }

    /** Maior letra em que o texto, quebrado por palavras, cabe na faixa. */
    private static Row fit(String text, int width, int height, int maxFont) {
        for (int font = Math.min(maxFont, height); font >= MIN_FONT; font--) {
            int lines = lineCount(text, font, width);
            if (lines * font <= height) return new Row(0, font, lines);
        }
        return new Row(0, MIN_FONT, Math.max(1, height / MIN_FONT));
    }

    static int lineCount(String text, int font, int width) {
        double limit = width * 0.95 / font;
        double used = 0;
        int lines = 1;
        for (String word : text.split(" ")) {
            double size = textWidth(word);
            if (used > 0 && used + textWidth(" ") + size > limit) { lines++; used = 0; }
            used += (used > 0 ? textWidth(" ") : 0) + size;
            // Palavra maior que a linha: a impressora a parte em pedaços.
            while (used > limit) { lines++; used -= limit; }
        }
        return lines;
    }

    /** Largura em múltiplos da altura da fonte 0, conferida com os textos das amostras impressas. */
    static double textWidth(String text) {
        double total = 0;
        for (char c : text.toCharArray()) {
            if (" .,:;'!|/()-Iiljtfr".indexOf(c) >= 0) total += 0.30;
            else if ("MWmw%@".indexOf(c) >= 0) total += 0.80;
            else if (c >= '0' && c <= '9') total += 0.50;
            else total += 0.54;
        }
        return total;
    }
}
