package br.com.espacovista.application;

import br.com.espacovista.config.AppConfig;
import br.com.espacovista.controller.CatalogController;
import br.com.espacovista.controller.PrintController;
import br.com.espacovista.controller.PrinterController;
import br.com.espacovista.storage.Database;
import br.com.espacovista.storage.HistoryRepository;
import br.com.espacovista.storage.ProductRepository;
import io.javalin.Javalin;
import io.javalin.http.staticfiles.Location;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import br.com.espacovista.service.LabelPrintingUseCase;
import br.com.espacovista.service.PrinterChoice;
import br.com.espacovista.service.PrinterService;
import br.com.espacovista.service.SequenceManager;
import javax.print.PrintServiceLookup;
import javax.print.attribute.standard.PrinterName;
import java.net.URI;
import java.nio.file.Path;
import java.util.Locale;

public final class Main {
    private static final Logger logger = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        if (args.length > 0) {
            switch (args[0]) {
                case "--list-printers":
                    var systemDefault = PrintServiceLookup.lookupDefaultPrintService();
                    for (var printer : PrintServiceLookup.lookupPrintServices(null, null)) {
                        PrinterName internal = printer.getAttribute(PrinterName.class);
                        System.out.println(printer.getName() + (internal == null ? "" : " | " + internal.getValue())
                                + (systemDefault != null && systemDefault.getName().equals(printer.getName()) ? "   (padrão do sistema)" : ""));
                    }
                    return;
                case "--initialize-sequence":
                    if (args.length != 2) throw new IllegalArgumentException("Informe o próximo registro conferido.");
                    SequenceManager.initialize(AppConfig.getSequenceFilePath(), Long.parseLong(args[1]));
                    logger.info("Sequência inicializada em {}.", AppConfig.getSequenceFilePath());
                    return;
                case "--backup-sequence":
                    if (args.length != 2) throw new IllegalArgumentException("Informe o caminho do backup novo.");
                    SequenceManager.backup(AppConfig.getSequenceFilePath(), Path.of(args[1]));
                    logger.info("Backup da sequência concluído.");
                    return;
                default: throw new IllegalArgumentException("Opção desconhecida.");
            }
        }
        Database database = Database.open(AppConfig.getDatabaseFilePath());
        PrinterChoice choice = new PrinterChoice(AppConfig.getPrinterFilePath(), AppConfig::getPrinterName);
        Javalin app = createApp(new PrinterService(choice::current, new HistoryRepository(database)), database, choice)
                .start("127.0.0.1", AppConfig.getServerPort());
        Runtime.getRuntime().addShutdownHook(new Thread(() -> { app.stop(); database.close(); }));
        String current = choice.current();
        logger.info("Impressora das etiquetas: {}", current.isBlank() ? "nenhuma Zebra encontrada (escolha no botão Impressora)"
                : current + (choice.automatic() ? " (encontrada pelo driver)" : ""));
        logger.info("Abra http://localhost:{}/web/index.html", app.port());
    }

    public static Javalin createApp(LabelPrintingUseCase printer, Database database) {
        return createApp(printer, database, new PrinterChoice(AppConfig.getPrinterFilePath(), AppConfig::getPrinterName));
    }

    public static Javalin createApp(LabelPrintingUseCase printer, Database database, PrinterChoice choice) {
        PrinterController printers = new PrinterController(choice);
        PrintController controller = new PrintController(printer);
        CatalogController catalog = new CatalogController(new ProductRepository(database), new HistoryRepository(database));
        return Javalin.create(config -> {
            config.http.maxRequestSize = 16_384L;
            config.staticFiles.add(files -> {
                files.hostedPath = "/web";
                files.directory = AppConfig.isDevelopment() ? AppConfig.getWebDirectory() : "/web";
                files.location = AppConfig.isDevelopment() ? Location.EXTERNAL : Location.CLASSPATH;
            });
        }).before(ctx -> {
            String method = ctx.method().name();
            // Dados do cadastro e do histórico só para quem abriu o endereço local, nunca por outro nome de domínio.
            if ((ctx.path().startsWith("/products") || ctx.path().startsWith("/history") || ctx.path().startsWith("/printer")) && !localHost(ctx.header("Host")))
                throw new io.javalin.http.ForbiddenResponse("Origem não permitida.");
            if (method.equals("GET") || method.equals("HEAD")) return;
            String origin = ctx.header("Origin");
            if (origin != null && !sameOrigin(origin, ctx.header("Host")))
                throw new io.javalin.http.ForbiddenResponse("Origem não permitida.");
            if (method.equals("DELETE")) return;
            String contentType = ctx.contentType();
            if (contentType == null || !contentType.split(";", 2)[0].trim().toLowerCase(Locale.ROOT).equals("application/json"))
                throw new io.javalin.http.UnsupportedMediaTypeResponse("Use application/json.");
        }).post("/print", controller::handlePrintRequest)
          .post("/print-validade", controller::handleValidadePrintRequest)
          .post("/print-consumo-imediato", controller::handleImmediateConsumptionRequest)
          .post("/print-producao", controller::handleProductionRequest)
          .post("/print-livre", controller::handleFreeLabelRequest)
          .post("/preview/{mode}", controller::handlePreview)
          .get("/products", catalog::listProducts)
          .post("/products", catalog::createProduct)
          .put("/products/{id}", catalog::updateProduct)
          .delete("/products/{id}", catalog::deleteProduct)
          .get("/history", catalog::searchHistory)
          .get("/printers", printers::list)
          .put("/printer", printers::choose)
          .get("/", ctx -> ctx.redirect("/web/index.html"));
    }

    private static boolean localHost(String host) {
        return host != null && host.matches("(localhost|127\\.0\\.0\\.1)(:[0-9]+)?");
    }

    private static boolean sameOrigin(String origin, String host) {
        try {
            URI uri = URI.create(origin);
            return "http".equals(uri.getScheme()) && uri.getRawUserInfo() == null
                    && ("localhost".equals(uri.getHost()) || "127.0.0.1".equals(uri.getHost()))
                    && uri.getRawAuthority().equals(host);
        } catch (IllegalArgumentException e) { return false; }
    }
}
