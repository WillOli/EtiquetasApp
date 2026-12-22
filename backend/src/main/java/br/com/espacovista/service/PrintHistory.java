package br.com.espacovista.service;

import br.com.espacovista.model.PrintRecord;

/** Destino dos pedidos já processados. */
@FunctionalInterface
public interface PrintHistory {
    PrintHistory NONE = record -> { };

    void add(PrintRecord record);
}
