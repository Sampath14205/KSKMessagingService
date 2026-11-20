package com.example.whatsapp.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.UriUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.nio.charset.StandardCharsets;

@Service
public class MediaStorageService {

    private static final long MAX_IMAGE_BYTES = 10L * 1024 * 1024;
    private static final Set<String> ALLOWED_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp");

    private final Path uploadDirectory;
    private final String publicBaseUrl;

    public MediaStorageService(
            @Value("${app.media.upload-dir:./uploads}") String uploadDir,
            @Value("${app.media.public-base-url:http://localhost:8080}") String publicBaseUrl) {
        this.uploadDirectory = Path.of(uploadDir).toAbsolutePath().normalize();
        this.publicBaseUrl = publicBaseUrl.replaceAll("/+$", "");
    }

    public StoredImage store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select an image to upload.");
        }
        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw new IllegalArgumentException("Image size must not exceed 10 MB.");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Only JPEG, PNG and WEBP images are supported.");
        }

        String extension = switch (contentType.toLowerCase(Locale.ROOT)) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> throw new IllegalArgumentException("Unsupported image type.");
        };
        String filename = UUID.randomUUID() + extension;

        try {
            Files.createDirectories(uploadDirectory);
            Path destination = uploadDirectory.resolve(filename).normalize();
            if (!destination.startsWith(uploadDirectory)) {
                throw new IllegalArgumentException("Invalid upload path.");
            }
            Files.copy(file.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);
            String url = publicBaseUrl + "/uploads/" + UriUtils.encodePathSegment(filename, StandardCharsets.UTF_8);
            return new StoredImage(filename, destination.toString(), url, contentType, file.getSize());
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to save uploaded image.", ex);
        }
    }

    public Path getUploadDirectory() {
        return uploadDirectory;
    }

    public record StoredImage(String filename, String path, String url, String contentType, long size) {}
}
