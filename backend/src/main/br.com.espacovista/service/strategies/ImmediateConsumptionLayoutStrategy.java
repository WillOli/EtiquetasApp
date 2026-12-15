package service.strategies;

import service.layout.LabelDocument;
import service.layout.LabelPage;
import static service.ZplSanitizer.sanitize;
import model.ImmediateConsumptionRequest;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class ImmediateConsumptionLayoutStrategy implements ILabelStrategy {
    private final ImmediateConsumptionRequest request;
    private final int sizedWidthMm;
    private final int sizedHeightMm;

    public ImmediateConsumptionLayoutStrategy(ImmediateConsumptionRequest request) {
        this.request = request;
        this.sizedWidthMm = 0;
        this.sizedHeightMm = 0;
    }

    public ImmediateConsumptionLayoutStrategy(ImmediateConsumptionRequest request, int widthMm, int heightMm) {
        this.request = request;
        this.sizedWidthMm = widthMm;
        this.sizedHeightMm = heightMm;
    }

    @Override
    public LabelDocument document() {
        int widthMm = sizedWidthMm > 0 ? sizedWidthMm : 80;
        int heightMm = sizedHeightMm > 0 ? sizedHeightMm : 25;
        int pageWidth = widthMm * service.ZplConstants.DOTS_PER_MM;
        int pageHeight = heightMm * service.ZplConstants.DOTS_PER_MM;
        String productName = sanitize(request.getProductName());
        String dataFabricacao = sanitize(request.getDataFabricacao() != null && !request.getDataFabricacao().isEmpty()
                ? service.LabelDateFormatter.format(request.getDataFabricacao())
                : LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        String validade = sanitize(service.LabelDateFormatter.format(request.getValidade()));
        String[] lines = sizedWidthMm == 0
                ? new String[] {
                    "CONSUMO IMEDIATO",
                    "Produto: " + productName,
                    "Data de Fabricação: " + dataFabricacao,
                    "Validade: " + validade
                }
                : new String[] {
                    "CONSUMO IMEDIATO",
                    "Produto: " + productName,
                    (widthMm <= 30 ? "Fab.: " : "Fabricação: ") + dataFabricacao,
                    "Validade: " + validade
                };
        LabelPage page = LabelPage.single(pageWidth, pageHeight, lines);
        return new LabelDocument(java.util.Collections.nCopies(Math.max(1, request.getQuantity()), page));
    }
}
