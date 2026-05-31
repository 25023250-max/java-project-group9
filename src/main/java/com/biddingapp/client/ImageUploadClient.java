package com.biddingapp.client;

import com.biddingapp.common.NetworkConfig;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;

public final class ImageUploadClient {
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    private ImageUploadClient() {
    }

    public static String upload(File file) throws IOException, InterruptedException {
        String contentType = Files.probeContentType(file.toPath());
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new IllegalArgumentException("File da chon khong phai la anh.");
        }
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://" + NetworkConfig.serverHost() + ":" + NetworkConfig.imagePort() + "/images/upload"))
                .header("Content-Type", contentType)
                .POST(HttpRequest.BodyPublishers.ofFile(file.toPath()))
                .build();
        HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 201) {
            throw new IOException("Upload anh that bai: " + response.body());
        }
        return response.body();
    }
}
