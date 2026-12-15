package service.strategies;
import static service.ZplSanitizer.sanitize;

import model.ProductionRequest;

public class ProductionLayoutStrategy implements ILabelStrategy {

    private final ProductionRequest request;

    public ProductionLayoutStrategy(ProductionRequest request) {
        this.request = request;
    }

    @Override
    public String generateZpl() {
        if (request.getLabelType() != null && request.getLabelType().isNewStockType()) {
            return generateForNewStock();
        }
        // Converte "2026-08-31" para "31/08/2026" diretamente via String
        String dataPrep = formatData(request.getDataPreparacao());
        String dataVal = formatData(request.getDataValidade());

        // Formata os horários se vierem no formato HH:mm (ex: "16:44" -> "16h 44min")
        String horaPrep = formatHora(request.getHorarioPreparo());
        String horaDesc = formatHora(request.getHorarioDescarte());

        String[] lines = {
                "ETIQUETA DE PRODUCAO",
                "Produto: " + sanitize(request.getProductName()),
                "Data Prep: " + sanitize(dataPrep),
                "Validade: " + sanitize(dataVal),
                "Hora Prep: " + sanitize(horaPrep),
                "Descarte: " + sanitize(horaDesc)
        };
        StringBuilder one = new StringBuilder();
        one.append("^XA\n^CI28\n^PW640\n^LL240\n");
        one.append(LabelGrid.home());
        LabelGrid.append(one, 0, 640, 240, lines, 100);
        one.append("^XZ\n");
        return one.toString().repeat(Math.max(1, request.getQuantity()));
    }

    private String generateForNewStock() {
        var type = request.getLabelType();
        int labelWidth = type.getWidthMm() * service.ZplConstants.DOTS_PER_MM;
        int labelHeight = type.getHeightMm() * service.ZplConstants.DOTS_PER_MM;
        int columns = type.isDoubleLabel() ? 2 : 1;
        int gap = type.isDoubleLabel() ? service.ZplConstants.GAP_HORIZONTAL_DOTS : 0;
        int pageWidth = columns * labelWidth + (type.isDoubleLabel() ? gap * 2 : 0);
        String prepDate = formatData(request.getDataPreparacao());
        String valDate = formatData(request.getDataValidade());
        String prepTime = formatHora(request.getHorarioPreparo());
        String discardTime = formatHora(request.getHorarioDescarte());
        String prepLabel = type.getWidthMm() <= 30 ? "Prep.: " : "Data Prep: ";
        String valLabel = type.getWidthMm() <= 30 ? "Val.: " : "Validade: ";
        String prepTimeLabel = type.getWidthMm() <= 30 ? "H. Prep.: " : "Hora Prep: ";
        String discardLabel = type.getWidthMm() <= 30 ? "Desc.: " : "Descarte: ";
        String[] lines = {
                "ETIQUETA DE PRODUÇÃO",
                "Produto: " + sanitize(request.getProductName()),
                sanitize(prepLabel + prepDate),
                sanitize(valLabel + valDate),
                sanitize(prepTimeLabel + prepTime),
                sanitize(discardLabel + discardTime)
        };
        StringBuilder zpl = new StringBuilder();
        int copies = Math.max(1, request.getQuantity());
        for (int copy = 0; copy < copies; copy++) {
            zpl.append("^XA\n^CI28\n^PW").append(pageWidth).append("\n^LL").append(labelHeight).append('\n');
            zpl.append(LabelGrid.home());
            for (int column = 0; column < columns; column++) {
                LabelGrid.append(zpl, column * (labelWidth + gap), labelWidth, labelHeight, lines, 100);
            }
            zpl.append("^XZ\n");
        }
        return zpl.toString();
    }

    private String formatData(String dateStr) {
        if (dateStr == null || !dateStr.contains("-")) return dateStr != null ? dateStr : "";
        String[] p = dateStr.split("-");
        if (p.length == 3) {
            return p[2] + "/" + p[1] + "/" + p[0]; // YYYY-MM-DD virou DD/MM/YYYY
        }
        return dateStr;
    }

    private String formatHora(String horaStr) {
        if (horaStr == null || horaStr.isEmpty()) return "";
        // Se vier como "16:44:00" ou "16:44", transforma em "16h 44min"
        String[] p = horaStr.split(":");
        if (p.length >= 2) {
            return p[0] + "h " + p[1] + "min";
        }
        return horaStr;
    }
}
