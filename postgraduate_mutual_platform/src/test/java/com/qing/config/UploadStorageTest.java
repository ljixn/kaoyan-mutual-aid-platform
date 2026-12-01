package com.qing.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UploadStorageTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void usesTheSameDirectoryForWritingAndServing() throws Exception {
        Path configuredDirectory = temporaryDirectory.resolve("uploads");
        UploadStorage storage = new UploadStorage(configuredDirectory.toString());

        assertEquals(configuredDirectory, storage.getUploadDirectory());
        assertTrue(Files.isDirectory(configuredDirectory));
        assertEquals(configuredDirectory.toUri().toString(), storage.getResourceLocation());
    }
}
