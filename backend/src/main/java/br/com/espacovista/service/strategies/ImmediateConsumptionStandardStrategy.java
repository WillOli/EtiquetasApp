package br.com.espacovista.service.strategies;
import static br.com.espacovista.service.ZplSanitizer.sanitize;
import br.com.espacovista.model.ImmediateConsumptionRequest;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;


public class ImmediateConsumptionStandardStrategy extends AbstractTwoColumnStrategy {
    private final ImmediateConsumptionRequest request;

    public ImmediateConsumptionStandardStrategy(ImmediateConsumptionRequest request) {
        super(request.getQuantity(), widthOf(request), 25);
        this.request = request;
    }

    @Override
    protected String[] labelLines(int column) {
        int widthMm = widthOf(request);
        String product = sanitize(request.getProductName());
        String manufacturing = sanitize(request.getDataFabricacao() != null && !request.getDataFabricacao().isEmpty()
                ? br.com.espacovista.service.LabelDateFormatter.format(request.getDataFabricacao())
                : LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        String validity = sanitize(br.com.espacovista.service.LabelDateFormatter.format(request.getValidade()));
        return widthMm <= 30
                ? new String[] {
                    "CONSUMO IMEDIATO",
                    "Produto: " + product,
                    "Fab.: " + manufacturing,
                    "Val.: " + validity
                }
                : new String[] {
                    "CONSUMO IMEDIATO",
                    product.toUpperCase(java.util.Locale.ROOT),
                    "FAB.: " + manufacturing,
                    "VAL.: " + validity
                };
    }

    @Override
    protected int productLine() { return 1; }

    private static int widthOf(ImmediateConsumptionRequest request) {
        return request.getLabelType() == null ? 40 : request.getLabelType().getWidthMm();
    }
}
