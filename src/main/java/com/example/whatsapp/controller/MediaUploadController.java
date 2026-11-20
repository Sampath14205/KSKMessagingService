package com.example.whatsapp.controller;

import com.example.whatsapp.service.MediaStorageService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/whatsapp/media")
public class MediaUploadController {

    private final MediaStorageService mediaStorageService;

    public MediaUploadController(MediaStorageService mediaStorageService) {
        this.mediaStorageService = mediaStorageService;
    }

    @PostMapping(value = "/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadImage(@RequestPart("file") MultipartFile file) {
        MediaStorageService.StoredImage image = mediaStorageService.store(file);
        return ResponseEntity.ok(Map.of(
                "message", "Image uploaded successfully",
                "filename", image.filename(),
                "publicPath", "/uploads/" + image.filename(),
                "imageUrl", image.url(),
                "contentType", image.contentType(),
                "size", image.size()
        ));
    }
}
