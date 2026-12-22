package br.com.espacovista.controller;

import br.com.espacovista.application.Main;
import br.com.espacovista.model.*;
import br.com.espacovista.service.LabelPrintingUseCase;
import br.com.espacovista.storage.Database;
import br.com.espacovista.storage.HistoryRepository;
import com.google.gson.JsonParser;
import io.javalin.Javalin;
import org.junit.jupiter.api.*;

import java.io.OutputStream;
import java.net.Socket;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class CatalogEndpointTest {
    private Database database;
    private Javalin app;
    private final HttpClient client = HttpClient.newHttpClient();

    @BeforeEach void start() {
        database = Database.inMemory();
        app = Main.createApp(mock(LabelPrintingUseCase.class), database).start("127.0.0.1", 0);
    }
    @AfterEach void stop() { app.stop(); database.close(); }

    private HttpResponse<String> send(String method, String path, String body, String... headers) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + app.port() + path))
                .header("Content-Type", "application/json").method(method, HttpRequest.BodyPublishers.ofString(body));
        if (headers.length > 0) request.headers(headers);
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test void productLifecycle() throws Exception {
        var created = send("POST", "/products", "{\"module\":\"PRODUCTION\",\"name\":\" Frango ^XA picado \",\"shelfLifeDays\":3}");
        assertEquals(201, created.statusCode(), created.body());
        var json = JsonParser.parseString(created.body()).getAsJsonObject();
        assertEquals("Frango XA picado", json.get("name").getAsString());
        String path = "/products/" + json.get("id").getAsLong();
        assertEquals(200, send("PUT", path, "{\"module\":\"PRODUCTION\",\"name\":\"Frango\",\"shelfLifeDays\":null}").statusCode());
        assertTrue(send("GET", "/products", "").body().contains("\"Frango\""));
        assertEquals(200, send("DELETE", path, "").statusCode());
        assertEquals(404, send("DELETE", path, "").statusCode());
        assertEquals(404, send("DELETE", "/products/abc", "").statusCode());
    }

    @Test void invalidProductsAreRejected() throws Exception {
        for (String body : new String[]{"", "null", "{}", "{\"module\":\"X\",\"name\":\"A\"}", "{\"module\":\"SIMPLE\",\"name\":\" \"}",
                "{\"module\":\"SIMPLE\",\"name\":\"A\",\"shelfLifeDays\":-1}", "{\"module\":\"SIMPLE\",\"name\":\"A\",\"shelfLifeDays\":1.5}",
                "{\"module\":\"SIMPLE\",\"name\":\"brownie\"}", "{\"module\":\"SIMPLE\",\"name\":\"" + "a".repeat(81) + "\"}"})
            assertEquals(400, send("POST", "/products", body).statusCode(), body);
    }

    @Test void historyReturnsTheOriginalRequest() throws Exception {
        new HistoryRepository(database).add(new PrintRecord(LabelModule.SIMPLE, "Brownie",
                PrintRequest.LabelType.SINGLE_25X50, 2, 10L, 11L, true, "{\"text\":\"Brownie\",\"setor\":\"Confeitaria\"}"));
        var found = JsonParser.parseString(send("GET", "/history?q=11", "").body()).getAsJsonArray();
        assertEquals(1, found.size());
        assertEquals("Confeitaria", found.get(0).getAsJsonObject().getAsJsonObject("request").get("setor").getAsString());
        assertEquals("[]", send("GET", "/history?q=inexistente", "").body());
    }

    @Test void otherSitesCannotChangeOrReadTheData() throws Exception {
        for (String method : new String[]{"PUT", "DELETE"})
            assertEquals(403, send(method, "/products/1", "{}", "Origin", "https://untrusted.example").statusCode());
        for (String path : new String[]{"/history", "/products"}) try (Socket socket = new Socket("127.0.0.1", app.port())) {
            OutputStream out = socket.getOutputStream();
            out.write(("GET " + path + " HTTP/1.1\r\nHost: untrusted.example\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
            assertTrue(new String(socket.getInputStream().readAllBytes(), StandardCharsets.UTF_8).startsWith("HTTP/1.1 403"));
        }
    }
}
