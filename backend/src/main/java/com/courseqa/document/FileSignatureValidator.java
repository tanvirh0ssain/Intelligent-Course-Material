package com.courseqa.document;

import com.courseqa.common.ApiException;
import com.courseqa.domain.FileType;
import org.springframework.http.HttpStatus;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class FileSignatureValidator {

    private FileSignatureValidator() {
    }

    public static void validate(FileType type, byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "FILE_EMPTY", "The uploaded file is empty.");
        }
        boolean valid = switch (type) {
            case PDF -> isPdf(bytes);
            case DOCX -> isDocx(bytes);
            case TXT, MD -> isTextLike(bytes);
        };
        if (!valid) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_FILE_CONTENT",
                    "The file content does not match its extension. Upload a valid " + type.name() + " file.");
        }
    }

    private static boolean isPdf(byte[] bytes) {
        int limit = Math.min(bytes.length, 1024);
        byte[] marker = "%PDF-".getBytes(StandardCharsets.US_ASCII);
        outer:
        for (int i = 0; i <= limit - marker.length; i++) {
            for (int j = 0; j < marker.length; j++) {
                if (bytes[i + j] != marker[j]) {
                    continue outer;
                }
            }
            return true;
        }
        return false;
    }

    private static boolean isDocx(byte[] bytes) {
        if (bytes.length < 4 || bytes[0] != 0x50 || bytes[1] != 0x4B || bytes[2] != 0x03 || bytes[3] != 0x04) {
            return false;
        }
        boolean hasContentTypes = false;
        boolean hasDocument = false;
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                String name = entry.getName();
                if ("[Content_Types].xml".equals(name)) {
                    hasContentTypes = true;
                }
                if ("word/document.xml".equals(name)) {
                    hasDocument = true;
                }
                if (hasContentTypes && hasDocument) {
                    return true;
                }
            }
        } catch (Exception ex) {
            return false;
        }
        return hasContentTypes && hasDocument;
    }

    private static boolean isTextLike(byte[] bytes) {
        int limit = Math.min(bytes.length, 8192);
        for (int i = 0; i < limit; i++) {
            if (bytes[i] == 0) {
                return false;
            }
        }
        return true;
    }
}
