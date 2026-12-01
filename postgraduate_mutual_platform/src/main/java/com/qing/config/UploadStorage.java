package com.qing.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Component
public class UploadStorage {

    private final Path uploadDirectory;

    public UploadStorage(@Value("${file.upload-dir:static/upload}") String uploadDir) {
        this.uploadDirectory = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public Path getUploadDirectory() throws IOException {
        Files.createDirectories(uploadDirectory);
        return uploadDirectory;
    }

    public String getResourceLocation() {
        String location = uploadDirectory.toUri().toString();
        return location.endsWith("/") ? location : location + "/";
    }
}
