package br.com.espacovista.service.strategies;

import br.com.espacovista.model.PrintRequest;
import br.com.espacovista.service.PrinterStrategyFactory;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.*;

/** A reserva dos registros é responsabilidade do PrinterService (ver PrinterServiceTest). */
class PrinterStrategyFactoryTest {
    @ParameterizedTest
    @EnumSource(PrintRequest.LabelType.class)
    void simpleLabelsUseTheGivenRegistrations(PrintRequest.LabelType type) {
        PrintRequest request = new PrintRequest();
        request.setText("PRODUTO TESTE"); request.setSetor("CONFEITARIA");
        request.setDataFabricacao("12/09/2026"); request.setDataValidade("13/09/2026");
        request.setQuantity(3); request.setLabelType(type);

        ILabelStrategy strategy = PrinterStrategyFactory.getStrategy(request, 100L);

        assertEquals(type.isDoubleLabel() ? SimpleStandardStrategy.class : SimpleLayoutStrategy.class, strategy.getClass());
        String zpl = strategy.generateZpl();
        int physical = type.physicalCount(3);
        for (int i = 0; i < physical; i++) assertTrue(zpl.contains(String.format("%05d", 100 + i)));
        assertFalse(zpl.contains(String.format("%05d", 100 + physical)));
    }
}
