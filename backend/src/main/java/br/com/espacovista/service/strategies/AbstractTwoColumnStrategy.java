package br.com.espacovista.service.strategies;

import br.com.espacovista.service.layout.LabelDocument;
import br.com.espacovista.service.layout.LabelPage;

import java.util.ArrayList;
import java.util.List;

/**
 * Base das etiquetas duplas: duas posições por página, a quantidade pedida representa pares.
 */
public abstract class AbstractTwoColumnStrategy implements ILabelStrategy {
    private final int pairs;
    private final int labelWidthMm;
    private final int labelHeightMm;

    protected AbstractTwoColumnStrategy(int pairs, int labelWidthMm, int labelHeightMm) {
        this.pairs = pairs;
        this.labelWidthMm = labelWidthMm;
        this.labelHeightMm = labelHeightMm;
    }

    @Override
    public final LabelDocument document() {
        beforeGeneration();
        List<LabelPage> pages = new ArrayList<>();
        for (int i = 0; i < pairs; i++) {
            String[] left = labelLines(0);
            String[] right = labelLines(1);
            pages.add(LabelPage.pair(labelWidthMm, labelHeightMm, productLine(), left, right, independentAlignment()));
        }
        return new LabelDocument(pages);
    }

    /** Chamado antes de montar o documento; permite reiniciar contadores e renderizar de novo. */
    protected void beforeGeneration() {}

    /** Linha com o nome do produto, destacada na dupla de 40 mm. */
    protected int productLine() { return 0; }

    /** As duas posições podem receber alinhamentos diferentes do laboratório. */
    protected boolean independentAlignment() {
        return false;
    }

    /** Linhas já sanitizadas de uma etiqueta física (coluna 0 = esquerda, 1 = direita). */
    protected abstract String[] labelLines(int column);
}
