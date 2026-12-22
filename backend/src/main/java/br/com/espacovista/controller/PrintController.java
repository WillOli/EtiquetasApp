package br.com.espacovista.controller;

import com.google.gson.*;
import io.javalin.http.Context;
import br.com.espacovista.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import br.com.espacovista.service.LabelPreviewService;
import br.com.espacovista.service.LabelPrintingException;
import br.com.espacovista.service.LabelPrintingUseCase;
import br.com.espacovista.service.SequenceException;
import br.com.espacovista.validation.PrintRequestValidator;
import br.com.espacovista.validation.RequestValidationException;
import java.util.function.Consumer;
import java.util.function.Function;

public class PrintController {
    private static final Logger logger = LoggerFactory.getLogger(PrintController.class);
    private final LabelPrintingUseCase printerService;
    private final Gson gson = new GsonBuilder().setStrictness(Strictness.STRICT).create();

    public PrintController(LabelPrintingUseCase printerService) { this.printerService = printerService; }

    public void handlePrintRequest(Context ctx) {
        handle(ctx, PrintRequest.class, PrintRequestValidator::validate, printerService::printLabels);
    }
    public void handleValidadePrintRequest(Context ctx) {
        handle(ctx, ValidadePrintRequest.class, PrintRequestValidator::validate, printerService::printValidadeLabel);
    }
    public void handleImmediateConsumptionRequest(Context ctx) {
        handle(ctx, ImmediateConsumptionRequest.class, PrintRequestValidator::validate, printerService::printImmediateConsumptionLabel);
    }
    public void handleProductionRequest(Context ctx) {
        handle(ctx, ProductionRequest.class, PrintRequestValidator::validate, printerService::printProductionLabel);
    }

    public void handleFreeLabelRequest(Context ctx) {
        handle(ctx, FreeLabelRequest.class, PrintRequestValidator::validate, printerService::printFreeLabel);
    }

    /** POST /preview/{mode}: posições calculadas pelo mesmo renderizador da impressão. */
    public void handlePreview(Context ctx) {
        switch (ctx.pathParam("mode")) {
            case "simples" -> preview(ctx, PrintRequest.class, LabelPreviewService::preview);
            case "validade" -> preview(ctx, ValidadePrintRequest.class, LabelPreviewService::preview);
            case "consumo-imediato" -> preview(ctx, ImmediateConsumptionRequest.class, LabelPreviewService::preview);
            case "producao" -> preview(ctx, ProductionRequest.class, LabelPreviewService::preview);
            case "livre" -> preview(ctx, FreeLabelRequest.class, LabelPreviewService::preview);
            default -> throw new io.javalin.http.NotFoundResponse("Prévia desconhecida.");
        }
    }

    private <T> void preview(Context ctx, Class<T> type, Function<T, ?> render) {
        try {
            T request = gson.fromJson(ctx.body(), type);
            if (request == null) throw new RequestValidationException("Requisição de prévia não pode ser vazia.");
            String json = gson.toJson(render.apply(request));
            ctx.status(200).contentType("application/json; charset=utf-8").result(json);
        } catch (JsonParseException e) {
            ctx.contentType("text/plain; charset=utf-8").status(400).result("Formato do JSON inválido.");
        } catch (RequestValidationException e) {
            ctx.contentType("text/plain; charset=utf-8").status(400).result(e.getMessage());
        } catch (Exception e) {
            logger.error("Erro interno em {}.", ctx.path(), e);
            ctx.contentType("text/plain; charset=utf-8").status(500).result("Não foi possível montar a prévia.");
        }
    }

    private <T> void handle(Context ctx, Class<T> type, Consumer<T> validate, Consumer<T> print) {
        ctx.contentType("text/plain; charset=utf-8");
        try {
            T request = gson.fromJson(ctx.body(), type);
            validate.accept(request);
            print.accept(request);
            ctx.status(200).result("Pedido enviado à fila da impressora. Confira a saída das etiquetas.");
        } catch (io.javalin.http.HttpResponseException e) {
            throw e;
        } catch (JsonParseException e) {
            logger.warn("JSON inválido em {}.", ctx.path());
            ctx.status(400).result("Formato do JSON inválido.");
        } catch (RequestValidationException e) {
            logger.warn("Pedido inválido em {}: {}", ctx.path(), e.getMessage());
            ctx.status(400).result(e.getMessage());
        } catch (LabelPrintingException e) {
            logger.error("Impressora indisponível em {}.", ctx.path(), e);
            ctx.status(503).result(e.getMessage());
        } catch (SequenceException e) {
            logger.error("Falha na sequência em {}.", ctx.path(), e);
            ctx.status(503).result("Impressão bloqueada: não foi possível garantir o registro. Consulte o responsável pela sequência.");
        } catch (Exception e) {
            logger.error("Erro interno em {}.", ctx.path(), e);
            ctx.status(500).result("Ocorreu um erro inesperado no servidor.");
        }
    }
}
