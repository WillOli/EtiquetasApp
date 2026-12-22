package br.com.espacovista.service.layout;

import br.com.espacovista.model.FreeLabelRequest;
import br.com.espacovista.model.PrintRequest;
import br.com.espacovista.service.ZplSanitizer;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static br.com.espacovista.service.ZplConstants.DOTS_PER_MM;

/** Posiciona a etiqueta livre exatamente onde o usuário colocou cada elemento e gera o ZPL. */
public final class FreeLabelRenderer {
    private static final Pattern TODAY = Pattern.compile("\\{hoje(?:\\s*\\+\\s*([0-9]{1,4}))?\\}", Pattern.CASE_INSENSITIVE);
    private static final Pattern TIME = Pattern.compile("\\{hora\\}", Pattern.CASE_INSENSITIVE);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/uuuu");
    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("HH:mm");

    private FreeLabelRenderer() { }

    /** ZPL de todas as etiquetas pedidas. O mesmo instante vale para o lote inteiro. */
    public static String render(FreeLabelRequest request, LocalDateTime now) {
        return toZpl(place(request, now)).repeat(request.getQuantity());
    }

    public static FreePage place(FreeLabelRequest request, LocalDateTime now) {
        PrintRequest.LabelType type = request.getLabelType();
        String[] none = {""};
        LabelPage page = type.isDoubleLabel()
                ? LabelPage.pair(type.getWidthMm(), type.getHeightMm(), 0, none, none, false)
                : LabelPage.single(type.getWidthMm() * DOTS_PER_MM, type.getHeightMm() * DOTS_PER_MM, "");
        List<FreePage.Item> items = new ArrayList<>();
        for (int sticker = 0; sticker < page.stickers().size(); sticker++) {
            for (int index = 0; index < request.getElements().size(); index++) {
                items.add(item(request.getElements().get(index), index, sticker, page.stickers().get(sticker), now));
            }
        }
        return new FreePage(page.width(), page.height(), LabelRenderer.topCorrection(page), page.stickers(), items);
    }

    private static FreePage.Item item(FreeLabelRequest.Element e, int index, int sticker, Sticker area, LocalDateTime now) {
        int x = dots(e.xMm());
        int y = dots(e.yMm());
        int width = dots(e.widthMm());
        int height = dots(e.heightMm());
        int font = 0;
        int lines = 0;
        String text = "";
        switch (e.type()) {
            case "hline" -> height = e.thickness();
            case "vline" -> width = e.thickness();
            case "text" -> {
                char family = e.fontFamily().charAt(0);
                int step = LabelFont.step(family);
                font = Math.max(1, Math.round(dots(e.sizeMm()) / (float) step)) * step;
                text = ZplSanitizer.sanitize(resolve(e.text(), now));
                lines = FittedRows.lineCount(text, font, width, family);
                height = font * lines;
            }
            default -> { }
        }
        boolean overflow = x < 0 || y < 0 || x + width > area.width() || y + height > area.height();
        return new FreePage.Item(index, sticker, e.type(), area.x() + x, y, width, height, font, lines,
                e.fontFamily(), e.alignment(), e.bold(), e.thickness(), text, overflow);
    }

    /** Troca {hoje}, {hoje+N dias} e {hora} pelo momento da impressão. */
    static String resolve(String text, LocalDateTime now) {
        if (text == null) return "";
        String dated = TODAY.matcher(text).replaceAll(match ->
                Matcher.quoteReplacement(now.plusDays(match.group(1) == null ? 0 : Long.parseLong(match.group(1))).format(DATE)));
        return TIME.matcher(dated).replaceAll(Matcher.quoteReplacement(now.format(HOUR)));
    }

    static String toZpl(FreePage page) {
        StringBuilder zpl = new StringBuilder("^XA\n^CI28\n^PW").append(page.width()).append("\n^LL").append(page.height())
                .append("\n^LH0,0^LS0^LT").append(page.topDots()).append('\n');
        for (FreePage.Item item : page.items()) {
            if (item.type().equals("text")) {
                if (item.text().isEmpty()) continue;
                text(zpl, item, 0);
                // Negrito: a mesma linha de novo, um pouco ao lado.
                if (item.bold()) text(zpl, item, Math.max(1, item.font() / 24));
            } else {
                zpl.append("^FO").append(item.x()).append(',').append(item.y()).append("^GB").append(item.width())
                        .append(',').append(item.height()).append(',').append(item.thickness()).append("^FS\n");
            }
        }
        return zpl.append("^XZ\n").toString();
    }

    private static void text(StringBuilder zpl, FreePage.Item item, int shift) {
        zpl.append("^FO").append(item.x() + shift).append(',').append(item.y())
                .append("^A").append(item.fontFamily()).append("N,").append(item.font()).append(',')
                .append(LabelFont.width(item.fontFamily().charAt(0), item.font()))
                .append("^FB").append(item.width()).append(',').append(item.lines()).append(",0,")
                .append(LabelRenderer.alignmentCode(item.alignment())).append(",0^FD").append(item.text()).append("^FS\n");
    }

    private static int dots(double millimeters) { return (int) Math.round(millimeters * DOTS_PER_MM); }
}
