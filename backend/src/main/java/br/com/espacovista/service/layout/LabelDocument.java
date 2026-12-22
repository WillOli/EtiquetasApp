package br.com.espacovista.service.layout;

import java.util.List;

/** O que uma strategy quer imprimir, sem coordenadas nem ZPL: páginas, etiquetas e linhas. */
public record LabelDocument(List<LabelPage> pages) {
    public LabelDocument {
        pages = List.copyOf(pages);
    }
}
