package br.com.espacovista.validation;

import br.com.espacovista.model.*;
import br.com.espacovista.service.ZplSanitizer;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Set;

/** Regras dos pedidos de impressão. Também normaliza textos e espaços do próprio pedido. */
public final class PrintRequestValidator {
    public static final int MAX_PRODUCT_LENGTH = 80;
    public static final int MAX_SECTOR_LENGTH = 40;
    public static final int MIN_QUANTITY = 1;
    public static final int MAX_QUANTITY = 50;

    private static final DateTimeFormatter BRAZILIAN_DATE =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final Set<String> ALIGNMENTS = Set.of("left", "center", "right");

    private PrintRequestValidator() { }

    // ---------- Pedidos ----------

    public static void validate(PrintRequest request) {
        requirePresent(request, "Requisição de impressão não pode ser vazia.");
        request.setText(requireProductName(request.getText()));
        request.setSetor(requireText(request.getSetor(), "Setor", MAX_SECTOR_LENGTH));
        request.setDataFabricacao(trimNullable(request.getDataFabricacao()));
        request.setDataValidade(trimNullable(request.getDataValidade()));
        validateCommon(request.getQuantity(), request.getLabelType(), request.getStyle());

        LocalDate fabricacao = requireDate(request.getDataFabricacao(), "Data de fabricação");
        LocalDate validade = requireDate(request.getDataValidade(), "Data de validade");
        requireOrder(fabricacao, validade, "A data de validade não pode ser anterior à data de fabricação.");
        requireNotExpired(validade);
    }

    public static void validate(ValidadePrintRequest request) {
        requirePresent(request, "Requisição de etiqueta de validade não pode ser vazia.");
        request.setProductName(requireProductName(request.getProductName()));
        request.setDataFabricacao(trimNullable(request.getDataFabricacao()));
        request.setDataAbertura(trimNullable(request.getDataAbertura()));
        request.setDataValidade(trimNullable(request.getDataValidade()));
        validateCommon(request.getQuantity(), request.getLabelType(), request.getStyle());

        LocalDate fabricacao = requireDate(request.getDataFabricacao(), "Data de fabricação");
        LocalDate abertura = requireDate(request.getDataAbertura(), "Data de abertura");
        LocalDate validade = requireDate(request.getDataValidade(), "Data de validade");
        requireOrder(fabricacao, abertura, "A data de abertura não pode ser anterior à data de fabricação.");
        requireOrder(abertura, validade, "A data de validade não pode ser anterior à data de abertura.");
        requireNotExpired(validade);
    }

    public static void validate(ImmediateConsumptionRequest request) {
        requirePresent(request, "Requisição de consumo imediato não pode ser vazia.");
        request.setProductName(requireProductName(request.getProductName()));
        request.setDataFabricacao(trimNullable(request.getDataFabricacao()));
        request.setValidade(trimNullable(request.getValidade()));
        validateCommon(request.getQuantity(), request.getLabelType(), request.getStyle());

        LocalDate fabricacao = requireDate(request.getDataFabricacao(), "Data de fabricação");
        LocalDate validade = requireDate(request.getValidade(), "Data de validade");
        requireOrder(fabricacao, validade, "A data de validade não pode ser anterior à data de fabricação.");
        requireNotExpired(validade);
    }

    public static void validate(ProductionRequest request) {
        requirePresent(request, "Requisição de produção não pode ser vazia.");
        request.setProductName(requireProductName(request.getProductName()));
        request.setDataPreparacao(trimNullable(request.getDataPreparacao()));
        request.setHorarioPreparo(trimNullable(request.getHorarioPreparo()));
        request.setHorarioDescarte(trimNullable(request.getHorarioDescarte()));
        request.setDataValidade(trimNullable(request.getDataValidade()));
        validateCommon(request.getQuantity(), request.getLabelType(), request.getStyle());

        LocalDate preparacao = requireDate(request.getDataPreparacao(), "Data de preparação");
        requireTime(request.getHorarioPreparo(), "Horário de preparo");
        requireTime(request.getHorarioDescarte(), "Horário de descarte");
        LocalDate validade = requireDate(request.getDataValidade(), "Data de validade");
        requireOrder(preparacao, validade, "A data de validade não pode ser anterior à data de preparação.");
        requireNotExpired(validade);
    }

    /**
     * Prévia do laboratório: exige formato e estilo válidos, mas aceita campos ainda vazios
     * para desenhar a etiqueta enquanto o operador digita.
     */
    public static void validatePreview(PrintRequest.LabelType labelType, LabelStyle style) {
        validateLabelType(labelType);
        validateStyle(style);
    }

    /** Nome sem comandos ZPL e dentro do limite; a mesma regra vale para o cadastro de produtos. */
    public static String requireProductName(String value) {
        return requireText(value, "Nome do produto", MAX_PRODUCT_LENGTH);
    }

    // ---------- Regras comuns ----------

    private static void validateCommon(int quantity, PrintRequest.LabelType labelType, LabelStyle style) {
        if (quantity < MIN_QUANTITY)
            throw new RequestValidationException("A quantidade deve ser maior ou igual a " + MIN_QUANTITY + ".");
        if (quantity > MAX_QUANTITY)
            throw new RequestValidationException("A quantidade máxima permitida é " + MAX_QUANTITY + ".");
        validateLabelType(labelType);
        validateStyle(style);
    }

    private static void requirePresent(Object request, String message) {
        if (request == null) throw new RequestValidationException(message);
    }

    private static String requireText(String value, String fieldName, int maximum) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isEmpty()) throw new RequestValidationException(fieldName + " é obrigatório.");
        if (trimmed.codePointCount(0, trimmed.length()) > maximum)
            throw new RequestValidationException(fieldName + " deve ter no máximo " + maximum + " caracteres.");
        String normalized = ZplSanitizer.sanitize(trimmed);
        if (normalized.isBlank()) throw new RequestValidationException(fieldName + " deve conter texto válido.");
        return normalized;
    }

    private static String trimNullable(String value) { return value == null ? null : value.trim(); }

    private static void validateLabelType(PrintRequest.LabelType labelType) {
        requirePresent(labelType, "Tipo de etiqueta é obrigatório ou inválido.");
    }

    // ---------- Datas e horários ----------

    private static LocalDate requireDate(String value, String fieldName) {
        if (value == null || value.isEmpty()) throw new RequestValidationException(fieldName + " é obrigatória.");
        try {
            if (value.matches("[0-9]{2}/[0-9]{2}/[0-9]{4}")) return LocalDate.parse(value, BRAZILIAN_DATE);
            if (value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw new RequestValidationException(fieldName + " não existe no calendário.");
        }
        throw new RequestValidationException(fieldName + " deve usar DD/MM/AAAA ou AAAA-MM-DD.");
    }

    private static void requireOrder(LocalDate first, LocalDate second, String message) {
        if (second.isBefore(first)) throw new RequestValidationException(message);
    }

    /** Vencer hoje é permitido; etiqueta que já nasce vencida, não. */
    private static void requireNotExpired(LocalDate validade) {
        if (validade.isBefore(LocalDate.now()))
            throw new RequestValidationException("A data de validade já passou. Confira as datas antes de imprimir.");
    }

    private static void requireTime(String value, String fieldName) {
        if (value == null || value.isEmpty()) throw new RequestValidationException(fieldName + " é obrigatório.");
        if (!value.matches("[0-9]{2}:[0-9]{2}(:[0-9]{2})?"))
            throw new RequestValidationException(fieldName + " deve usar HH:mm ou HH:mm:ss.");
        try {
            LocalTime.parse(value);
        } catch (DateTimeParseException e) {
            throw new RequestValidationException(fieldName + " possui formato inválido. Use HH:mm.");
        }
    }

    // ---------- Estilo ----------

    private static void validateStyle(LabelStyle style) {
        if (style == null) return; // Compatível com clientes antigos sem opções de estilo.
        if (style.getFontScale() < 80 || style.getFontScale() > 125)
            throw new RequestValidationException("O tamanho do texto deve ficar entre 80% e 125%.");
        requireOneOf(style.getAlignment(), ALIGNMENTS, "Alinhamento de etiqueta inválido.");
        requireRange(style.getOffsetXmm(), 10, "O ajuste de posição deve ficar entre -10 mm e 10 mm.");
        requireRange(style.getOffsetYmm(), 10, "O ajuste de posição deve ficar entre -10 mm e 10 mm.");
        validateIndividual(style.getFirstLabelOffsetXmm(), style.getFirstLabelOffsetYmm(), style.getFirstLabelAlignment());
        validateIndividual(style.getSecondLabelOffsetXmm(), style.getSecondLabelOffsetYmm(), style.getSecondLabelAlignment());
        requireOneOf(style.getSpacing(), Set.of("compact", "normal", "relaxed"), "Espaçamento de etiqueta inválido.");
        requireOneOf(style.getFontFamily(), Set.of("0", "A", "D"), "Fonte de etiqueta inválida.");
        requireOneOf(style.getBorder(), Set.of("none", "solid"), "Borda de etiqueta inválida.");
    }

    /** Ajustes próprios de cada posição da etiqueta dupla; nulo usa o ajuste geral. */
    private static void validateIndividual(Double offsetX, Double offsetY, String alignment) {
        String message = "O ajuste individual da etiqueta dupla está fora do limite permitido.";
        if (offsetX != null) requireRange(offsetX, 6, message);
        if (offsetY != null) requireRange(offsetY, 3, message);
        if (alignment != null) requireOneOf(alignment, ALIGNMENTS, "Alinhamento individual da etiqueta dupla inválido.");
    }

    private static void requireRange(double value, double limit, String message) {
        if (!Double.isFinite(value) || Math.abs(value) > limit) throw new RequestValidationException(message);
    }

    private static void requireOneOf(String value, Set<String> allowed, String message) {
        if (value == null || !allowed.contains(value)) throw new RequestValidationException(message);
    }
}
