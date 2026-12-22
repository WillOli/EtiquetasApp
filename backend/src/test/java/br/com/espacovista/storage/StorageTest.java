package br.com.espacovista.storage;

import br.com.espacovista.model.*;
import br.com.espacovista.validation.RequestValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class StorageTest {
    @TempDir Path folder;

    private static PrintRecord record(String product, Long first, Long last) {
        return new PrintRecord(LabelModule.SIMPLE, product, PrintRequest.LabelType.DOUBLE_25X25, 2, first, last, true, "{}");
    }

    @Test void menuIsSeededOnceAndDeletedProductsDoNotComeBack() {
        Path file = folder.resolve("sub/etiquetas.db");
        try (Database db = Database.open(file)) {
            ProductRepository products = new ProductRepository(db);
            assertEquals(40, products.list().size());
            assertTrue(products.list().stream().anyMatch(p -> p.name().equals("Cheesecake")));
            assertTrue(products.list().stream().allMatch(p -> p.shelfLifeDays() == null), "Sem prazo não pode virar prazo zero");
            Product today = products.create(LabelModule.SIMPLE, "Vence hoje", 0);
            assertTrue(products.list().contains(today));
            products.delete(today.id());
            products.list().forEach(p -> assertTrue(products.delete(p.id())));
            new HistoryRepository(db).add(record("Brownie", 1L, 4L));
        }
        try (Database db = Database.open(file)) {
            assertTrue(new ProductRepository(db).list().isEmpty());
            assertEquals(1, new HistoryRepository(db).search("").size());
        }
    }

    @Test void createsUpdatesAndRejectsDuplicatesIgnoringAccentsAndCase() {
        try (Database db = Database.inMemory()) {
            ProductRepository products = new ProductRepository(db);
            Product created = products.create(LabelModule.PRODUCTION, "Frango Picado", 3);
            assertThrows(RequestValidationException.class, () -> products.create(LabelModule.SIMPLE, "PAO DE MEL", null));
            assertDoesNotThrow(() -> products.create(LabelModule.PRODUCTION, "Pão de mel", null));
            assertEquals(5, products.update(created.id(), LabelModule.PRODUCTION, "frango picado", 5).orElseThrow().shelfLifeDays());
            assertTrue(products.list().contains(new Product(created.id(), LabelModule.PRODUCTION, "frango picado", 5)));
            assertTrue(products.update(9999, LabelModule.PRODUCTION, "Outro", null).isEmpty());
            assertFalse(products.delete(9999));
        }
    }

    @Test void historyIsFoundByProductOrByRegistrationInsideTheRange() {
        try (Database db = Database.inMemory()) {
            HistoryRepository history = new HistoryRepository(db);
            history.add(record("Pão de mel", 120L, 123L));
            history.add(record("Brownie 100%", 124L, 127L));
            history.add(record("Sem registro", null, null));
            assertEquals("Sem registro", history.search(null).get(0).print().product());
            assertEquals("Pão de mel", history.search("PAO").get(0).print().product());
            assertEquals(1, history.search("00122").size());
            assertEquals("Pão de mel", history.search("00122").get(0).print().product());
            assertEquals(1, history.search("%").size());
            assertNull(history.search("sem").get(0).print().firstRegistration());
            assertTrue(history.search("999").isEmpty());
        }
    }

    @Test void corruptedFileIsReportedAndPreserved() throws Exception {
        Path file = folder.resolve("etiquetas.db");
        Files.writeString(file, "isto não é um banco de dados sqlite ".repeat(50));
        assertThrows(StorageException.class, () -> Database.open(file));
        assertTrue(Files.readString(file).startsWith("isto não é"));
    }
}
