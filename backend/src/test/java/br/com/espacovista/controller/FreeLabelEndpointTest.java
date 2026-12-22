package br.com.espacovista.controller;

import br.com.espacovista.application.Main;
import br.com.espacovista.model.*;
import br.com.espacovista.service.LabelPrintingUseCase;
import br.com.espacovista.storage.Database;
import br.com.espacovista.storage.HistoryRepository;
import com.google.gson.*;
import io.javalin.Javalin;
import org.junit.jupiter.api.*;

import java.net.URI;
import java.net.http.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

class FreeLabelEndpointTest {
    private static final String TEXT = "{\"type\":\"text\",\"text\":\"%s\",\"xMm\":2,\"yMm\":2,\"widthMm\":30,\"heightMm\":0,"
            + "\"sizeMm\":3,\"fontFamily\":\"0\",\"alignment\":\"left\",\"bold\":false,\"thickness\":2}";
    private final LabelPrintingUseCase printer = mock(LabelPrintingUseCase.class);
    private final Database database = Database.inMemory();
    private Javalin app;

    @BeforeEach void start() { app = Main.createApp(printer, database).start("127.0.0.1", 0); }
    @AfterEach void stop() { app.stop(); database.close(); }

    @Test void printsAValidDesignAndRefusesAnEmptyOne() throws Exception {
        assertEquals(200, post("/print-livre", body("Oi")).statusCode());
        verify(printer).printFreeLabel(argThat(request -> request.getElements().size() == 1 && request.getTitle().equals("Oi")));
        reset(printer);
        assertEquals(400, post("/print-livre", body("")).statusCode());
        assertEquals(400, post("/print-livre", "null").statusCode());
        assertEquals(400, post("/print-livre", "{}").statusCode());
        verifyNoInteractions(printer);
    }

    @Test void previewAcceptsUnfinishedDesignsWithoutPrinting() throws Exception {
        var response = post("/preview/livre", body(""));
        assertEquals(200, response.statusCode(), response.body());
        JsonObject page = JsonParser.parseString(response.body()).getAsJsonObject();
        assertEquals(664, page.get("width").getAsInt());
        assertEquals(2, page.getAsJsonArray("items").size(), "Um elemento em cada etiqueta da dupla");
        verify(printer, never()).printFreeLabel(any());
    }

    @Test void historyKeepsTheDesignToUseAgain() throws Exception {
        new HistoryRepository(database).add(new PrintRecord(LabelModule.FREE, "Festa", PrintRequest.LabelType.STANDARD, 1,
                null, null, true, body("Oi {hoje}")));
        String history = HttpClient.newHttpClient().send(HttpRequest.newBuilder(uri("/history")).build(),
                HttpResponse.BodyHandlers.ofString()).body();
        JsonObject entry = JsonParser.parseString(history).getAsJsonArray().get(0).getAsJsonObject();
        assertEquals("FREE", entry.get("module").getAsString());
        assertEquals("Oi {hoje}", entry.getAsJsonObject("request").getAsJsonArray("elements").get(0)
                .getAsJsonObject().get("text").getAsString());
        assertEquals(400, post("/products", "{\"module\":\"FREE\",\"name\":\"X\"}").statusCode());
    }

    @Test void databaseFailureDoesNotStopPrinting() throws Exception {
        database.close();
        assertEquals(503, post("/products", "{\"module\":\"SIMPLE\",\"name\":\"X\"}").statusCode());
        assertEquals(200, post("/print-livre", body("Oi")).statusCode());
    }

    private static String body(String text) {
        return "{\"labelType\":\"STANDARD\",\"quantity\":1,\"elements\":[" + TEXT.formatted(text) + "]}";
    }

    private URI uri(String path) { return URI.create("http://127.0.0.1:" + app.port() + path); }

    private HttpResponse<String> post(String path, String body) throws Exception {
        return HttpClient.newHttpClient().send(HttpRequest.newBuilder(uri(path)).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
    }
}
