
package com.devflow.devflow_backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    @Value("${app.file.upload-dir}")
    private String uploadDirectory;

    private static final Set<String> ALLOWED_EXTENSIONS =
            Set.of("pdf", "png", "jpg", "jpeg", "txt", "doc", "docx");

    public String storeFile(MultipartFile file) throws IOException {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File cannot be empty");
        }

        String originalName = file.getOriginalFilename();

        if (originalName == null || originalName.isBlank()) {
            throw new IllegalArgumentException("Invalid file name");
        }

        String safeName = Paths.get(originalName)
                .getFileName()
                .toString();

        int dotIndex = safeName.lastIndexOf('.');

        if (dotIndex <= 0 || dotIndex == safeName.length() - 1) {
            throw new IllegalArgumentException("File extension is required");
        }

        String extension = safeName.substring(dotIndex + 1)
                .toLowerCase();

        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("File type is not allowed");
        }

        Path uploadPath = Paths.get(uploadDirectory)
                .toAbsolutePath()
                .normalize();

        Files.createDirectories(uploadPath);

        String storedFileName =
                UUID.randomUUID() + "." + extension;

        Path targetPath = uploadPath
                .resolve(storedFileName)
                .normalize();

        if (!targetPath.startsWith(uploadPath)) {
            throw new SecurityException("Invalid file path");
        }

        Files.copy(file.getInputStream(), targetPath);

        return targetPath.toString();
    }

    public void deleteFile(String filePath) throws IOException {

        Path uploadPath = Paths.get(uploadDirectory)
                .toAbsolutePath()
                .normalize();

        Path targetPath = Paths.get(filePath)
                .toAbsolutePath()
                .normalize();

        if (!targetPath.startsWith(uploadPath)
                || targetPath.equals(uploadPath)) {
            throw new SecurityException("Invalid file path");
        }

        Files.deleteIfExists(targetPath);
    }
}
