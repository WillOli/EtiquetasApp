package br.com.espacovista.service.layout;

/**
 * Um texto já posicionado, em dots, como sairá no ^FO/^A/^FB.
 *
 * @param sticker   índice da etiqueta na página
 * @param alignment left, center ou right
 */
public record PlacedField(int sticker, int x, int y, int font, int width, int lines, String alignment, String text) { }
