package br.com.espacovista.service;

import br.com.espacovista.model.FreeLabelRequest;
import br.com.espacovista.model.ImmediateConsumptionRequest;
import br.com.espacovista.model.LabelStyle;
import br.com.espacovista.model.PrintRequest;
import br.com.espacovista.model.ProductionRequest;
import br.com.espacovista.model.ValidadePrintRequest;
import br.com.espacovista.service.layout.FreeLabelRenderer;
import br.com.espacovista.service.layout.FreePage;
import br.com.espacovista.service.layout.LabelRenderer;
import br.com.espacovista.service.layout.PlacedPage;
import br.com.espacovista.service.strategies.ILabelStrategy;
import br.com.espacovista.validation.PrintRequestValidator;

/**
 * Prévia do laboratório de estilo: usa as mesmas strategies e o mesmo {@link LabelRenderer}
 * da impressão, sem consumir a sequência de registros e sem falar com a impressora.
 */
public final class LabelPreviewService {
    /** Registro mostrado na prévia da etiqueta simples; o número real só é reservado ao imprimir. */
    static final long PREVIEW_REGISTRATION = 1L;

    private LabelPreviewService() { }

    public static PlacedPage preview(PrintRequest request) {
        PrintRequestValidator.validatePreview(request.getLabelType(), request.getStyle());
        if (request.getText() == null) request.setText("");
        if (request.getSetor() == null) request.setSetor("");
        request.setQuantity(1);
        return firstPage(PrinterStrategyFactory.getStrategy(request, PREVIEW_REGISTRATION), request.getStyle());
    }

    public static PlacedPage preview(ValidadePrintRequest request) {
        PrintRequestValidator.validatePreview(request.getLabelType(), request.getStyle());
        request.setQuantity(1);
        return firstPage(PrinterStrategyFactory.getStrategy(request), request.getStyle());
    }

    public static PlacedPage preview(ImmediateConsumptionRequest request) {
        PrintRequestValidator.validatePreview(request.getLabelType(), request.getStyle());
        request.setQuantity(1);
        return firstPage(PrinterStrategyFactory.getStrategy(request), request.getStyle());
    }

    public static PlacedPage preview(ProductionRequest request) {
        PrintRequestValidator.validatePreview(request.getLabelType(), request.getStyle());
        request.setQuantity(1);
        return firstPage(PrinterStrategyFactory.getStrategy(request), request.getStyle());
    }

    /** Etiqueta livre: as posições escolhidas no editor, com datas e hora do momento. */
    public static FreePage preview(FreeLabelRequest request) {
        PrintRequestValidator.validatePreview(request);
        return FreeLabelRenderer.place(request, java.time.LocalDateTime.now());
    }

    private static PlacedPage firstPage(ILabelStrategy strategy, LabelStyle style) {
        return LabelRenderer.place(strategy.document().pages().get(0), style == null ? new LabelStyle() : style);
    }
}
