package br.com.espacovista.service.strategies;

import br.com.espacovista.service.layout.LabelDocument;
import br.com.espacovista.service.layout.LabelRenderer;

/**
 * Contrato das estratégias de etiqueta: dizem o que imprimir (páginas, posições e linhas).
 * Posição, fonte e estilo ficam com o {@link LabelRenderer}.
 */
public interface ILabelStrategy {
    LabelDocument document();

    /** ZPL com o estilo padrão do laboratório. */
    default String generateZpl() {
        return LabelRenderer.render(document(), null);
    }
}
