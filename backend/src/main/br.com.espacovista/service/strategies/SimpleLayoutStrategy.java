package service.strategies;
import static service.ZplSanitizer.sanitize;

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
        this.dataFabricacao = service.LabelDateFormatter.format(dataFabricacao);
        this.dataValidade = service.LabelDateFormatter.format(dataValidade);
        this.numeroImpressao = numeroImpressao;
        this.sizedWidthMm = 0;
        this.sizedHeightMm = 0;
    }

    public SimpleLayoutStrategy(String text, int quantity, String setor, String dataFabricacao,
                                String dataValidade, long numeroImpressao, int widthMm, int heightMm) {
        this.text = text;
        this.quantity = quantity;
        this.setor = setor != null ? setor : "";
        this.dataFabricacao = service.LabelDateFormatter.format(dataFabricacao);
        this.dataValidade = service.LabelDateFormatter.format(dataValidade);
        this.numeroImpressao = numeroImpressao;
        this.sizedWidthMm = widthMm;
        this.sizedHeightMm = heightMm;
    }

    @Override
    public String generateZpl() {
        int widthMm = sizedWidthMm > 0 ? sizedWidthMm : service.ZplConstants.LABEL_WIDTH_MM_SIXTY_TWO_MM;
        int heightMm = sizedHeightMm > 0 ? sizedHeightMm : service.ZplConstants.LABEL_HEIGHT_MM_SIXTY_TWO_MM;
        int pageWidth = widthMm * service.ZplConstants.DOTS_PER_MM;
        int pageHeight = heightMm * service.ZplConstants.DOTS_PER_MM;
        String[] fields = {
                sanitize(this.text.toUpperCase(java.util.Locale.ROOT)),
                "SETOR: " + sanitize(this.setor.toUpperCase(java.util.Locale.ROOT)),
                "FAB.: " + sanitize(this.dataFabricacao),
                "VAL.: " + sanitize(this.dataValidade),
                "REG.: "
        };
        StringBuilder zpl = new StringBuilder();
        for (int i = 0; i < this.quantity; i++) {
            fields[4] = "REG.: " + String.format("%05d", this.numeroImpressao + i);
            zpl.append("^XA\n^CI28\n^PW").append(pageWidth).append("\n^LL").append(pageHeight).append('\n');
            zpl.append(LabelGrid.home());
            LabelGrid.append(zpl, 0, pageWidth, pageHeight, fields, 100);
            zpl.append("^XZ\n");
        }
        return zpl.toString();
    }
}
