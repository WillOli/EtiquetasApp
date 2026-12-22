package br.com.espacovista.service.layout;

import static br.com.espacovista.service.ZplConstants.DOTS_PER_MM;

/** Etiqueta dupla de 40 × 25 mm. Medidas tiradas das amostras impressas na ZD230 em 22/12/2026. */
final class Pair40 {
    /** Espaço físico entre as duas etiquetas do rolo: 3 mm. */
    static final int GAP = 3 * DOTS_PER_MM;
    /** A impressão saía cerca de 1,75 mm acima do início da etiqueta; o ^LT desce o conteúdo todo. */
    static final int TOP_CORRECTION = 14;

    private Pair40() { }

    static FittedRows.Row[] rows(Sticker sticker, int width, String spacing, int fontScale, char family) {
        int usable = switch (spacing) {
            case "compact" -> 144;
            case "relaxed" -> 184;
            default -> 168;
        };
        return FittedRows.rows(sticker, width, usable, usable / 3, fontScale, family);
    }
}
