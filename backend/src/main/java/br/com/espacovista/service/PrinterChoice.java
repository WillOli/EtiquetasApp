package br.com.espacovista.service;

import javax.print.PrintService;
import javax.print.PrintServiceLookup;
import javax.print.attribute.standard.PrinterName;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * Impressora das etiquetas escolhida na tela e guardada em arquivo. Sem escolha salva, vale printer.name da
 * configuração. Nunca altera a impressora padrão do sistema: ela só é apontada para o operador não escolhê-la por engano.
 */
public final class PrinterChoice {
    public record Printer(String name, boolean systemDefault, boolean selected) { }

    private final Path file;
    private final Supplier<String> configured;
    private final Supplier<PrintService[]> printers;
    private final Supplier<PrintService> systemDefault;

    public PrinterChoice(Path file, Supplier<String> configured) {
        this(file, configured, () -> PrintServiceLookup.lookupPrintServices(null, null),
                PrintServiceLookup::lookupDefaultPrintService);
    }

    public PrinterChoice(Path file, Supplier<String> configured, Supplier<PrintService[]> printers, Supplier<PrintService> systemDefault) {
        this.file = file;
        this.configured = configured;
        this.printers = printers;
        this.systemDefault = systemDefault;
    }

    /** Driver da Zebra no Windows (ZDesigner) ou fila ZPL: é o que a busca automática procura. */
    private static final Pattern ZEBRA = Pattern.compile("zdesigner|zebra|zpl", Pattern.CASE_INSENSITIVE);

    /**
     * Nome usado na impressão, nesta ordem: o escolhido na tela; o de printer.name, se existir no sistema;
     * a única impressora com driver da Zebra. A impressora padrão do sistema nunca entra na conta.
     */
    public synchronized String current() {
        String saved = saved();
        if (!saved.isEmpty()) return saved;
        String fallback = configured.get() == null ? "" : configured.get().trim();
        PrintService[] all = printers.get();
        for (PrintService printer : all) if (matches(printer, fallback)) return fallback;
        String found = autodetected(all);
        return found != null ? found : fallback;
    }

    /** Verdadeiro quando ninguém escolheu e a Zebra foi achada pelo nome do driver. */
    public synchronized boolean automatic() {
        if (!saved().isEmpty()) return false;
        String fallback = configured.get() == null ? "" : configured.get().trim();
        PrintService[] all = printers.get();
        for (PrintService printer : all) if (matches(printer, fallback)) return false;
        return autodetected(all) != null;
    }

    private String saved() {
        try {
            return Files.isRegularFile(file) ? Files.readString(file, StandardCharsets.UTF_8).trim() : "";
        } catch (IOException e) {
            throw new PrinterService.PrinterServiceException("Não foi possível ler a impressora escolhida em " + file + ".", e);
        }
    }

    /** Só decide sozinho se houver exatamente uma Zebra; com duas ou mais, o operador escolhe na tela. */
    private static String autodetected(PrintService[] all) {
        String found = null;
        for (PrintService printer : all) {
            PrinterName internal = printer.getAttribute(PrinterName.class);
            if (ZEBRA.matcher(printer.getName()).find() || (internal != null && ZEBRA.matcher(internal.getValue()).find())) {
                if (found != null) return null;
                found = printer.getName();
            }
        }
        return found;
    }

    public List<Printer> available() {
        String current = current();
        PrintService defaultPrinter = systemDefault.get();
        List<Printer> result = new ArrayList<>();
        for (PrintService printer : printers.get())
            result.add(new Printer(printer.getName(),
                    defaultPrinter != null && defaultPrinter.getName().equals(printer.getName()),
                    matches(printer, current)));
        return result;
    }

    /** Salva a escolha. Só aceita uma impressora que o sistema enxerga agora, pelo nome exato. */
    public synchronized void choose(String name) {
        String wanted = name == null ? "" : name.trim();
        if (wanted.isEmpty() || wanted.contains("\n") || wanted.contains("\r"))
            throw new IllegalArgumentException("Escolha uma impressora da lista.");
        PrintService found = null;
        for (PrintService printer : printers.get())
            if (printer.getName().equals(wanted)) found = printer;
        if (found == null) throw new IllegalArgumentException("Impressora não encontrada. Atualize a lista e tente de novo.");
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Path temporary = Files.createTempFile(file.toAbsolutePath().getParent(), "impressora-", ".tmp");
            try {
                Files.writeString(temporary, wanted + System.lineSeparator(), StandardCharsets.UTF_8);
                try {
                    Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                Files.deleteIfExists(temporary);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível salvar a impressora escolhida em " + file + ".", e);
        }
    }

    /** Mesmo critério da impressão: nome de exibição ou nome interno da fila. */
    static boolean matches(PrintService printer, String name) {
        if (name == null || name.isBlank()) return false;
        PrinterName internal = printer.getAttribute(PrinterName.class);
        return name.equals(printer.getName()) || (internal != null && name.equals(internal.getValue()));
    }
}
