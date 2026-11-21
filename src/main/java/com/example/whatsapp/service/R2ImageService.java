package com.example.whatsapp.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class R2ImageService {

    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;
    private static final Pattern SAFE_BUSINESS_ID = Pattern.compile("[A-Za-z0-9_-]{1,80}");

    private final S3Client s3Client;
    private final String bucketName;
    private final String publicBaseUrl;

    public R2ImageService(
            S3Client s3Client,
            @Value("${cloudflare.r2.bucket-name}") String bucketName,
            @Value("${cloudflare.r2.public-base-url}") String publicBaseUrl) {
        this.s3Client = s3Client;
        this.bucketName = bucketName;
        this.publicBaseUrl = publicBaseUrl.replaceAll("/+$", "");
    }

    public String uploadImage(String businessId, MultipartFile image) {
        if (businessId == null || !SAFE_BUSINESS_ID.matcher(businessId).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "businessId must contain only letters, numbers, underscore or hyphen (max 80 characters)");
        }
        if (image == null || image.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image file is required");
        }
        if (image.getSize() > MAX_FILE_SIZE) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Maximum image size is 10 MB");
        }

        String contentType = image.getContentType();
        if (contentType == null || !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only image files are allowed");
        }

        String originalName = StringUtils.cleanPath(
                image.getOriginalFilename() == null ? "image" : image.getOriginalFilename());
        String extension = getSafeExtension(originalName, contentType);
        String objectKey = businessId + "/" + UUID.randomUUID() + extension;

        try {
            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(objectKey)
                    .contentType(contentType)
                    .build();

            s3Client.putObject(request, RequestBody.fromInputStream(image.getInputStream(), image.getSize()));

            return publicBaseUrl + "/" + objectKey;
        } catch (IOException | S3Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Unable to upload image to Cloudflare R2", ex);
        }catch (Exception ex){
            ex.printStackTrace();
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Unable to upload image to Cloudflare R2", ex);
        }
    }

    private String getSafeExtension(String filename, String contentType) {
        String ext = StringUtils.getFilenameExtension(filename);
        if (ext != null && ext.matches("[A-Za-z0-9]{1,8}")) {
            return "." + ext.toLowerCase(Locale.ROOT);
        }
        return switch (contentType.toLowerCase(Locale.ROOT)) {
            case MediaType.IMAGE_PNG_VALUE -> ".png";
            case MediaType.IMAGE_JPEG_VALUE -> ".jpg";
            case MediaType.IMAGE_GIF_VALUE -> ".gif";
            case "image/webp" -> ".webp";
            case "image/bmp" -> ".bmp";
            case "image/svg+xml" -> ".svg";
            default -> ".img";
        };
    }
}
