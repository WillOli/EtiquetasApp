package br.com.espacovista.service;

import br.com.espacovista.config.AppConfig;
import br.com.espacovista.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import br.com.espacovista.service.layout.FreeLabelRenderer;
import br.com.espacovista.service.layout.LabelRenderer;
import br.com.espacovista.service.strategies.ILabelStrategy;
import br.com.espacovista.validation.PrintRequestValidator;

import javax.print.*;
import javax.print.attribute.standard.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import com.google.gson.Gson;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Supplier;

public class PrinterService implements LabelPrintingUseCase {
    private static final Logger logger = LoggerFactory.getLogger(PrinterService.class);
    private final Supplier<String> printerName;
    private final Supplier<PrintService[]> printers;
    private final Sender sender;
    private final PrintHistory history;
    private final Gson gson = new Gson();

    @FunctionalInterface interface Sender { void send(PrintService printer, String zpl) throws Exception; }

    public PrinterService() { this(PrintHistory.NONE); }

    public PrinterService(PrintHistory history) { this(AppConfig::getPrinterName, history); }

    /** printerName é lido a cada pedido: a troca de impressora na tela vale já na próxima etiqueta. */
    public PrinterService(Supplier<String> printerName, PrintHistory history) {
        this(printerName, () -> PrintServiceLookup.lookupPrintServices(null, null), PrinterService::send, history);
    }

    PrinterService(Supplier<String> printerName, Supplier<PrintService[]> printers, Sender sender) {
        this(printerName, printers, sender, PrintHistory.NONE);
    }

    PrinterService(Supplier<String> printerName, Supplier<PrintService[]> printers, Sender sender, PrintHistory history) {
        this.history = history;
        this.printerName = printerName;
        this.printers = printers;
        this.sender = sender;
    }

    public static class PrinterServiceException extends LabelPrintingException {
        public PrinterServiceException(String message, Throwable cause) { super(message, cause); }
    }

    @Override
    public void printLabels(PrintRequest request) {
        PrintRequestValidator.validate(request);
        // Confirma a impressora antes de consumir registros. Falha posterior pode deixar lacunas, nunca reutilizar registros.
        PrintService printer = selectPrinter();
        int physicalLabels = request.getLabelType().physicalCount(request.getQuantity());
        long first = SequenceManager.getNextSequenceAndIncrement(physicalLabels);
        print(printer, PrinterStrategyFactory.getStrategy(request, first), request.getLabelType().name(), request.getStyle(),
                sent -> new PrintRecord(LabelModule.SIMPLE, request.getText(), request.getLabelType(), request.getQuantity(),
                        first, first + physicalLabels - 1, sent, gson.toJson(request)));
    }
    @Override
    public void printValidadeLabel(ValidadePrintRequest request) {
        PrintRequestValidator.validate(request);
        print(selectPrinter(), PrinterStrategyFactory.getStrategy(request), "VALIDADE", request.getStyle(),
                sent -> unnumbered(LabelModule.VALIDITY, request.getProductName(), request.getLabelType(), request.getQuantity(), sent, request));
    }
    @Override
    public void printImmediateConsumptionLabel(ImmediateConsumptionRequest request) {
        PrintRequestValidator.validate(request);
        print(selectPrinter(), PrinterStrategyFactory.getStrategy(request), "CONSUMO_IMEDIATO", request.getStyle(),
                sent -> unnumbered(LabelModule.IMMEDIATE_CONSUMPTION, request.getProductName(), request.getLabelType(), request.getQuantity(), sent, request));
    }
    @Override
    public void printProductionLabel(ProductionRequest request) {
        PrintRequestValidator.validate(request);
        print(selectPrinter(), PrinterStrategyFactory.getStrategy(request), "PRODUCAO", request.getStyle(),
                sent -> unnumbered(LabelModule.PRODUCTION, request.getProductName(), request.getLabelType(), request.getQuantity(), sent, request));
    }

    @Override
    public void printFreeLabel(FreeLabelRequest request) {
        PrintRequestValidator.validate(request);
        print(selectPrinter(), FreeLabelRenderer.render(request, LocalDateTime.now()), "LIVRE",
                sent -> unnumbered(LabelModule.FREE, request.getTitle(), request.getLabelType(), request.getQuantity(), sent, request));
    }

    private PrintRecord unnumbered(LabelModule module, String product, PrintRequest.LabelType type, int quantity,
                                   boolean sent, Object request) {
        return new PrintRecord(module, product, type, quantity, null, null, sent, gson.toJson(request));
    }

    private void print(PrintService printer, ILabelStrategy strategy, String type, LabelStyle style,
                       Function<Boolean, PrintRecord> outcome) {
        print(printer, LabelRenderer.render(strategy.document(), style), type, outcome);
    }

    private void print(PrintService printer, String zpl, String type, Function<Boolean, PrintRecord> outcome) {
        PrintRecord accepted = outcome.apply(true);
        logger.debug("ZPL gerado: {}", zpl);
        try {
            sender.send(printer, zpl);
            logger.info("Pedido enviado à fila. Tipo: {}, Impressora: {}, Quantidade solicitada: {}",
                    type, printer.getName(), accepted.quantity());
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            logger.error("Falha ao enviar ZPL à impressora {}.", printer.getName(), e);
            remember(outcome.apply(false));
            throw new PrinterServiceException("Não foi possível enviar o pedido à fila da impressora. Verifique a conexão e a fila.", e);
        }
        remember(accepted);
    }

    /** O pedido já foi para a fila: falha no histórico não pode parecer falha de impressão e causar reenvio. */
    private void remember(PrintRecord record) {
        try {
            history.add(record);
        } catch (RuntimeException e) {
            logger.error("Pedido processado, mas não foi gravado no histórico.", e);
        }
    }

    PrintService selectPrinter() {
        String configured = printerName.get();
        if (configured == null || configured.isBlank())
            throw new PrinterServiceException("Nenhuma impressora de etiquetas escolhida. Use o botão Impressora e escolha a Zebra.", null);
        PrintService selected = null;
        for (PrintService candidate : printers.get()) {
            if (PrinterChoice.matches(candidate, configured)) {
                if (selected != null) throw new PrinterServiceException("Mais de uma impressora corresponde ao nome configurado.", null);
                selected = candidate;
            }
        }
        if (selected == null) throw new PrinterServiceException("A impressora escolhida (" + configured + ") não foi encontrada. Confira se está ligada ou escolha outra no botão Impressora.", null);
        if (PrinterIsAcceptingJobs.NOT_ACCEPTING_JOBS.equals(selected.getAttribute(PrinterIsAcceptingJobs.class))
                || PrinterState.STOPPED.equals(selected.getAttribute(PrinterState.class)))
            throw new PrinterServiceException("A fila da impressora está pausada ou indisponível.", null);
        return selected;
    }

    private static void send(PrintService printer, String zpl) throws Exception {
        if (System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac")) {
            String receipt = new CupsZplPrinter().print(cupsQueueName(printer), zpl);
            logger.debug("Recibo CUPS: {}", receipt);
        } else {
            try (var data = new java.io.ByteArrayInputStream(zpl.getBytes(StandardCharsets.UTF_8))) {
                Doc doc = new SimpleDoc(data, DocFlavor.INPUT_STREAM.AUTOSENSE, null);
                printer.createPrintJob().print(doc, null);
            }
        }
    }

    static String cupsQueueName(PrintService printer) {
        PrinterName name = printer.getAttribute(PrinterName.class);
        if (name == null || name.getValue().isBlank())
            throw new PrinterServiceException("O nome interno da fila CUPS não está disponível.", null);
        return name.getValue();
    }
}
