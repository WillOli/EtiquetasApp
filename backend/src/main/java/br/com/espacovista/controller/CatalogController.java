package br.com.espacovista.controller;

import br.com.espacovista.model.LabelModule;
import br.com.espacovista.storage.HistoryRepository;
import br.com.espacovista.storage.ProductRepository;
import br.com.espacovista.storage.StorageException;
import br.com.espacovista.validation.PrintRequestValidator;
import br.com.espacovista.validation.RequestValidationException;
import com.google.gson.*;
import io.javalin.http.Context;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Supplier;

/** Cadastro de produtos e consulta do histórico. */
public final class CatalogController {
    private static final Logger logger = LoggerFactory.getLogger(CatalogController.class);
    private static final int MAX_SHELF_LIFE_DAYS = 3650;
    private final ProductRepository products;
    private final HistoryRepository history;
    private final Gson gson = new GsonBuilder().setStrictness(Strictness.STRICT).create();

    public CatalogController(ProductRepository products, HistoryRepository history) {
        this.products = products;
        this.history = history;
    }

    private record ProductInput(LabelModule module, String name, Integer shelfLifeDays) { }

    public void listProducts(Context ctx) { respond(ctx, 200, products::list); }

    public void createProduct(Context ctx) {
        respond(ctx, 201, () -> {
            ProductInput input = readProduct(ctx);
            return products.create(input.module(), input.name(), input.shelfLifeDays());
        });
    }

    public void updateProduct(Context ctx) {
        respond(ctx, 200, () -> {
            ProductInput input = readProduct(ctx);
            return products.update(id(ctx), input.module(), input.name(), input.shelfLifeDays())
                    .orElseThrow(CatalogController::missing);
        });
    }

    public void deleteProduct(Context ctx) {
        respond(ctx, 200, () -> {
            if (!products.delete(id(ctx))) throw missing();
            return new JsonObject();
        });
    }

    public void searchHistory(Context ctx) {
        respond(ctx, 200, () -> {
            JsonArray result = new JsonArray();
            for (var entry : history.search(ctx.queryParam("q"))) {
                JsonObject json = gson.toJsonTree(entry.print()).getAsJsonObject();
                json.remove("requestJson");
                json.add("request", JsonParser.parseString(entry.print().requestJson()));
                json.addProperty("id", entry.id());
                json.addProperty("printedAt", entry.printedAt());
                result.add(json);
            }
            return result;
        });
    }

    private ProductInput readProduct(Context ctx) {
        ProductInput input = gson.fromJson(ctx.body(), ProductInput.class);
        if (input == null) throw new RequestValidationException("Dados do produto não informados.");
        if (input.module() == null) throw new RequestValidationException("Tipo de etiqueta é obrigatório ou inválido.");
        if (input.module() == LabelModule.FREE) throw new RequestValidationException("A etiqueta livre não usa o cadastro de produtos.");
        Integer days = input.shelfLifeDays();
        if (days != null && (days < 0 || days > MAX_SHELF_LIFE_DAYS))
            throw new RequestValidationException("O prazo deve ficar entre 0 e " + MAX_SHELF_LIFE_DAYS + " dias.");
        return new ProductInput(input.module(), PrintRequestValidator.requireProductName(input.name()), days);
    }

    private static long id(Context ctx) {
        try { return Long.parseLong(ctx.pathParam("id")); }
        catch (NumberFormatException e) { throw missing(); }
    }

    private static io.javalin.http.NotFoundResponse missing() {
        return new io.javalin.http.NotFoundResponse("Produto não encontrado.");
    }

    private void respond(Context ctx, int status, Supplier<Object> action) {
        try {
            String json = gson.toJson(action.get());
            ctx.status(status).contentType("application/json; charset=utf-8").result(json);
        } catch (JsonParseException e) {
            error(ctx, 400, "Formato do JSON inválido.");
        } catch (RequestValidationException e) {
            error(ctx, 400, e.getMessage());
        } catch (StorageException e) {
            logger.error("Falha no banco em {}.", ctx.path(), e);
            error(ctx, 503, "Não foi possível acessar o cadastro e o histórico. A impressão continua disponível.");
        }
    }

    private static void error(Context ctx, int status, String message) {
        ctx.status(status).contentType("text/plain; charset=utf-8").result(message);
    }
}
