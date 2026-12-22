package br.com.espacovista.service.layout;

import java.util.List;

/**
 * Página com estilo aplicado. É a mesma informação usada para gerar o ZPL e para desenhar a prévia.
 *
 * @param topDots   correção vertical da etiqueta inteira (^LT); não muda o desenho, só onde a impressora começa
 */
public record PlacedPage(int width, int height, int topDots, String fontFamily, boolean border,
                         List<Sticker> stickers, List<Box> borders, List<PlacedField> fields) {

    /** Contorno de uma posição da página, desenhado quando o laboratório pede borda. */
    public record Box(int x, int width, int height) { }
}
