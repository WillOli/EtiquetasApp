package service;

import model.ImmediateConsumptionRequest;
import model.LabelStyle;
import model.PrintRequest;
import model.ProductionRequest;
import model.ValidadePrintRequest;
import service.layout.LabelRenderer;
import service.layout.PlacedPage;
import service.strategies.ILabelStrategy;
import validation.PrintRequestValidator;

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

    private static PlacedPage firstPage(ILabelStrategy strategy, LabelStyle style) {
        return LabelRenderer.place(strategy.document().pages().get(0), style == null ? new LabelStyle() : style);
    }
}
