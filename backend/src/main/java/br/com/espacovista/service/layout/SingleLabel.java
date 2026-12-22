package br.com.espacovista.service.layout;

import static br.com.espacovista.service.ZplConstants.DOTS_PER_MM;

/**
 * Etiquetas de uma coluna: contínua de 80 × 25 mm e horizontais de 50 × 25 e 50 × 30 mm.
 * O bloco de texto fica centralizado e longe do corte, porque a posição vertical variou
 * entre as amostras impressas na ZD230 em 22/12/2026.
 */
final class SingleLabel {
    private SingleLabel() { }

    private static boolean wide(int width) { return width == 80 * DOTS_PER_MM; }

    /** No rolo de 80 mm as quatro amostras saíram de 0,6 a 1,7 mm acima do previsto; o ^LT desce 1 mm. */
    static int topCorrection(int width) { return wide(width) ? DOTS_PER_MM : 0; }

    static FittedRows.Row[] rows(Sticker sticker, int width, String spacing, int fontScale, char family) {
        int margin = wide(sticker.width()) ? 16 : sticker.height() > 200 ? 28 : 14;
        int usable = sticker.height() - 2 * switch (spacing) {
            case "compact" -> margin + 10;
            case "relaxed" -> margin - 8;
            default -> margin;
        };
        // O produto vale por duas linhas comuns.
        return FittedRows.rows(sticker, width, usable, usable * 2 / (sticker.lines().size() + 1), fontScale, family);
    }

    /** O ajuste vertical move o bloco inteiro e para antes de qualquer linha sair da etiqueta. */
    static int clampOffset(FittedRows.Row[] rows, int offset, int height) {
        FittedRows.Row last = rows[rows.length - 1];
        int bottom = height - FittedRows.LINE_GAP - (last.y() + last.font() * last.lines());
        return Math.max(-rows[0].y(), Math.min(Math.max(0, bottom), offset));
    }
}
