package br.com.espacovista.service;

import br.com.espacovista.model.FreeLabelRequest;
import br.com.espacovista.model.ImmediateConsumptionRequest;
import br.com.espacovista.model.PrintRequest;
import br.com.espacovista.model.ProductionRequest;
import br.com.espacovista.model.ValidadePrintRequest;

/** Stable application boundary for HTTP controllers or another Java application. */
public interface LabelPrintingUseCase {
    void printLabels(PrintRequest request);
    void printValidadeLabel(ValidadePrintRequest request);
    void printImmediateConsumptionLabel(ImmediateConsumptionRequest request);
    void printProductionLabel(ProductionRequest request);
    void printFreeLabel(FreeLabelRequest request);
}
