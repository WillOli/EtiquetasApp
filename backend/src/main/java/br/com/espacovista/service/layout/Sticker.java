package br.com.espacovista.service.layout;

import java.util.List;

/**
 * Uma etiqueta física dentro da página: posição horizontal, tamanho em dots e linhas de texto.
 * As linhas já chegam sanitizadas; a ordem é a ordem de impressão.
 *
 * @param productLine índice da linha com o nome do produto, destacado em todos os formatos, menos na dupla de 25 mm
 */
public record Sticker(int x, int width, int height, List<String> lines, int productLine) {
    public Sticker {
        lines = List.copyOf(lines);
    }

    public Sticker(int x, int width, int height, List<String> lines) { this(x, width, height, lines, 0); }
}
