package com.smartcli;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

/**
 * WebServer — Embedded lightweight HTTP server that provides REST endpoints for AI code analysis
 * and serves the visual dashboard.
 */
public class WebServer {

    private final AIService aiService;
    private HttpServer server;
    private int port = 8080;
    private final Gson gson = new Gson();

    public WebServer(AIService aiService) {
        this.aiService = aiService;
    }

    /**
     * Starts the HTTP server. It will try port 8080, and fallback to subsequent ports if busy.
     */
    public void start() {
        while (port < 8100) {
            try {
                server = HttpServer.create(new InetSocketAddress(port), 0);
                break;
            } catch (IOException e) {
                port++;
            }
        }

        if (server == null) {
            System.err.println("[ERROR] Could not find an open port to start the web server.");
            return;
        }

        // Setup endpoints
        server.createContext("/", new StaticHandler());
        server.createContext("/api/files", new FilesHandler());
        server.createContext("/api/file/read", new FileReadHandler());
        server.createContext("/api/git/clone", new GitCloneHandler());
        server.createContext("/api/analyze", new AnalyzeHandler());
        server.createContext("/api/ask", new AskHandler());
        server.createContext("/api/history", new HistoryHandler());

        server.setExecutor(Executors.newFixedThreadPool(10));
        server.start();

        String url = "http://localhost:" + port;
        System.out.println("\n========================================================");
        System.out.println("✦ SmartCLI Web Server started successfully!");
        System.out.println("✦ Dashboard is available at: \u001B[36m" + url + "\u001B[0m");
        System.out.println("========================================================\n");

        openBrowser(url);
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    /**
     * Automatically launches the default web browser.
     */
    private void openBrowser(String url) {
        String os = System.getProperty("os.name").toLowerCase();
        Runtime rt = Runtime.getRuntime();
        try {
            if (os.contains("win")) {
                rt.exec(new String[]{"cmd", "/c", "start", url});
            } else if (os.contains("mac")) {
                rt.exec(new String[]{"open", url});
            } else {
                // Linux fallback
                if (rt.exec(new String[]{"which", "xdg-open"}).getInputStream().read() != -1) {
                    rt.exec(new String[]{"xdg-open", url});
                } else {
                    System.out.println("Please open your browser and go to: " + url);
                }
            }
        } catch (Exception e) {
            System.out.println("Could not launch browser automatically. Please visit: " + url);
        }
    }

    // ── HTTP Handlers ──────────────────────────────────────────────────

    /**
     * Serves the frontend single-page application (index.html).
     */
    private class StaticHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            
            // If path matches a workspace file, serve it directly
            if (path != null && path.length() > 1) {
                String relativePath = path.substring(1);
                Path root = Paths.get("").toAbsolutePath();
                Path filePath = root.resolve(relativePath).normalize();
                
                // Security check: ensure path is within the workspace root
                if (filePath.startsWith(root) && Files.exists(filePath) && Files.isRegularFile(filePath)) {
                    // Block access to dotfiles or sensitive folders
                    if (!relativePath.contains(".git/") && !relativePath.contains(".mvn/") && !relativePath.contains("target/")) {
                        byte[] fileBytes = Files.readAllBytes(filePath);
                        sendResponse(exchange, 200, "text/plain", fileBytes);
                        return;
                    }
                }
            }
            
            // Otherwise, serve index.html (the frontend single-page application)
            InputStream is = getClass().getResourceAsStream("/web/index.html");
            if (is == null) {
                // Local testing fallback if resources aren't packaged yet
                Path fallbackPath = Paths.get("src/main/resources/web/index.html");
                if (Files.exists(fallbackPath)) {
                    is = Files.newInputStream(fallbackPath);
                }
            }

            if (is == null) {
                String error = "<html><body><h1>404 Not Found</h1><p>Embedded web assets not found.</p></body></html>";
                sendResponse(exchange, 404, "text/html", error.getBytes(StandardCharsets.UTF_8));
                return;
            }

            byte[] content = is.readAllBytes();
            is.close();
            sendResponse(exchange, 200, "text/html", content);
        }
    }

    /**
     * Lists recursively all suitable text/code files in the current workspace.
     */
    private class FilesHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }

            Path root = Paths.get("").toAbsolutePath();
            List<String> relativePaths = new ArrayList<>();

            try (Stream<Path> walk = Files.walk(root)) {
                walk.filter(Files::isRegularFile)
                    .filter(path -> {
                        String name = path.getFileName().toString();
                        String rel = root.relativize(path).toString().replace("\\", "/");
                        
                        // Exclude directories
                        if (rel.contains(".git/") || rel.contains("target/") || rel.contains(".mvn/") || rel.contains(".idea/")) {
                            return false;
                        }
                        
                        // Check standard code file extensions
                        return isSupportedExtension(name);
                    })
                    .forEach(path -> relativePaths.add(root.relativize(path).toString().replace("\\", "/")));
            } catch (Exception e) {
                sendError(exchange, 500, "Failed to scan workspace files: " + e.getMessage());
                return;
            }

            JsonArray jsonArray = new JsonArray();
            for (String file : relativePaths) {
                jsonArray.add(file);
            }

            JsonObject response = new JsonObject();
            response.addProperty("status", "success");
            response.add("files", jsonArray);

            byte[] jsonBytes = gson.toJson(response).getBytes(StandardCharsets.UTF_8);
            sendResponse(exchange, 200, "application/json", jsonBytes);
        }

        private boolean isSupportedExtension(String name) {
            String lower = name.toLowerCase();
            return lower.endsWith(".java") || lower.endsWith(".py") || lower.endsWith(".js") ||
                   lower.endsWith(".ts") || lower.endsWith(".jsx") || lower.endsWith(".tsx") ||
                   lower.endsWith(".cpp") || lower.endsWith(".c") || lower.endsWith(".h") ||
                   lower.endsWith(".cs") || lower.endsWith(".go") || lower.endsWith(".rs") ||
                   lower.endsWith(".rb") || lower.endsWith(".php") || lower.endsWith(".html") ||
                   lower.endsWith(".css") || lower.endsWith(".xml") || lower.endsWith(".json") ||
                   lower.endsWith(".yaml") || lower.endsWith(".yml") || lower.endsWith(".md") ||
                   lower.endsWith(".txt") || lower.endsWith(".sh") || lower.endsWith(".bat");
        }
    }

    /**
     * Performs a code analysis request.
     */
    private class AnalyzeHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            // Handle CORS pre-flight
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendResponse(exchange, 204, "application/json", new byte[0]);
                return;
            }

            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }

            if (aiService == null) {
                sendError(exchange, 403, "AI Service is not active. Make sure your OPENAI_API_KEY is configured.");
                return;
            }

            try {
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                JsonObject req = JsonParser.parseString(body).getAsJsonObject();

                String code = "";
                String fileName = "";
                String mode = req.has("mode") ? req.get("mode").getAsString() : "analyze";

                if (req.has("filePath")) {
                    String filePath = req.get("filePath").getAsString();
                    try {
                        code = FileLoader.load(filePath);
                        fileName = Paths.get(filePath).getFileName().toString();
                    } catch (FileLoader.FileLoadException e) {
                        sendError(exchange, 400, "File Load Error: " + e.getMessage());
                        return;
                    }
                } else if (req.has("code") && req.has("fileName")) {
                    code = req.get("code").getAsString();
                    fileName = req.get("fileName").getAsString();
                } else {
                    sendError(exchange, 400, "Missing parameters. Provide either 'filePath' or both 'code' and 'fileName'.");
                    return;
                }

                // Build prompt based on mode
                String prompt = switch (mode.toLowerCase()) {
                    case "analyze" -> PromptBuilder.buildFullAnalysisPrompt(fileName, code);
                    case "complexity" -> PromptBuilder.buildComplexityPrompt(fileName, code);
                    case "bugs" -> PromptBuilder.buildBugPrompt(fileName, code);
                    case "optimize" -> PromptBuilder.buildOptimizationPrompt(fileName, code);
                    default -> PromptBuilder.buildFullAnalysisPrompt(fileName, code);
                };

                // Ask the AI
                String responseText = aiService.chat(prompt);

                // Persist analysis to database
                String resolvedPath = req.has("filePath") ? req.get("filePath").getAsString() : fileName;
                try {
                    DatabaseManager.getInstance().saveAnalysis(fileName, resolvedPath, mode, responseText);
                } catch (Exception dbEx) {
                    System.err.println("[WebServer] Could not save analysis to DB: " + dbEx.getMessage());
                }

                JsonObject response = new JsonObject();
                response.addProperty("status", "success");
                response.addProperty("mode", mode);
                response.addProperty("fileName", fileName);
                response.addProperty("analysis", responseText);

                byte[] responseBytes = gson.toJson(response).getBytes(StandardCharsets.UTF_8);
                sendResponse(exchange, 200, "application/json", responseBytes);

            } catch (Exception e) {
                sendError(exchange, 500, "Analysis failed: " + e.getMessage());
            }
        }
    }

    /**
     * Handles free-form Q&A with context.
     */
    private class AskHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            // Handle CORS pre-flight
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendResponse(exchange, 204, "application/json", new byte[0]);
                return;
            }

            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }

            if (aiService == null) {
                sendError(exchange, 403, "AI Service is not active. Make sure your OPENAI_API_KEY is configured.");
                return;
            }

            try {
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                JsonObject req = JsonParser.parseString(body).getAsJsonObject();

                if (!req.has("question")) {
                    sendError(exchange, 400, "Missing required parameter 'question'.");
                    return;
                }

                String question = req.get("question").getAsString();
                String contextCode = req.has("contextCode") ? req.get("contextCode").getAsString() : "";
                String contextFileName = req.has("contextFileName") ? req.get("contextFileName").getAsString() : "";

                String prompt;
                if (!contextCode.isEmpty()) {
                    prompt = "The user has provided code from file '" + contextFileName + "' as context:\n" +
                             "```\n" + contextCode + "\n```\n\n" +
                             "User Question:\n" + question + "\n\n" +
                             "Please answer the user's question precisely, leveraging the code context provided.";
                } else {
                    prompt = PromptBuilder.buildAskPrompt(question);
                }

                String responseText = aiService.chat(prompt);

                JsonObject response = new JsonObject();
                response.addProperty("status", "success");
                response.addProperty("response", responseText);

                byte[] responseBytes = gson.toJson(response).getBytes(StandardCharsets.UTF_8);
                sendResponse(exchange, 200, "application/json", responseBytes);

            } catch (Exception e) {
                sendError(exchange, 500, "AI response generation failed: " + e.getMessage());
            }
        }
    }

    // ── History Handler ───────────────────────────────────────────────

    /**
     * Returns all analysis history entries as a JSON array, newest first.
     * GET /api/history
     */
    private class HistoryHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            // Handle CORS pre-flight
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendResponse(exchange, 204, "application/json", new byte[0]);
                return;
            }

            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }

            try {
                java.util.List<DatabaseManager.HistoryEntry> entries =
                        DatabaseManager.getInstance().getHistory();

                JsonArray historyArray = new JsonArray();
                for (DatabaseManager.HistoryEntry entry : entries) {
                    JsonObject obj = new JsonObject();
                    obj.addProperty("id", entry.id());
                    obj.addProperty("fileName", entry.fileName());
                    obj.addProperty("filePath", entry.filePath());
                    obj.addProperty("complexityRating", entry.complexityRating());
                    obj.addProperty("aiAnalysis", entry.aiAnalysis());
                    obj.addProperty("timestamp", entry.timestamp().toString());
                    historyArray.add(obj);
                }

                JsonObject response = new JsonObject();
                response.addProperty("status", "success");
                response.addProperty("count", entries.size());
                response.add("history", historyArray);

                byte[] responseBytes = gson.toJson(response).getBytes(StandardCharsets.UTF_8);
                sendResponse(exchange, 200, "application/json", responseBytes);

            } catch (Exception e) {
                sendError(exchange, 500, "Failed to retrieve history: " + e.getMessage());
            }
        }
    }

    // ── Helper Response Utilities ─────────────────────────────────────

    private void sendResponse(HttpExchange exchange, int statusCode, String contentType, byte[] data) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType + "; charset=UTF-8");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        
        // Handle CORS Pre-flight pre-emptively
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        exchange.sendResponseHeaders(statusCode, data.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(data);
        }
    }

    private void sendError(HttpExchange exchange, int statusCode, String message) throws IOException {
        JsonObject errorJson = new JsonObject();
        errorJson.addProperty("status", "error");
        errorJson.addProperty("message", message);
        byte[] bytes = gson.toJson(errorJson).getBytes(StandardCharsets.UTF_8);
        sendResponse(exchange, statusCode, "application/json", bytes);
    }

    private void sendMethodNotAllowed(HttpExchange exchange) throws IOException {
        sendError(exchange, 405, "Method Not Allowed");
    }

    /**
     * Handles local file reading requests.
     * GET /api/file/read?filePath=relative/path/to/file
     */
    private class FileReadHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            // Handle CORS pre-flight
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendResponse(exchange, 204, "application/json", new byte[0]);
                return;
            }

            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }

            // Parse query parameters
            String query = exchange.getRequestURI().getQuery();
            String filePath = null;
            if (query != null) {
                for (String param : query.split("&")) {
                    String[] pair = param.split("=", 2);
                    if (pair.length == 2 && "filePath".equals(pair[0])) {
                        filePath = java.net.URLDecoder.decode(pair[1], StandardCharsets.UTF_8);
                    }
                }
            }

            if (filePath == null || filePath.isBlank()) {
                sendError(exchange, 400, "Missing required query parameter 'filePath'.");
                return;
            }

            try {
                // Use FileLoader to check path, check size, read contents
                String content = FileLoader.load(filePath);
                
                JsonObject response = new JsonObject();
                response.addProperty("status", "success");
                response.addProperty("filePath", filePath);
                response.addProperty("content", content);

                byte[] responseBytes = gson.toJson(response).getBytes(StandardCharsets.UTF_8);
                sendResponse(exchange, 200, "application/json", responseBytes);
            } catch (FileLoader.FileLoadException e) {
                sendError(exchange, 400, "File Load Error: " + e.getMessage());
            } catch (Exception e) {
                sendError(exchange, 500, "Failed to read file: " + e.getMessage());
            }
        }
    }

    /**
     * Handles Git clone requests.
     * POST /api/git/clone
     * Body: { "repoUrl": "https://github.com/user/repo" }
     */
    private class GitCloneHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            // Handle CORS pre-flight
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendResponse(exchange, 204, "application/json", new byte[0]);
                return;
            }

            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }

            try {
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                JsonObject req = JsonParser.parseString(body).getAsJsonObject();

                if (!req.has("repoUrl")) {
                    sendError(exchange, 400, "Missing required parameter 'repoUrl'.");
                    return;
                }

                String repoUrl = req.get("repoUrl").getAsString().trim();
                if (repoUrl.isEmpty()) {
                    sendError(exchange, 400, "Repository URL cannot be empty.");
                    return;
                }

                // Extract repository name
                String repoName = extractRepoName(repoUrl);
                if (repoName == null || repoName.isBlank()) {
                    sendError(exchange, 400, "Could not extract repository name from URL.");
                    return;
                }

                // Target directory in workspace root: workspace_repos/repoName
                Path targetDir = Paths.get("workspace_repos", repoName).toAbsolutePath().normalize();

                // If folder already exists, delete it for a clean clone
                if (Files.exists(targetDir)) {
                    deleteDirectory(targetDir.toFile());
                }

                Files.createDirectories(targetDir.getParent());

                // Execute git clone command
                ProcessBuilder pb = new ProcessBuilder("git", "clone", repoUrl, targetDir.toString());
                pb.redirectErrorStream(true);
                Process process = pb.start();

                // Read process output
                String output;
                try (InputStream is = process.getInputStream()) {
                    output = new String(is.readAllBytes(), StandardCharsets.UTF_8);
                }

                int exitCode = process.waitFor();
                if (exitCode != 0) {
                    sendError(exchange, 500, "Git clone failed with exit code " + exitCode + ": " + output);
                    return;
                }

                JsonObject response = new JsonObject();
                response.addProperty("status", "success");
                response.addProperty("repoName", repoName);
                response.addProperty("message", "Cloned successfully to " + targetDir.getFileName());

                byte[] responseBytes = gson.toJson(response).getBytes(StandardCharsets.UTF_8);
                sendResponse(exchange, 200, "application/json", responseBytes);

            } catch (Exception e) {
                sendError(exchange, 500, "Git clone failed: " + e.getMessage());
            }
        }

        private String extractRepoName(String url) {
            // Remove trailing slashes and .git
            if (url.endsWith("/")) {
                url = url.substring(0, url.length() - 1);
            }
            if (url.endsWith(".git")) {
                url = url.substring(0, url.length() - 4);
            }
            int lastSlash = url.lastIndexOf('/');
            if (lastSlash >= 0) {
                return url.substring(lastSlash + 1);
            }
            return "cloned_repo";
        }

        private void deleteDirectory(java.io.File file) {
            java.io.File[] contents = file.listFiles();
            if (contents != null) {
                for (java.io.File f : contents) {
                    deleteDirectory(f);
                }
            }
            file.delete();
        }
    }
}
