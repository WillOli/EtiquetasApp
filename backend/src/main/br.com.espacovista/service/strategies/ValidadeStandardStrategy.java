package service.strategies;
import static service.ZplSanitizer.sanitize;

import model.ValidadePrintRequest;
import static service.ZplConstants.*;

public class ValidadeStandardStrategy extends AbstractTwoColumnStrategy {

    private final ValidadePrintRequest request;

    public ValidadeStandardStrategy(ValidadePrintRequest request) {
        super(request.getQuantity(), widthOf(request), 25);
        this.request = request;
    }

    @Override
    protected String generateLabelContent(int startX, int column) {
        int widthMm = widthOf(request);
        boolean narrow = widthMm <= 30;
        String product = sanitize(request.getProductName());
        String[] lines = narrow
                ? new String[] {
                    product,
                    "Fab.: " + sanitize(formatData(request.getDataFabricacao())),
                    "Abert.: " + sanitize(formatData(request.getDataAbertura())),
                    "Val.: " + sanitize(formatData(request.getDataValidade()))
                }
                : new String[] {
                    "Produto: " + product,
                    "Fab.: " + sanitize(formatData(request.getDataFabricacao())),
                    "Abert.: " + sanitize(formatData(request.getDataAbertura())),
                    "Val.: " + sanitize(formatData(request.getDataValidade()))
                };
        StringBuilder zpl = new StringBuilder();
        if (narrow) zpl.append("^FXVALIDITY_DOUBLE^FS\n");
        LabelGrid.append(zpl, startX, widthMm * DOTS_PER_MM, 25 * DOTS_PER_MM, lines, 100);
        return zpl.toString();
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
