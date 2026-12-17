package com.courseqa.document;

import com.courseqa.common.ApiException;
import com.courseqa.config.AppProperties;
import com.courseqa.domain.FileType;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

@Component
@Slf4j
public class LocalFileStorage {

    private final Path root;

    public LocalFileStorage(AppProperties properties) {
        this.root = Paths.get(properties.getStorage().getUploadDir()).toAbsolutePath().normalize();
    }

    @PostConstruct
    void init() {
        try {
            Files.createDirectories(root);
            log.info("Using upload directory: {}", root);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not create upload directory: " + root, ex);
        }
    }

    public StoredFile store(byte[] content, FileType type) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        String subDir = String.format("%04d/%02d", today.getYear(), today.getMonthValue());
        String storedFilename = UUID.randomUUID() + "." + type.extension();
        Path targetDir = root.resolve(subDir).normalize();
        Path target = targetDir.resolve(storedFilename).normalize();
        if (!target.startsWith(root) || !targetDir.startsWith(root)) {
            throw new IllegalStateException("Resolved upload path escapes the storage root");
        }
        try {
            Files.createDirectories(targetDir);
            Files.write(target, content, StandardOpenOption.CREATE_NEW);
            String relative = root.relativize(target).toString().replace('\\', '/');
            return new StoredFile(storedFilename, relative);
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "STORAGE_ERROR",
                    "Could not store the uploaded file.");
        }
    }

    public Path resolveExisting(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "FILE_NOT_FOUND", "The stored file is not available.");
        }
        Path path = root.resolve(relativePath).normalize();
        if (!path.startsWith(root)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_FILE_PATH", "Invalid stored file path.");
        }
        if (!Files.isRegularFile(path)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "FILE_NOT_FOUND", "The stored file is not available.");
        }
        return path;
    }

    public void deleteQuietly(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return;
        }
        try {
            Path path = root.resolve(relativePath).normalize();
            if (path.startsWith(root)) {
                boolean deleted = Files.deleteIfExists(path);
                if (!deleted) {
                    log.debug("Stored file already absent: {}", path);
                }
            } else {
                log.warn("Refusing to delete path outside upload root: {}", relativePath);
            }
        } catch (IOException ex) {
            log.warn("Could not delete stored file {}: {}", relativePath, ex.getMessage());
        }
    }

    public Path root() {
        return root;
    }

    public record StoredFile(String storedFilename, String relativePath) {
    }
}
