package br.com.espacovista.service.layout;

import java.util.List;

import static br.com.espacovista.service.ZplConstants.*;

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
        return single(width, height, 0, lines);
    }

    public static LabelPage single(int width, int height, int productLine, String[] lines) {
        return new LabelPage(width, height, 1, List.of(new Sticker(0, width, height, List.of(lines), productLine)), false);
    }

    /** Duas etiquetas lado a lado. A de 40 mm usa a distância real do rolo; a de 25 mm, a geometria original. */
    public static LabelPage pair(int widthMm, int heightMm, int productLine, String[] left, String[] right,
                                 boolean independentAlignment) {
        int width = widthMm * DOTS_PER_MM;
        int height = heightMm * DOTS_PER_MM;
        boolean wide = widthMm == LABEL_WIDTH_MM_STANDARD;
        int gap = wide ? Pair40.GAP : GAP_HORIZONTAL_DOTS;
        // A ZD230 centraliza o ^PW no rolo: na dupla de 40 mm a página termina junto com a segunda etiqueta.
        int pageWidth = width * 2 + (wide ? gap : gap * 2);
        return new LabelPage(pageWidth, height, 2, List.of(
                new Sticker(0, width, height, List.of(left), productLine),
                new Sticker(width + gap, width, height, List.of(right), productLine)), independentAlignment);
    }

    public int stickerWidth() {
        return stickers.get(0).width();
    }
}
