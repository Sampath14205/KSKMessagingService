package com.example.whatsapp.controller;

import com.example.whatsapp.service.R2ImageService;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/images")
@Validated
public class ImageUploadController {

    private final R2ImageService r2ImageService;

    public ImageUploadController(R2ImageService r2ImageService) {
        this.r2ImageService = r2ImageService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<String> uploadImage(@RequestParam("businessId") @NotBlank String businessId, @RequestPart("image") MultipartFile image) {
        String publicUrl = r2ImageService.uploadImage(businessId, image);
        return ResponseEntity.ok(publicUrl);
    }
}
