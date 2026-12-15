package service.strategies;

import service.layout.LabelDocument;
import service.layout.LabelRenderer;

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
