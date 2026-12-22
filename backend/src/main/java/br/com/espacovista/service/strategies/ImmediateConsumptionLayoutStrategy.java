package br.com.espacovista.service.strategies;

import br.com.espacovista.service.layout.LabelDocument;
import br.com.espacovista.service.layout.LabelPage;
import static br.com.espacovista.service.ZplSanitizer.sanitize;
import br.com.espacovista.model.ImmediateConsumptionRequest;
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
        int pageWidth = widthMm * br.com.espacovista.service.ZplConstants.DOTS_PER_MM;
        int pageHeight = heightMm * br.com.espacovista.service.ZplConstants.DOTS_PER_MM;
        String productName = sanitize(request.getProductName());
        String dataFabricacao = sanitize(request.getDataFabricacao() != null && !request.getDataFabricacao().isEmpty()
                ? br.com.espacovista.service.LabelDateFormatter.format(request.getDataFabricacao())
                : LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        String validade = sanitize(br.com.espacovista.service.LabelDateFormatter.format(request.getValidade()));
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
        LabelPage page = LabelPage.single(pageWidth, pageHeight, 1, lines);
        return new LabelDocument(java.util.Collections.nCopies(Math.max(1, request.getQuantity()), page));
    }
}
