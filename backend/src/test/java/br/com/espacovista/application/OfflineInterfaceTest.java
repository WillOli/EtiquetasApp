package br.com.espacovista.application;

import br.com.espacovista.application.Main;
import io.javalin.Javalin;
import org.junit.jupiter.api.Test;
import br.com.espacovista.service.LabelPrintingUseCase;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/** A interface precisa abrir no computador da cozinha mesmo sem internet. */
class OfflineInterfaceTest {
    private static final Pattern EXTERNAL = Pattern.compile("(?:src|href)\\s*=\\s*\"(?:https?:)?//", Pattern.CASE_INSENSITIVE);

    @Test
    void indexLoadsNothingFromTheInternet() throws Exception {
        String html;
        try (InputStream in = getClass().getResourceAsStream("/web/index.html")) {
            assertNotNull(in);
            html = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        assertFalse(EXTERNAL.matcher(html).find(), "index.html não pode carregar scripts ou estilos externos");
        assertTrue(html.contains("/web/css/tailwind.css"));
    }

    @Test
    void localTailwindStylesheetIsServed() throws Exception {
        Javalin app = Main.createApp(mock(LabelPrintingUseCase.class), br.com.espacovista.storage.Database.inMemory()).start("127.0.0.1", 0);
        try {
            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + app.port() + "/web/css/tailwind.css")).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, response.statusCode());
            assertTrue(response.body().contains(".hidden{display:none}"), "utilitários do Tailwind ausentes");
        } finally {
            app.stop();
        }
    }
}
