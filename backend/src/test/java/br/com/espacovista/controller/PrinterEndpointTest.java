package br.com.espacovista.controller;

import br.com.espacovista.application.Main;
import br.com.espacovista.service.LabelPrintingUseCase;
import br.com.espacovista.service.PrinterChoice;
import br.com.espacovista.storage.Database;
import com.google.gson.JsonParser;
import io.javalin.Javalin;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.net.URI;
import java.net.http.*;
import java.nio.file.Path;
import javax.print.PrintService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PrinterEndpointTest {
    @TempDir Path dir;
    private Database database;
    private Javalin app;
    private final HttpClient client = HttpClient.newHttpClient();

    @BeforeEach void start() {
        PrintService zebra = mock(PrintService.class), cupom = mock(PrintService.class);
        when(zebra.getName()).thenReturn("ZDesigner ZD230");
        when(cupom.getName()).thenReturn("Cupom iFood");
        PrinterChoice choice = new PrinterChoice(dir.resolve("impressora.txt"), () -> "",
                () -> new PrintService[]{cupom, zebra}, () -> cupom);
        database = Database.inMemory();
        app = Main.createApp(mock(LabelPrintingUseCase.class), database, choice).start("127.0.0.1", 0);
    }
    @AfterEach void stop() { app.stop(); database.close(); }

    private HttpResponse<String> send(String method, String path, String body, String... headers) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + app.port() + path))
                .header("Content-Type", "application/json").method(method, HttpRequest.BodyPublishers.ofString(body));
        if (headers.length > 0) request.headers(headers);
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test void listsAndChoosesThePrinter() throws Exception {
        var listed = JsonParser.parseString(send("GET", "/printers", "").body()).getAsJsonObject();
        assertEquals("ZDesigner ZD230", listed.get("current").getAsString());
        assertTrue(listed.get("automatic").getAsBoolean());
        var first = listed.getAsJsonArray("printers").get(0).getAsJsonObject();
        assertEquals("Cupom iFood", first.get("name").getAsString());
        assertTrue(first.get("systemDefault").getAsBoolean());

        var chosen = send("PUT", "/printer", "{\"name\":\"ZDesigner ZD230\"}");
        assertEquals(200, chosen.statusCode(), chosen.body());
        listed = JsonParser.parseString(send("GET", "/printers", "").body()).getAsJsonObject();
        assertEquals("ZDesigner ZD230", listed.get("current").getAsString());
        assertFalse(listed.get("automatic").getAsBoolean());
        assertTrue(listed.getAsJsonArray("printers").get(1).getAsJsonObject().get("selected").getAsBoolean());
    }

    @Test void rejectsInvalidChoicesAndOtherSites() throws Exception {
        for (String body : new String[]{"", "null", "{}", "{\"name\":\"Inexistente\"}", "{\"name\":1}x"})
            assertEquals(400, send("PUT", "/printer", body).statusCode(), body);
        assertEquals(403, send("PUT", "/printer", "{\"name\":\"ZDesigner ZD230\"}", "Origin", "https://untrusted.example").statusCode());
    }
}
