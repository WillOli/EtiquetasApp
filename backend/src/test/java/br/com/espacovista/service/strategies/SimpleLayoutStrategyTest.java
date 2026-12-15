package br.com.espacovista.service.strategies;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import br.com.espacovista.service.strategies.ILabelStrategy;
import br.com.espacovista.service.strategies.SimpleLayoutStrategy;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class SimpleLayoutStrategyTest {

    @Test
    @DisplayName("Deve gerar ZPL para Etiqueta Simples Padrão (80x25mm) com comandos essenciais")
    public void generateZpl_forSimpleLayout_shouldContainEssentialCommands() {
        // Arrange (Preparação)
        // Cria uma instância da estratégia específica que queremos testar.
        ILabelStrategy strategy = new SimpleLayoutStrategy("TESTE-ZPL", 1, "COZINHA", "02/10/2026", "03/10/2026", 1L);

        // Act (Ação)
        // Executa o método da estratégia.
        String zplResult = strategy.generateZpl();

        // Assert (Verificação)
        // Verifica se o ZPL gerado contém o que esperamos.
        assertNotNull(zplResult, "O resultado do ZPL não deve ser nulo.");
        assertTrue(zplResult.contains("^XA"), "Deve conter o comando de início ^XA.");
        assertTrue(zplResult.contains("^XZ"), "Deve conter o comando de fim ^XZ.");
        assertTrue(zplResult.contains("^FDTESTE-ZPL^FS"), "Deve conter o texto da etiqueta.");
        assertTrue(zplResult.contains("^FB"), "Deve usar o comando de bloco de texto ^FB para centralizar.");
    }
}