package br.com.espacovista.service.strategies;

import br.com.espacovista.service.layout.LabelDocument;
import br.com.espacovista.service.layout.LabelPage;
import br.com.espacovista.service.layout.Sticker;
import br.com.espacovista.service.LabelDateFormatter;
import static br.com.espacovista.service.ZplSanitizer.sanitize;

import br.com.espacovista.model.PrintRequest;
import br.com.espacovista.model.ProductionRequest;

public class ProductionLayoutStrategy implements ILabelStrategy {

    private final ProductionRequest request;

    public ProductionLayoutStrategy(ProductionRequest request) {
        this.request = request;
    }

    @Override
    public LabelDocument document() {
        if (request.getLabelType() != null && request.getLabelType() == PrintRequest.LabelType.STANDARD) {
            return generateForPair40();
        }
        if (request.getLabelType() != null && request.getLabelType().isNewStockType()) {
            return generateForNewStock();
        }
        // Converte "2026-08-31" para "31/08/2026"
        String dataPrep = LabelDateFormatter.format(request.getDataPreparacao());
        String dataVal = LabelDateFormatter.format(request.getDataValidade());

        // Formata os horários se vierem no formato HH:mm (ex: "16:44" -> "16h 44min")
        String horaPrep = formatHora(request.getHorarioPreparo());
        String horaDesc = formatHora(request.getHorarioDescarte());

        String[] lines = {
                "ETIQUETA DE PRODUÇÃO",
                "Produto: " + sanitize(request.getProductName()),
                "Data Prep: " + sanitize(dataPrep),
                "Validade: " + sanitize(dataVal),
                "Hora Prep: " + sanitize(horaPrep),
                "Descarte: " + sanitize(horaDesc)
        };
        // Etiqueta contínua de 80 × 25 mm, a mesma dos outros módulos. Com 30 mm o descarte saía fora do papel.
        LabelPage page = LabelPage.single(640, 200, 1, lines);
        return new LabelDocument(java.util.Collections.nCopies(Math.max(1, request.getQuantity()), page));
    }

    /** Dupla de 40 mm: data e hora do preparo dividem a linha para sobrar altura para o produto. */
    private LabelDocument generateForPair40() {
        String[] lines = {
                "PRODUÇÃO",
                sanitize(request.getProductName()).toUpperCase(java.util.Locale.ROOT),
                sanitize("PREP.: " + LabelDateFormatter.format(request.getDataPreparacao()) + " " + shortTime(request.getHorarioPreparo())),
                sanitize("DESCARTE: " + shortTime(request.getHorarioDescarte())),
                sanitize("VAL.: " + LabelDateFormatter.format(request.getDataValidade()))
        };
        LabelPage page = LabelPage.pair(40, 25, 1, lines, lines, false);
        return new LabelDocument(java.util.Collections.nCopies(Math.max(1, request.getQuantity()), page));
    }

    private static String shortTime(String time) {
        return time == null ? "" : time.length() > 5 ? time.substring(0, 5) : time;
    }

    private LabelDocument generateForNewStock() {
        var type = request.getLabelType();
        int labelWidth = type.getWidthMm() * br.com.espacovista.service.ZplConstants.DOTS_PER_MM;
        int labelHeight = type.getHeightMm() * br.com.espacovista.service.ZplConstants.DOTS_PER_MM;
        int columns = type.isDoubleLabel() ? 2 : 1;
        int gap = type.isDoubleLabel() ? br.com.espacovista.service.ZplConstants.GAP_HORIZONTAL_DOTS : 0;
        int pageWidth = columns * labelWidth + (type.isDoubleLabel() ? gap * 2 : 0);
        String prepDate = LabelDateFormatter.format(request.getDataPreparacao());
        String valDate = LabelDateFormatter.format(request.getDataValidade());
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
        java.util.List<Sticker> stickers = new java.util.ArrayList<>();
        for (int column = 0; column < columns; column++) {
            stickers.add(new Sticker(column * (labelWidth + gap), labelWidth, labelHeight, java.util.List.of(lines), 1));
        }
        LabelPage page = new LabelPage(pageWidth, labelHeight, columns, stickers, false);
        return new LabelDocument(java.util.Collections.nCopies(Math.max(1, request.getQuantity()), page));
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
