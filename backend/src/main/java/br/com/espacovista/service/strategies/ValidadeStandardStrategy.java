package br.com.espacovista.service.strategies;
import br.com.espacovista.service.LabelDateFormatter;
import static br.com.espacovista.service.ZplSanitizer.sanitize;

import br.com.espacovista.model.ValidadePrintRequest;
import static br.com.espacovista.service.ZplConstants.*;

public class ValidadeStandardStrategy extends AbstractTwoColumnStrategy {

    private final ValidadePrintRequest request;

    public ValidadeStandardStrategy(ValidadePrintRequest request) {
        super(request.getQuantity(), widthOf(request), 25);
        this.request = request;
    }

    @Override
    protected String[] labelLines(int column) {
        String product = sanitize(request.getProductName());
        boolean narrow = widthOf(request) <= 30;
        if (!narrow) return new String[] {
                "VALIDADE",
                product.toUpperCase(java.util.Locale.ROOT),
                "FAB.: " + sanitize(LabelDateFormatter.format(request.getDataFabricacao())),
                "ABERT.: " + sanitize(LabelDateFormatter.format(request.getDataAbertura())),
                "VAL.: " + sanitize(LabelDateFormatter.format(request.getDataValidade()))
        };
        return new String[] {
                product,
                "Fab.: " + sanitize(LabelDateFormatter.format(request.getDataFabricacao())),
                "Abert.: " + sanitize(LabelDateFormatter.format(request.getDataAbertura())),
                "Val.: " + sanitize(LabelDateFormatter.format(request.getDataValidade()))
        };
    }

    @Override
    protected int productLine() { return widthOf(request) <= 30 ? 0 : 1; }

    /** Na dupla de 25 mm o laboratório permite alinhar cada posição de um jeito. */
    @Override
    protected boolean independentAlignment() {
        return widthOf(request) <= 30;
    }

    private static int widthOf(ValidadePrintRequest request) {
        return request.getLabelType() == null ? 40 : request.getLabelType().getWidthMm();
    }
}
