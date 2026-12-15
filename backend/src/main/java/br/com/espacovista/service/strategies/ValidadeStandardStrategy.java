package br.com.espacovista.service.strategies;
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
        return new String[] {
                narrow ? product : "Produto: " + product,
                "Fab.: " + sanitize(formatData(request.getDataFabricacao())),
                "Abert.: " + sanitize(formatData(request.getDataAbertura())),
                "Val.: " + sanitize(formatData(request.getDataValidade()))
        };
    }

    /** Na dupla de 25 mm o laboratório permite alinhar cada posição de um jeito. */
    @Override
    protected boolean independentAlignment() {
        return widthOf(request) <= 30;
    }

    private static int widthOf(ValidadePrintRequest request) {
        return request.getLabelType() == null ? 40 : request.getLabelType().getWidthMm();
    }

    private String formatData(String dateStr) {
        if (dateStr == null || !dateStr.contains("-")) return dateStr != null ? dateStr : "";
        String[] p = dateStr.split("-");
        if (p.length == 3) {
            return p[2] + "/" + p[1] + "/" + p[0];
        }
        return dateStr;
    }
}
