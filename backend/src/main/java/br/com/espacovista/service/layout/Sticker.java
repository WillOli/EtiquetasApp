package br.com.espacovista.service.layout;

import java.util.List;

/**
 * Uma etiqueta física dentro da página: posição da coluna, tamanho em dots e as linhas de texto.
 * As linhas já chegam sanitizadas pela strategy.
 */
public record Sticker(int x, int width, int height, List<String> lines) {
    public Sticker {
        lines = lines.stream().map(line -> line == null ? "" : line).toList();
    }
}
