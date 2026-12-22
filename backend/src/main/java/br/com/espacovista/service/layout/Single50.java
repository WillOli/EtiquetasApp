package br.com.espacovista.service.layout;

/**
 * Etiqueta simples horizontal de 50 mm de largura (25 ou 30 mm de altura).
 * O bloco de texto fica centralizado e longe do corte, porque a posição vertical variou
 * alguns milímetros entre as amostras impressas em 22/12/2026.
 */
final class Single50 {
    private Single50() { }

    static FittedRows.Row[] rows(Sticker sticker, int width, String spacing, int fontScale, char family) {
        int margin = sticker.height() > 200 ? 28 : 14;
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
