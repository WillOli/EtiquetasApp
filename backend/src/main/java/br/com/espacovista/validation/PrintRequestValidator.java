package br.com.espacovista.validation;

import br.com.espacovista.model.*;
import br.com.espacovista.service.ZplSanitizer;
import br.com.espacovista.service.layout.FreeLabelRenderer;
import br.com.espacovista.service.layout.FreePage;

import java.time.LocalDate;
import java.time.LocalDateTime;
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
    public static final int MAX_FREE_ELEMENTS = 20;
    public static final int MAX_FREE_TEXT = 120;

    private static final DateTimeFormatter BRAZILIAN_DATE =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final Set<String> ALIGNMENTS = Set.of("left", "center", "right");

    private static final Set<String> FONTS = Set.of("0", "A", "D");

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

    /** Etiqueta livre: além das regras da prévia, exige conteúdo e recusa o que sairia cortado. */
    public static void validate(FreeLabelRequest request) {
        validatePreview(request);
        validateQuantity(request.getQuantity());
        if (request.getElements().isEmpty())
            throw new RequestValidationException("A etiqueta está vazia. Adicione um texto antes de imprimir.");
        FreePage page = FreeLabelRenderer.place(request, LocalDateTime.now());
        String firstText = "";
        for (FreePage.Item item : page.items()) {
            boolean text = item.type().equals("text");
            if (text && item.text().isEmpty())
                throw new RequestValidationException("Há um texto vazio na etiqueta. Preencha ou exclua antes de imprimir.");
            if (item.overflow())
                throw new RequestValidationException((text ? "O texto \"" + item.text() + "\"" : "Uma linha ou moldura")
                        + " não cabe na etiqueta. Diminua ou mude de lugar.");
            if (text && firstText.isEmpty()) firstText = item.text();
        }
        String title = request.getTitle() == null || request.getTitle().isBlank() ? firstText : request.getTitle();
        if (title.isBlank()) title = "Etiqueta livre";
        if (title.codePointCount(0, title.length()) > MAX_PRODUCT_LENGTH)
            title = title.substring(0, title.offsetByCodePoints(0, MAX_PRODUCT_LENGTH));
        request.setTitle(requireText(title, "Nome da etiqueta", MAX_PRODUCT_LENGTH));
    }

    /** Editor da etiqueta livre: aceita texto vazio ou fora do limite, para o usuário ver e corrigir. */
    public static void validatePreview(FreeLabelRequest request) {
        requirePresent(request, "Requisição da etiqueta livre não pode ser vazia.");
        validateLabelType(request.getLabelType());
        requirePresent(request.getElements(), "Elementos da etiqueta não informados.");
        if (request.getElements().size() > MAX_FREE_ELEMENTS)
            throw new RequestValidationException("A etiqueta livre aceita no máximo " + MAX_FREE_ELEMENTS + " elementos.");
        for (FreeLabelRequest.Element element : request.getElements()) {
            requirePresent(element, "Elemento da etiqueta inválido.");
            requireOneOf(element.type(), Set.of("text", "hline", "vline", "box"), "Tipo de elemento inválido.");
            for (double value : new double[]{element.xMm(), element.yMm(), element.widthMm(), element.heightMm()})
                requireRange(value, 100, "Posição ou tamanho fora do limite da etiqueta.");
            if (element.type().equals("text")) {
                if (element.widthMm() < 1) throw new RequestValidationException("A largura do texto deve ser de pelo menos 1 mm.");
                if (element.text() != null && element.text().codePointCount(0, element.text().length()) > MAX_FREE_TEXT)
                    throw new RequestValidationException("Cada texto deve ter no máximo " + MAX_FREE_TEXT + " caracteres.");
                if (!(element.sizeMm() >= 1.25 && element.sizeMm() <= 20))
                    throw new RequestValidationException("A letra deve ter entre 1,25 mm e 20 mm.");
                requireOneOf(element.fontFamily(), FONTS, "Fonte de etiqueta inválida.");
                requireOneOf(element.alignment(), ALIGNMENTS, "Alinhamento de etiqueta inválido.");
            } else {
                if (element.thickness() < 1 || element.thickness() > 16)
                    throw new RequestValidationException("A espessura deve ficar entre 1 e 16 pontos.");
                boolean needsWidth = !element.type().equals("vline");
                boolean needsHeight = !element.type().equals("hline");
                if (needsWidth && element.widthMm() < 0.5 || needsHeight && element.heightMm() < 0.5)
                    throw new RequestValidationException("Linhas e molduras devem ter pelo menos 0,5 mm.");
            }
        }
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
        validateQuantity(quantity);
        validateLabelType(labelType);
        validateStyle(style);
    }

    private static void validateQuantity(int quantity) {
        if (quantity < MIN_QUANTITY)
            throw new RequestValidationException("A quantidade deve ser maior ou igual a " + MIN_QUANTITY + ".");
        if (quantity > MAX_QUANTITY)
            throw new RequestValidationException("A quantidade máxima permitida é " + MAX_QUANTITY + ".");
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
        requireOneOf(style.getFontFamily(), FONTS, "Fonte de etiqueta inválida.");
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
