package service.strategies;
import static service.ZplSanitizer.sanitize;

import static service.ZplConstants.*;

/**
 * Estratégia para imprimir a Etiqueta Dupla (Padrão / Standard).
 * Adaptada para herdar de AbstractTwoColumnStrategy e gerenciar o incremento
 * automático e sequencial do número de registro para cada coluna/etiqueta impressa.
 */
public class SimpleStandardStrategy extends AbstractTwoColumnStrategy {

    private final String text;
    private final String setor;
    private final String dataFabricacao;
    private final String dataValidade;
    private final int labelWidthMm;

    // ✅ Alterado para um contador mutável, permitindo avançar a cada coluna impressa
    private long currentRegistro;
    private final long initialRegistro;

    // Construtor principal recebendo o número base (long) para cálculo sequencial
    public SimpleStandardStrategy(String text, String setor, String dataFabricacao, String dataValidade, long registroInicial, int quantity) {
        this(text, setor, dataFabricacao, dataValidade, registroInicial, quantity, 40);
    }

    public SimpleStandardStrategy(String text, String setor, String dataFabricacao, String dataValidade,
                                  long registroInicial, int quantity, int labelWidthMm) {
        super(quantity, labelWidthMm, 25);
        this.text = (text != null) ? text : "";
        this.setor = (setor != null) ? setor : "";
        this.dataFabricacao = service.LabelDateFormatter.format(dataFabricacao);
        this.dataValidade = service.LabelDateFormatter.format(dataValidade);
        this.labelWidthMm = labelWidthMm;
        this.initialRegistro = registroInicial;
        this.currentRegistro = registroInicial;
    }

    /**
     * Gera o conteúdo ZPL adotando as mesmas dimensões e coordenadas da Etiqueta Simples.
     * A cada chamada (coluna 0 ou coluna 1), o registro é formatado e incrementado.
     */
    @Override
    protected void beforeGeneration() { currentRegistro = initialRegistro; }

    @Override
    protected String generateLabelContent(int startX, int column) {
        java.util.List<String> lines = new java.util.ArrayList<>();
        lines.add(sanitize(this.text.toUpperCase(java.util.Locale.ROOT)));
        if (!this.setor.isEmpty()) {
            lines.add("SETOR: " + sanitize(this.setor.toUpperCase(java.util.Locale.ROOT)));
        }
        if (!this.dataFabricacao.isEmpty()) lines.add("FAB.: " + sanitize(this.dataFabricacao));
        if (!this.dataValidade.isEmpty()) lines.add("VAL.: " + sanitize(this.dataValidade));
        lines.add("REG.: " + String.format("%05d", this.currentRegistro));
        this.currentRegistro++;

        StringBuilder content = new StringBuilder();
        LabelGrid.append(content, startX, this.labelWidthMm * DOTS_PER_MM, 25 * DOTS_PER_MM,
                lines.toArray(String[]::new), 100);
        return content.toString();
    }
}
