package br.com.espacovista.service.strategies;

import br.com.espacovista.service.layout.LabelDocument;
import br.com.espacovista.service.layout.LabelPage;
import br.com.espacovista.service.layout.Sticker;

import java.util.ArrayList;
import java.util.List;

import static br.com.espacovista.service.ZplConstants.*;

/**
 * Base das etiquetas duplas: duas posições por página, a quantidade pedida representa pares.
 */
public abstract class AbstractTwoColumnStrategy implements ILabelStrategy {
    private final int quantity;
    private final int labelWidthMm;
    private final int labelHeightMm;

    public AbstractTwoColumnStrategy(int quantity) {
        this(quantity, LABEL_WIDTH_MM_STANDARD, LABEL_HEIGHT_MM_STANDARD);
    }

    protected AbstractTwoColumnStrategy(int quantity, int labelWidthMm, int labelHeightMm) {
        // Cada unidade pedida é um par de etiquetas físicas.
        this.quantity = quantity * 2;
        this.labelWidthMm = labelWidthMm;
        this.labelHeightMm = labelHeightMm;
    }

    @Override
    public final LabelDocument document() {
        beforeGeneration();
        int labelWidthDots = labelWidthMm * DOTS_PER_MM;
        int labelHeightDots = labelHeightMm * DOTS_PER_MM;
        int pageWidthDots = labelWidthDots * 2 + GAP_HORIZONTAL_DOTS * 2;
        List<LabelPage> pages = new ArrayList<>();
        List<Sticker> current = new ArrayList<>(2);
        for (int i = 0; i < quantity; i++) {
            int column = i % 2;
            int x = column * (labelWidthDots + GAP_HORIZONTAL_DOTS);
            current.add(new Sticker(x, labelWidthDots, labelHeightDots, List.of(labelLines(column))));
            if (column == 1 || i == quantity - 1) {
                pages.add(new LabelPage(pageWidthDots, labelHeightDots, 2, current, independentAlignment()));
                current = new ArrayList<>(2);
            }
        }
        return new LabelDocument(pages);
    }

    /** Chamado antes de montar o documento; permite reiniciar contadores e renderizar de novo. */
    protected void beforeGeneration() {}

    /** As duas posições podem receber alinhamentos diferentes do laboratório. */
    protected boolean independentAlignment() {
        return false;
    }

    /** Linhas já sanitizadas de uma etiqueta física (coluna 0 = esquerda, 1 = direita). */
    protected abstract String[] labelLines(int column);
}
