package service.strategies;
import static service.ZplSanitizer.sanitize;

import model.ValidadePrintRequest;
import static service.ZplConstants.*;

public class ValidadeLayoutStrategy implements ILabelStrategy {
    private final ValidadePrintRequest request;
    private final int sizedWidthMm;
    private final int sizedHeightMm;

    public ValidadeLayoutStrategy(ValidadePrintRequest request) {
        this.request = request;
        this.sizedWidthMm = 0;
        this.sizedHeightMm = 0;
    }

    public ValidadeLayoutStrategy(ValidadePrintRequest request, int widthMm, int heightMm) {
        this.request = request;
        this.sizedWidthMm = widthMm;
        this.sizedHeightMm = heightMm;
    }

    @Override
    public String generateZpl() {
        int widthMm = sizedWidthMm > 0 ? sizedWidthMm : LABEL_WIDTH_MM_SIXTY_TWO_MM;
        int heightMm = sizedHeightMm > 0 ? sizedHeightMm : LABEL_HEIGHT_MM_SIXTY_TWO_MM;
        int pageWidth = widthMm * DOTS_PER_MM;
        int pageHeight = heightMm * DOTS_PER_MM;
        String product = sanitize(request.getProductName());
        String[] lines = sizedWidthMm == 0
                ? new String[] {
                    "ETIQUETA DE VALIDADE",
                    "Produto: " + product,
                    "Fabricacao: " + sanitize(formatData(request.getDataFabricacao())),
                    "Data Abertura: " + sanitize(formatData(request.getDataAbertura())),
                    "Validade (aberto): " + sanitize(formatData(request.getDataValidade()))
                }
                : new String[] {
                    "ETIQUETA DE VALIDADE",
                    "Produto: " + product,
                    (widthMm <= 30 ? "Fab.: " : "Fabricação: ") + sanitize(formatData(request.getDataFabricacao())),
                    (widthMm <= 30 ? "Abert.: " : "Abertura: ") + sanitize(formatData(request.getDataAbertura())),
                    (widthMm <= 30 ? "Val.: " : "Validade: ") + sanitize(formatData(request.getDataValidade()))
                };
        StringBuilder zpl = new StringBuilder();
        int quantity = request.getQuantity() > 0 ? request.getQuantity() : 1;
        for (int copy = 0; copy < quantity; copy++) {
            zpl.append("^XA\n^CI28\n^PW").append(pageWidth).append("\n^LL").append(pageHeight).append('\n');
            zpl.append(LabelGrid.home());
            LabelGrid.append(zpl, 0, pageWidth, pageHeight, lines, 100);
            zpl.append("^XZ\n");
        }
        return zpl.toString();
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
