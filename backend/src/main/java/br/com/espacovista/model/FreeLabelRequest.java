package br.com.espacovista.model;

import java.util.List;

/** Etiqueta montada pelo usuário no laboratório: textos, linhas e molduras em posições livres. */
public class FreeLabelRequest {
    private String title;
    private int quantity;
    private PrintRequest.LabelType labelType;
    private List<Element> elements;

    /**
     * Posições e tamanhos em milímetros, a partir do canto superior esquerdo da etiqueta.
     *
     * @param type      text, hline, vline ou box
     * @param text      aceita {hoje}, {hoje+N} e {hora}, trocados na hora de imprimir
     * @param sizeMm    altura da letra
     * @param thickness espessura de linhas e molduras, em pontos (8 por mm)
     */
    public record Element(String type, String text, double xMm, double yMm, double widthMm, double heightMm,
                          double sizeMm, String fontFamily, String alignment, boolean bold, int thickness) { }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public PrintRequest.LabelType getLabelType() { return labelType; }
    public void setLabelType(PrintRequest.LabelType labelType) { this.labelType = labelType; }
    public List<Element> getElements() { return elements; }
    public void setElements(List<Element> elements) { this.elements = elements; }
}
