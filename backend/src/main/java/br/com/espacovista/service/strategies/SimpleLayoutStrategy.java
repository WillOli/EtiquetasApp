package br.com.espacovista.service.strategies;

import br.com.espacovista.service.layout.LabelDocument;
import br.com.espacovista.service.layout.LabelPage;
import static br.com.espacovista.service.ZplSanitizer.sanitize;

public class SimpleLayoutStrategy implements ILabelStrategy {
    private final String text;
    private final int quantity;
    private final String setor;
    private final String dataFabricacao;
    private final String dataValidade;
    private final long numeroImpressao;
    private final int sizedWidthMm;
    private final int sizedHeightMm;

    public SimpleLayoutStrategy(String text, int quantity, String setor, String dataFabricacao, String dataValidade, long numeroImpressao) {
        this.text = text;
        this.quantity = quantity;
        this.setor = (setor != null) ? setor : "";
        this.dataFabricacao = br.com.espacovista.service.LabelDateFormatter.format(dataFabricacao);
        this.dataValidade = br.com.espacovista.service.LabelDateFormatter.format(dataValidade);
        this.numeroImpressao = numeroImpressao;
        this.sizedWidthMm = 0;
        this.sizedHeightMm = 0;
    }

    public SimpleLayoutStrategy(String text, int quantity, String setor, String dataFabricacao,
                                String dataValidade, long numeroImpressao, int widthMm, int heightMm) {
        this.text = text;
        this.quantity = quantity;
        this.setor = setor != null ? setor : "";
        this.dataFabricacao = br.com.espacovista.service.LabelDateFormatter.format(dataFabricacao);
        this.dataValidade = br.com.espacovista.service.LabelDateFormatter.format(dataValidade);
        this.numeroImpressao = numeroImpressao;
        this.sizedWidthMm = widthMm;
        this.sizedHeightMm = heightMm;
    }

    @Override
    public LabelDocument document() {
        int widthMm = sizedWidthMm > 0 ? sizedWidthMm : br.com.espacovista.service.ZplConstants.LABEL_WIDTH_MM_SIXTY_TWO_MM;
        int heightMm = sizedHeightMm > 0 ? sizedHeightMm : br.com.espacovista.service.ZplConstants.LABEL_HEIGHT_MM_SIXTY_TWO_MM;
        int pageWidth = widthMm * br.com.espacovista.service.ZplConstants.DOTS_PER_MM;
        int pageHeight = heightMm * br.com.espacovista.service.ZplConstants.DOTS_PER_MM;
        String product = sanitize(this.text.toUpperCase(java.util.Locale.ROOT));
        String sector = "SETOR: " + sanitize(this.setor.toUpperCase(java.util.Locale.ROOT));
        String manufacturing = "FAB.: " + sanitize(this.dataFabricacao);
        String validity = "VAL.: " + sanitize(this.dataValidade);
        java.util.List<LabelPage> pages = new java.util.ArrayList<>();
        for (int i = 0; i < this.quantity; i++) {
            // Cada etiqueta física recebe o próximo registro reservado.
            String registration = "REG.: " + String.format("%05d", this.numeroImpressao + i);
            pages.add(LabelPage.single(pageWidth, pageHeight, product, sector, manufacturing, validity, registration));
        }
        return new LabelDocument(pages);
    }
}
