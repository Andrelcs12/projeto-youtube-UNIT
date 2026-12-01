package com.media.transcoder.shared;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Serves the local browser UI bundled with the application. */
public final class WebUiHandler implements HttpHandler {
    private static final Map<String, String> TYPES = Map.ofEntries(
            Map.entry("/", "text/html; charset=utf-8"),
            Map.entry("/index.html", "text/html; charset=utf-8"),
            Map.entry("/styles.css", "text/css; charset=utf-8"),
            Map.entry("/identity.css", "text/css; charset=utf-8"),
            Map.entry("/ui-fixes.css", "text/css; charset=utf-8"),
            Map.entry("/profile-states.css", "text/css; charset=utf-8"),
            Map.entry("/size-ui.css", "text/css; charset=utf-8"),
            Map.entry("/cover-ui.css", "text/css; charset=utf-8"),
            Map.entry("/history-ui.css", "text/css; charset=utf-8"),
            Map.entry("/display-name.css", "text/css; charset=utf-8"),
            Map.entry("/empty-state.css", "text/css; charset=utf-8"),
            Map.entry("/upload-icon.css", "text/css; charset=utf-8"),
            Map.entry("/history-scroll.css", "text/css; charset=utf-8"),
            Map.entry("/responsive.css", "text/css; charset=utf-8"),
            Map.entry("/layout-fix.css", "text/css; charset=utf-8"),
            Map.entry("/app.js", "text/javascript; charset=utf-8"),
            Map.entry("/size-ui.js", "text/javascript; charset=utf-8"),
            Map.entry("/cover-ui.js", "text/javascript; charset=utf-8"),
            Map.entry("/history-ui.js", "text/javascript; charset=utf-8"),
            Map.entry("/display-name.js", "text/javascript; charset=utf-8"),
            Map.entry("/logo.png", "image/png"),
            Map.entry("/favicon.ico", "image/x-icon")
    );

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestMethod().equals("GET")) {
            exchange.getResponseHeaders().set("Allow", "GET");
            HttpSupport.error(exchange, 405, "Método não permitido.");
            return;
        }
        String path = exchange.getRequestURI().getPath();
        if (path.equals("/")) path = "/index.html";
        String resource = "/web" + path;
        String type = TYPES.get(path);
        if (type == null) {
            HttpSupport.error(exchange, 404, "Página não encontrada.");
            return;
        }
        try (InputStream input = WebUiHandler.class.getResourceAsStream(resource)) {
            if (input == null) {
                HttpSupport.error(exchange, 404, "Interface não encontrada no build.");
                return;
            }
            byte[] body = input.readAllBytes();
            exchange.getResponseHeaders().set("Content-Type", type);
            exchange.getResponseHeaders().set("Cache-Control", "no-cache");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
        } finally {
            exchange.close();
        }
    }
}
