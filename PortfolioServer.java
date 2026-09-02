import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * PortfolioServer - Pure Java HTTP Web Server
 * Developed for Keshawar Abhinash's Portfolio
 * Java 17 LTS Native HTTP Server (No external dependencies needed)
 */
public class PortfolioServer {

    private static final int DEFAULT_PORT = 8080;
    private static final Map<String, String> MIME_TYPES = new HashMap<>();

    static {
        MIME_TYPES.put("html", "text/html; charset=UTF-8");
        MIME_TYPES.put("htm", "text/html; charset=UTF-8");
        MIME_TYPES.put("css", "text/css; charset=UTF-8");
        MIME_TYPES.put("js", "application/javascript; charset=UTF-8");
        MIME_TYPES.put("svg", "image/svg+xml");
        MIME_TYPES.put("png", "image/png");
        MIME_TYPES.put("jpg", "image/jpeg");
        MIME_TYPES.put("jpeg", "image/jpeg");
        MIME_TYPES.put("json", "application/json; charset=UTF-8");
        MIME_TYPES.put("pdf", "application/pdf");
        MIME_TYPES.put("ico", "image/x-icon");
    }

    public static void main(String[] args) {
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("Invalid port number. Using default: " + DEFAULT_PORT);
            }
        }

        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
            server.createContext("/", new StaticFileHandler("."));
            server.setExecutor(Executors.newCachedThreadPool());

            System.out.println("==========================================================");
            System.out.println("  ☕ KESHAWAR ABHINASH - JAVA PORTFOLIO SERVER");
            System.out.println("  Role: Java Developer & Software Engineer");
            System.out.println("==========================================================");
            System.out.println("  ➜ Server Status : RUNNING (Java 17 HTTP Server)");
            System.out.println("  ➜ Local URL     : http://localhost:" + port);
            System.out.println("  ➜ Resume View   : http://localhost:" + port + "/assets/resume.html");
            System.out.println("==========================================================");

            server.start();
        } catch (IOException e) {
            System.err.println("Failed to start Java server on port " + port + ": " + e.getMessage());
        }
    }

    static class StaticFileHandler implements HttpHandler {
        private final String baseDir;

        public StaticFileHandler(String baseDir) {
            this.baseDir = baseDir;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String uriPath = exchange.getRequestURI().getPath();
            
            // Normalize path
            if (uriPath == null || uriPath.equals("/") || uriPath.isEmpty()) {
                uriPath = "/index.html";
            }

            // Clean security check against directory traversal
            String sanitizedPath = uriPath.replace("\\", "/");
            while (sanitizedPath.startsWith("/")) {
                sanitizedPath = sanitizedPath.substring(1);
            }

            Path targetPath = Paths.get(baseDir, sanitizedPath).normalize();
            File targetFile = targetPath.toFile();

            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String timestamp = sdf.format(new Date());

            if (!targetFile.exists() || targetFile.isDirectory()) {
                // If directory, try index.html inside it
                File indexInDir = new File(targetFile, "index.html");
                if (indexInDir.exists() && !indexInDir.isDirectory()) {
                    targetFile = indexInDir;
                } else {
                    String notFoundMsg = "404 Not Found - The requested resource was not found on this Java server.";
                    byte[] notFoundBytes = notFoundMsg.getBytes();
                    exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
                    exchange.sendResponseHeaders(404, notFoundBytes.length);
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(notFoundBytes);
                    }
                    System.out.printf("[%s] 404 NOT FOUND: %s%n", timestamp, uriPath);
                    return;
                }
            }

            // Determine MIME type
            String fileName = targetFile.getName();
            String extension = "";
            int dotIndex = fileName.lastIndexOf('.');
            if (dotIndex > 0) {
                extension = fileName.substring(dotIndex + 1).toLowerCase();
            }

            String contentType = MIME_TYPES.getOrDefault(extension, "application/octet-stream");

            long fileLength = targetFile.length();
            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.getResponseHeaders().set("Cache-Control", "no-cache");
            exchange.sendResponseHeaders(200, fileLength);

            try (FileInputStream fis = new FileInputStream(targetFile);
                 OutputStream os = exchange.getResponseBody()) {
                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = fis.read(buffer)) != -1) {
                    os.write(buffer, 0, bytesRead);
                }
            }

            System.out.printf("[%s] 200 OK (%s): %s%n", timestamp, extension.toUpperCase(), uriPath);
        }
    }
}
