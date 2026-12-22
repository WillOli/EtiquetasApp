package br.com.espacovista.controller;

import br.com.espacovista.application.Main;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.javalin.Javalin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import br.com.espacovista.service.LabelPrintingUseCase;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

/** A prévia usa o renderizador da impressão, sem imprimir e sem reservar registros. */
class PreviewEndpointTest {
    private Javalin app;
    private LabelPrintingUseCase printer;
    private final HttpClient client = HttpClient.newHttpClient();

    @BeforeEach
    void start() {
        printer = mock(LabelPrintingUseCase.class);
        app = Main.createApp(printer, br.com.espacovista.storage.Database.inMemory()).start("127.0.0.1", 0);
    }

    @AfterEach
    void stop() {
        app.stop();
    }

    @Test
    void simpleDoublePreviewReturnsBothPositionsWithoutPrinting() throws Exception {
        HttpResponse<String> response = post("simples",
                "{\"text\":\"Bolo\",\"setor\":\"Confeitaria\",\"dataFabricacao\":\"2026-08-01\","
                        + "\"dataValidade\":\"2026-08-02\",\"labelType\":\"DOUBLE_25X25\","
                        + "\"style\":{\"fontScale\":100,\"alignment\":\"right\",\"offsetXmm\":0,\"offsetYmm\":0,"
                        + "\"spacing\":\"normal\",\"fontFamily\":\"0\",\"border\":\"none\"}}");

        assertEquals(200, response.statusCode(), response.body());
        JsonObject page = JsonParser.parseString(response.body()).getAsJsonObject();
        assertEquals(420, page.get("width").getAsInt());
        assertEquals(200, page.get("height").getAsInt());
        assertEquals(2, page.getAsJsonArray("stickers").size());
        assertEquals(10, page.getAsJsonArray("fields").size());
        JsonObject first = page.getAsJsonArray("fields").get(0).getAsJsonObject();
        assertEquals("BOLO", first.get("text").getAsString());
        assertEquals("right", first.get("alignment").getAsString());
        assertTrue(response.body().contains("REG.: 00001"), response.body());
        verifyNoInteractions(printer);
    }

    @Test
    void emptyFieldsStillRenderWhileTheOperatorTypes() throws Exception {
        HttpResponse<String> response = post("producao", "{\"labelType\":\"SINGLE_30X50\"}");

        assertEquals(200, response.statusCode(), response.body());
        assertEquals(6, JsonParser.parseString(response.body()).getAsJsonObject().getAsJsonArray("fields").size());
    }

    @Test
    void everyModeHasAPreview() throws Exception {
        for (String mode : new String[] {"simples", "validade", "consumo-imediato", "producao"}) {
            HttpResponse<String> response = post(mode, "{\"labelType\":\"SIXTY_TWO_MM\"}");
            assertEquals(200, response.statusCode(), mode + " " + response.body());
        }
    }

    @Test
    void invalidStyleOrFormatIsRejected() throws Exception {
        assertEquals(400, post("validade", "{}").statusCode());
        assertEquals(400, post("validade", "{\"labelType\":\"SIXTY_TWO_MM\",\"style\":{\"fontScale\":300,"
                + "\"alignment\":\"center\",\"spacing\":\"normal\",\"fontFamily\":\"0\",\"border\":\"none\"}}").statusCode());
        assertEquals(400, post("simples", "null").statusCode());
        assertEquals(404, post("crachas", "{\"labelType\":\"SIXTY_TWO_MM\"}").statusCode());
    }

    private HttpResponse<String> post(String mode, String json) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + app.port() + "/preview/" + mode))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
