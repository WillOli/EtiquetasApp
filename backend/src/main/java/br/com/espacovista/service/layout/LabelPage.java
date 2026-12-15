package br.com.espacovista.service.layout;

import java.util.List;

/**
 * Uma página ZPL (^XA … ^XZ).
 *
 * @param columns              quantas posições a página tem (1 ou 2), mesmo se a última página dupla vier com uma só etiqueta
 * @param independentAlignment cada posição da página dupla usa o próprio alinhamento do laboratório
 */
public record LabelPage(int width, int height, int columns, List<Sticker> stickers, boolean independentAlignment) {
    public LabelPage {
        stickers = List.copyOf(stickers);
        if (stickers.isEmpty()) throw new IllegalArgumentException("Página sem etiquetas.");
    }

    public static LabelPage single(int width, int height, String... lines) {
        return new LabelPage(width, height, 1, List.of(new Sticker(0, width, height, List.of(lines))), false);
    }

    public int stickerWidth() {
        return stickers.get(0).width();
    }
}
