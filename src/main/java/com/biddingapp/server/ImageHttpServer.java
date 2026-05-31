package com.biddingapp.server;

import com.biddingapp.common.NetworkConfig;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.Executors;

public final class ImageHttpServer {
    private static final int MAX_IMAGE_BYTES = 5 * 1024 * 1024;
    private static final Path UPLOAD_DIRECTORY = Path.of("uploads").toAbsolutePath().normalize();

    private ImageHttpServer() {
    }

    public static void start() {
        try {
            Files.createDirectories(UPLOAD_DIRECTORY);
            HttpServer server = HttpServer.create(new InetSocketAddress(NetworkConfig.imagePort()), 0);
            server.createContext("/images/upload", ImageHttpServer::upload);
            server.createContext("/images/", ImageHttpServer::download);
            server.setExecutor(Executors.newCachedThreadPool());
            server.start();
            System.out.println("[IMAGE] HTTP server running on port " + NetworkConfig.imagePort());
        } catch (IOException e) {
            throw new IllegalStateException("Khong khoi dong duoc image HTTP server.", e);
        }
    }

    private static void upload(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            respond(exchange, 405, "Only POST is supported.");
            return;
        }
        String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
        if (contentType == null || !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            respond(exchange, 415, "Only image files are supported.");
            return;
        }

        byte[] content;
        try (InputStream input = exchange.getRequestBody()) {
            content = input.readNBytes(MAX_IMAGE_BYTES + 1);
        }
        if (content.length == 0 || content.length > MAX_IMAGE_BYTES) {
            respond(exchange, 413, "Image must be between 1 byte and 5 MB.");
            return;
        }

        String fileName = UUID.randomUUID() + extension(contentType);
        Path target = UPLOAD_DIRECTORY.resolve(fileName).normalize();
        if (!target.getParent().equals(UPLOAD_DIRECTORY)) {
            respond(exchange, 400, "Invalid image name.");
            return;
        }
        Files.write(target, content, StandardOpenOption.CREATE_NEW);
        String host = exchange.getRequestHeaders().getFirst("Host");
        if (host == null || host.isBlank()) {
            host = "localhost:" + NetworkConfig.imagePort();
        }
        respond(exchange, 201, "http://" + host + "/images/" + fileName);
    }

    private static void download(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            respond(exchange, 405, "Only GET is supported.");
            return;
        }
        String fileName = exchange.getRequestURI().getPath().substring("/images/".length());
        Path target = UPLOAD_DIRECTORY.resolve(fileName).normalize();
        if (!target.getParent().equals(UPLOAD_DIRECTORY) || !Files.isRegularFile(target)) {
            respond(exchange, 404, "Image not found.");
            return;
        }
        String contentType = Files.probeContentType(target);
        exchange.getResponseHeaders().set("Content-Type", contentType == null ? "application/octet-stream" : contentType);
        exchange.sendResponseHeaders(200, Files.size(target));
        try (var output = exchange.getResponseBody()) {
            Files.copy(target, output);
        }
    }

    private static String extension(String contentType) {
        if (contentType.contains("png")) return ".png";
        if (contentType.contains("gif")) return ".gif";
        if (contentType.contains("webp")) return ".webp";
        return ".jpg";
    }

    private static void respond(HttpExchange exchange, int status, String content) throws IOException {
        byte[] bytes = content.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (var output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }
}
