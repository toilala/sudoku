import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.Executors;

public final class ApiServer {

    private final HttpServer server;
    private final Path webRoot;
    private final Random random = new Random();

    public ApiServer(int port, Path webRoot) throws IOException {
        this.webRoot = webRoot;
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        this.server.createContext("/", this::handle);
        this.server.setExecutor(Executors.newFixedThreadPool(4));
    }

    public void start() {
        server.start();
    }

    public void stop() {
        server.stop(0);
    }

    private static final class BadRequest extends Exception {
        BadRequest(String message) {
            super(message);
        }
    }

    private void handle(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        try {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();
            if ("OPTIONS".equals(method)) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            if ("/puzzle".equals(path)) {
                if (!"GET".equals(method)) {
                    methodNotAllowed(exchange, "GET");
                    return;
                }
                puzzle(exchange);
                return;
            }
            if ("/solve".equals(path)) {
                if (!"POST".equals(method)) {
                    methodNotAllowed(exchange, "POST");
                    return;
                }
                solve(exchange);
                return;
            }
            if ("/hint".equals(path)) {
                if (!"POST".equals(method)) {
                    methodNotAllowed(exchange, "POST");
                    return;
                }
                hint(exchange);
                return;
            }
            staticFile(exchange, path);
        } catch (BadRequest e) {
            sendJson(exchange, 400, "{\"error\":" + Json.quote(e.getMessage()) + "}");
        } catch (RuntimeException e) {
            sendJson(exchange, 500, "{\"error\":" + Json.quote(String.valueOf(e.getMessage())) + "}");
        } finally {
            exchange.close();
        }
    }

    private void puzzle(HttpExchange exchange) throws IOException, BadRequest {
        String difficulty = query(exchange, "difficulty");
        if (difficulty == null || difficulty.isEmpty()) {
            difficulty = "medium";
        }
        int holes;
        try {
            holes = Generator.holes(difficulty);
        } catch (IllegalArgumentException e) {
            throw new BadRequest(e.getMessage());
        }
        int[] grid;
        synchronized (random) {
            grid = Generator.puzzle(difficulty, random);
        }
        int givens = 0;
        for (int value : grid) {
            if (value != 0) {
                givens++;
            }
        }
        sendJson(exchange, 200, "{\"difficulty\":" + Json.quote(difficulty)
                + ",\"givens\":" + givens
                + ",\"holes\":" + holes
                + ",\"puzzle\":" + Json.grid(grid) + "}");
    }

    private void solve(HttpExchange exchange) throws IOException, BadRequest {
        int[] grid = gridFrom(readBody(exchange));
        int[] work = Board.copy(grid);
        if (!Solver.solve(work)) {
            sendJson(exchange, 422, "{\"error\":\"this grid has no solution\"}");
            return;
        }
        sendJson(exchange, 200, "{\"solved\":" + Json.grid(work) + "}");
    }

    private void hint(HttpExchange exchange) throws IOException, BadRequest {
        int[] grid = gridFrom(readBody(exchange));
        if (Board.complete(grid)) {
            sendJson(exchange, 200, "{\"found\":false,\"explanation\":\"the grid is already full\"}");
            return;
        }
        Hints.Hint hint = Hints.find(grid);
        if (hint == null) {
            sendJson(exchange, 200, "{\"found\":false,\"explanation\":\"no single, hidden single or naked pair in this position. it needs a technique this hint engine does not have.\"}");
            return;
        }
        StringBuilder cells = new StringBuilder("[");
        for (int i = 0; i < hint.cells.size(); i++) {
            if (i > 0) {
                cells.append(',');
            }
            cells.append('[').append(hint.cells.get(i)[0]).append(',').append(hint.cells.get(i)[1]).append(']');
        }
        cells.append(']');
        sendJson(exchange, 200, "{\"found\":true"
                + ",\"technique\":" + Json.quote(hint.technique)
                + ",\"row\":" + (hint.row < 0 ? "null" : String.valueOf(hint.row))
                + ",\"col\":" + (hint.col < 0 ? "null" : String.valueOf(hint.col))
                + ",\"digit\":" + (hint.digit == 0 ? "null" : String.valueOf(hint.digit))
                + ",\"cells\":" + cells
                + ",\"explanation\":" + Json.quote(hint.explanation) + "}");
    }

    private static int[] gridFrom(String body) throws BadRequest {
        if (body == null || body.trim().isEmpty()) {
            throw new BadRequest("send a json body like {\"grid\":[[...]]}");
        }
        Object parsed;
        try {
            parsed = Json.parse(body);
        } catch (RuntimeException e) {
            throw new BadRequest("body is not valid json: " + e.getMessage());
        }
        if (!(parsed instanceof Map)) {
            throw new BadRequest("body must be a json object with a grid field");
        }
        Object grid = ((Map<?, ?>) parsed).get("grid");
        if (grid == null) {
            throw new BadRequest("body has no grid field");
        }
        if (!(grid instanceof List)) {
            throw new BadRequest("grid must be an array of 81 numbers or 9 rows of 9");
        }
        int[] cells;
        try {
            cells = Board.parse((List<?>) grid);
        } catch (IllegalArgumentException e) {
            throw new BadRequest(e.getMessage());
        }
        String problem = Board.problem(cells);
        if (problem != null) {
            throw new BadRequest(problem);
        }
        return cells;
    }

    private void staticFile(HttpExchange exchange, String path) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())) {
            methodNotAllowed(exchange, "GET");
            return;
        }
        Path base = webRoot.toAbsolutePath().normalize();
        String name = "/".equals(path) ? "index.html" : path.substring(1);
        Path file = base.resolve(name).normalize();
        if (!file.startsWith(base)) {
            sendText(exchange, 404, "not found");
            return;
        }
        if (!Files.isRegularFile(file)) {
            file = base.resolve("index.html");
        }
        if (!Files.isRegularFile(file)) {
            sendText(exchange, 404, "no page here. build the web app first: cd web && npm install && npm run build");
            return;
        }
        byte[] body = Files.readAllBytes(file);
        exchange.getResponseHeaders().set("Content-Type", contentType(file.toString()));
        exchange.sendResponseHeaders(200, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }

    private static String contentType(String name) {
        if (name.endsWith(".html")) {
            return "text/html; charset=utf-8";
        }
        if (name.endsWith(".js") || name.endsWith(".mjs")) {
            return "text/javascript; charset=utf-8";
        }
        if (name.endsWith(".css")) {
            return "text/css; charset=utf-8";
        }
        if (name.endsWith(".json")) {
            return "application/json; charset=utf-8";
        }
        if (name.endsWith(".svg")) {
            return "image/svg+xml";
        }
        if (name.endsWith(".png")) {
            return "image/png";
        }
        if (name.endsWith(".ico")) {
            return "image/x-icon";
        }
        return "application/octet-stream";
    }

    private static String query(HttpExchange exchange, String key) {
        String raw = exchange.getRequestURI().getRawQuery();
        if (raw == null) {
            return null;
        }
        for (String part : raw.split("&")) {
            int eq = part.indexOf('=');
            String name = eq < 0 ? part : part.substring(0, eq);
            if (!name.equals(key)) {
                continue;
            }
            String value = eq < 0 ? "" : part.substring(eq + 1);
            return URLDecoder.decode(value, StandardCharsets.UTF_8);
        }
        return null;
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        try (InputStream in = exchange.getRequestBody()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int n;
            while ((n = in.read(buffer)) > 0) {
                out.write(buffer, 0, n);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private static void methodNotAllowed(HttpExchange exchange, String allowed) throws IOException {
        exchange.getResponseHeaders().set("Allow", allowed);
        sendJson(exchange, 405, "{\"error\":\"use " + allowed + " here\"}");
    }

    private static void sendJson(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static void sendText(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}
