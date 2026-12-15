package br.com.espacovista.service.layout;

import java.util.List;

/**
 * Página com estilo aplicado. É a mesma informação usada para gerar o ZPL e para desenhar a prévia.
 *
 * @param shiftDots deslocamento horizontal da etiqueta inteira (^LS), usado nas etiquetas de 50 mm
 */
public record PlacedPage(int width, int height, int shiftDots, String fontFamily, boolean border,
                         List<Sticker> stickers, List<Box> borders, List<PlacedField> fields) {

    /** Contorno de uma posição da página, desenhado quando o laboratório pede borda. */
    public record Box(int x, int width, int height) { }
}
