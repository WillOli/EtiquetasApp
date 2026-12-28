package br.com.espacovista.controller;

import br.com.espacovista.service.LabelPrintingException;
import br.com.espacovista.service.PrinterChoice;
import com.google.gson.*;
import io.javalin.http.Context;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.UncheckedIOException;

/** Lista as impressoras do sistema e troca a usada nas etiquetas, sem mexer na impressora padrão. */
public final class PrinterController {
    private static final Logger logger = LoggerFactory.getLogger(PrinterController.class);
    private final PrinterChoice choice;
    private final Gson gson = new GsonBuilder().setStrictness(Strictness.STRICT).create();

    public PrinterController(PrinterChoice choice) { this.choice = choice; }

    private record Selection(String name) { }

    public void list(Context ctx) {
        try {
            JsonObject result = new JsonObject();
            result.addProperty("current", choice.current());
            result.addProperty("automatic", choice.automatic());
            result.add("printers", gson.toJsonTree(choice.available()));
            ctx.contentType("application/json; charset=utf-8").result(gson.toJson(result));
        } catch (LabelPrintingException e) {
            logger.error("Falha ao listar impressoras.", e);
            error(ctx, 503, e.getMessage());
        }
    }

    public void choose(Context ctx) {
        try {
            Selection selection = gson.fromJson(ctx.body(), Selection.class);
            choice.choose(selection == null ? null : selection.name());
            logger.info("Impressora das etiquetas alterada para {}.", choice.current());
            ctx.contentType("text/plain; charset=utf-8").result("Impressora das etiquetas: " + choice.current());
        } catch (JsonParseException e) {
            error(ctx, 400, "Formato do JSON inválido.");
        } catch (IllegalArgumentException e) {
            error(ctx, 400, e.getMessage());
        } catch (UncheckedIOException | LabelPrintingException e) {
            logger.error("Falha ao salvar a impressora escolhida.", e);
            error(ctx, 503, "Não foi possível salvar a escolha. Confira se a pasta do sistema permite gravação.");
        }
    }

    private static void error(Context ctx, int status, String message) {
        ctx.status(status).contentType("text/plain; charset=utf-8").result(message);
    }
}
