package br.com.espacovista.service.strategies;

import br.com.espacovista.model.ImmediateConsumptionRequest;
import org.junit.jupiter.api.Test;
import br.com.espacovista.service.strategies.ImmediateConsumptionStandardStrategy;

import static org.junit.jupiter.api.Assertions.*;

public class ImmediateConsumptionStandardStrategyTest {

    @Test
    public void testGenerateZplForStandardColumns() {
        ImmediateConsumptionRequest request = new ImmediateConsumptionRequest();
        request.setProductName("Coxinha");
        request.setDataFabricacao("28/08/2026");
        request.setValidade("29/08/2026");
        request.setQuantity(2);

        ImmediateConsumptionStandardStrategy strategy = new ImmediateConsumptionStandardStrategy(request);

        // Conteúdo da coluna 0 (esquerda) e da coluna 1 (direita)
        String contentCol0 = String.join("\n", strategy.document().pages().get(0).stickers().get(0).lines());
        String contentCol1 = String.join("\n", strategy.document().pages().get(0).stickers().get(1).lines());

        assertNotNull(contentCol0);
        assertNotNull(contentCol1);

        assertTrue(contentCol0.contains("CONSUMO IMEDIATO"));
        assertTrue(contentCol0.contains("Produto: Coxinha"));

        assertTrue(contentCol1.contains("CONSUMO IMEDIATO"));
        assertTrue(contentCol1.contains("Produto: Coxinha"));
    }
}
