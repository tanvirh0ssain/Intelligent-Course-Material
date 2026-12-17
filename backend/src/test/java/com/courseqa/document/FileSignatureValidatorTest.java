package com.courseqa.document;

import com.courseqa.common.ApiException;
import com.courseqa.domain.FileType;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileSignatureValidatorTest {

    @Test
    void acceptsValidPdfAndText() {
        assertThatCode(() -> FileSignatureValidator.validate(FileType.PDF,
                "%PDF-1.7\nbody".getBytes(StandardCharsets.US_ASCII))).doesNotThrowAnyException();
        assertThatCode(() -> FileSignatureValidator.validate(FileType.TXT,
                "plain text notes".getBytes(StandardCharsets.UTF_8))).doesNotThrowAnyException();
        assertThatCode(() -> FileSignatureValidator.validate(FileType.MD,
                "# Heading\n\ncontent".getBytes(StandardCharsets.UTF_8))).doesNotThrowAnyException();
    }

    @Test
    void acceptsDocxOnlyWhenZipContainsWordDocument() throws Exception {
        byte[] valid = docxZip();
        assertThatCode(() -> FileSignatureValidator.validate(FileType.DOCX, valid)).doesNotThrowAnyException();

        ByteArrayOutputStream zipBytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(zipBytes)) {
            zip.putNextEntry(new ZipEntry("notes.txt"));
            zip.write("not a docx".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        assertThatThrownBy(() -> FileSignatureValidator.validate(FileType.DOCX, zipBytes.toByteArray()))
                .isInstanceOf(ApiException.class)
                .extracting("code").isEqualTo("INVALID_FILE_CONTENT");
    }

    @Test
    void rejectsDisguisedExecutableAndEmptyBytes() {
        byte[] exe = new byte[]{0x4D, 0x5A, (byte) 0x90, 0x00, 0x03};
        assertThatThrownBy(() -> FileSignatureValidator.validate(FileType.PDF, exe))
                .isInstanceOf(ApiException.class)
                .extracting("code").isEqualTo("INVALID_FILE_CONTENT");
        assertThatThrownBy(() -> FileSignatureValidator.validate(FileType.TXT, new byte[0]))
                .isInstanceOf(ApiException.class)
                .extracting("code").isEqualTo("FILE_EMPTY");
        assertThatThrownBy(() -> FileSignatureValidator.validate(FileType.TXT, new byte[]{65, 0, 66}))
                .isInstanceOf(ApiException.class)
                .extracting("code").isEqualTo("INVALID_FILE_CONTENT");
    }

    private byte[] docxZip() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            zip.putNextEntry(new ZipEntry("[Content_Types].xml"));
            zip.write("<Types/>".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            zip.putNextEntry(new ZipEntry("word/document.xml"));
            zip.write("<w:document/>".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return bytes.toByteArray();
    }
}
