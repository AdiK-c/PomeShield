package com.pomegranate.backend.service.marketplace;

import com.pomegranate.backend.exception.BadRequestException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
public class LicenseStorageService {

    private static final Logger log = LoggerFactory.getLogger(LicenseStorageService.class);

    private final Path licenseStorageLocation;
    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024; // 5 MB
    private static final List<String> ALLOWED_EXTENSIONS = Arrays.asList("pdf", "jpg", "jpeg", "png");
    private static final List<String> ALLOWED_MIME_TYPES = Arrays.asList(
            "application/pdf",
            "image/jpeg",
            "image/png"
    );

    public LicenseStorageService(@Value("${app.storage.licenses:./storage/licenses}") String licenseDir) {
        this.licenseStorageLocation = Paths.get(licenseDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.licenseStorageLocation);
        } catch (IOException ex) {
            log.error("Could not create license storage directory: {}", this.licenseStorageLocation, ex);
        }
    }

    public void validateLicenseDocument(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Uploaded license document is empty");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BadRequestException("Uploaded license file exceeds maximum allowed size of 5MB");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || !originalFilename.contains(".")) {
            throw new BadRequestException("File must have a valid extension (.pdf, .jpg, .jpeg, .png)");
        }

        String extension = originalFilename.substring(originalFilename.lastIndexOf('.') + 1).toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BadRequestException("Unsupported file extension: " + extension + ". Allowed extensions: " + ALLOWED_EXTENSIONS);
        }

        String contentType = file.getContentType();
        if (contentType != null && !ALLOWED_MIME_TYPES.contains(contentType.toLowerCase())) {
            throw new BadRequestException("Unsupported MIME content type: " + contentType + ". Allowed: " + ALLOWED_MIME_TYPES);
        }
    }

    public String storeLicenseDocument(MultipartFile file) {
        validateLicenseDocument(file);

        String originalFilename = file.getOriginalFilename();
        String extension = originalFilename.substring(originalFilename.lastIndexOf('.')).toLowerCase();
        String uniqueFilename = "license_" + UUID.randomUUID().toString() + extension;

        try {
            Path targetLocation = this.licenseStorageLocation.resolve(uniqueFilename).normalize();
            if (!targetLocation.startsWith(this.licenseStorageLocation)) {
                throw new BadRequestException("Security error: Invalid path traversal in file storage");
            }

            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetLocation, StandardCopyOption.REPLACE_EXISTING);
            }

            return targetLocation.toString();
        } catch (IOException ex) {
            log.error("Failed to store uploaded license file: {}", originalFilename, ex);
            throw new RuntimeException("Could not store uploaded license file. Please try again.", ex);
        }
    }
}
