package br.com.espacovista.service.layout;

import java.util.List;

/** Página da etiqueta livre já em pontos: a mesma informação gera o ZPL e desenha o editor. */
public record FreePage(int width, int height, int topDots, List<Sticker> stickers, List<Item> items) {

    /**
     * @param index    posição do elemento no pedido
     * @param sticker  etiqueta física: na dupla, cada elemento aparece nas duas
     * @param overflow o elemento passa do limite da etiqueta e sairia cortado
     */
    public record Item(int index, int sticker, String type, int x, int y, int width, int height, int font, int lines,
                       String fontFamily, String alignment, boolean bold, int thickness, String text, boolean overflow) { }
}
