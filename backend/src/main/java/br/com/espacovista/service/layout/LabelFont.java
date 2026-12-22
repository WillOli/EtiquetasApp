package br.com.espacovista.service.layout;

/**
 * Medidas das fontes da Zebra. A 0 é escalável; A (9 × 5 pontos) e D (18 × 10) são matrizes
 * que só crescem em múltiplos inteiros e têm letra mais estreita que alta.
 */
final class LabelFont {
    private static final int SMALLEST_SCALABLE = 8;

    private LabelFont() { }

    static boolean bitmap(char family) { return family == 'A' || family == 'D'; }

    static int step(char family) { return family == 'A' ? 9 : family == 'D' ? 18 : 1; }

    static int minimum(char family) { return bitmap(family) ? step(family) : SMALLEST_SCALABLE; }

    /** Largura do ^A. Igual à altura, as matrizes sairiam com quase o dobro da largura e o texto se sobreporia. */
    static int width(char family, int height) {
        return bitmap(family) ? Math.max(5, Math.round(height * 5 / 9f)) : height;
    }

    /** Largura do texto em múltiplos da altura. A fonte 0 foi conferida com as amostras impressas. */
    static double textWidth(String text, char family) {
        // Matriz: 5 pontos da letra + 1 de espaço para cada 9 de altura.
        if (bitmap(family)) return text.length() * 6 / 9.0;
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
