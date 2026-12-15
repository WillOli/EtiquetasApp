package service.strategies;
import static service.ZplSanitizer.sanitize;
import model.ImmediateConsumptionRequest;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;


public class ImmediateConsumptionStandardStrategy extends AbstractTwoColumnStrategy {
    private final ImmediateConsumptionRequest request;

    public ImmediateConsumptionStandardStrategy(ImmediateConsumptionRequest request) {
        super(request.getQuantity(), widthOf(request), 25);
        this.request = request;
    }

    @Override
    public String generateLabelContent(int startX, int column) {
        int widthMm = widthOf(request);
        String product = sanitize(request.getProductName());
        String manufacturing = sanitize(request.getDataFabricacao() != null && !request.getDataFabricacao().isEmpty()
                ? service.LabelDateFormatter.format(request.getDataFabricacao())
                : LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        String validity = sanitize(service.LabelDateFormatter.format(request.getValidade()));
        String[] lines = widthMm <= 30
                ? new String[] {
                    "CONSUMO IMEDIATO",
                    "Produto: " + product,
                    "Fab.: " + manufacturing,
                    "Val.: " + validity
                }
                : new String[] {
                    "CONSUMO IMEDIATO",
                    "Produto: " + product,
                    "Fabricação: " + manufacturing,
                    "Validade: " + validity
                };
        StringBuilder zpl = new StringBuilder();
        LabelGrid.append(zpl, startX, widthMm * service.ZplConstants.DOTS_PER_MM, 25 * service.ZplConstants.DOTS_PER_MM, lines, 100);
        return zpl.toString();
    }

    private static int widthOf(ImmediateConsumptionRequest request) {
        return request.getLabelType() == null ? 40 : request.getLabelType().getWidthMm();
    }
}
