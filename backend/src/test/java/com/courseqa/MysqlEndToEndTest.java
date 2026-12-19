package com.courseqa;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "RUN_MYSQL_IT", matches = "true")
class MysqlEndToEndTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullWorkflowAgainstMysql() throws Exception {
        String studentToken = login("student01", "Student@123");
        String student2Token = login("student02", "Student@123");
        String adminToken = login("admin01", "Admin@123");
        String instructorToken = login("instructor01", "Instructor@123");
        String instructor2Token = login("instructor02", "Instructor@123");

        // FAQ-prioritized hybrid search with FULLTEXT passage retrieval and safe highlighting.
        MvcResult searchResult = mockMvc.perform(post("/api/qa/search")
                        .header("Authorization", bearer(studentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "query", "difference between process and thread",
                                "categoryId", 1,
                                "topK", 5))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("HYBRID"))
                .andExpect(jsonPath("$.faqMatches[0].faqId").value(1))
                .andExpect(jsonPath("$.passages.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.passages[0].documentId").value(1))
                .andReturn();
        JsonNode searchBody = objectMapper.readTree(searchResult.getResponse().getContentAsString());
        assertThat(searchBody.get("queryLogId").asLong()).isPositive();
        boolean anyHighlight = false;
        for (JsonNode passage : searchBody.get("passages")) {
            for (JsonNode segment : passage.get("highlightSegments")) {
                if (segment.get("highlighted").asBoolean()) {
                    anyHighlight = true;
                }
            }
        }
        assertThat(anyHighlight).isTrue();

        // Empty results are explicit, returned with 200, and still logged.
        MvcResult emptyResult = mockMvc.perform(post("/api/qa/search")
                        .header("Authorization", bearer(studentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("query", "zzzqqq nonexistent phrase", "topK", 5))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.faqMatches.length()").value(0))
                .andExpect(jsonPath("$.passages.length()").value(0))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andReturn();
        assertThat(objectMapper.readTree(emptyResult.getResponse().getContentAsString())
                .get("queryLogId").asLong()).isPositive();

        // Personal history includes the logged queries and their source snapshots.
        mockMvc.perform(get("/api/qa/history").param("size", "20")
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.content[0].sources").isArray());

        // RBAC: student cannot use admin endpoints, and document lists stay ownership-scoped.
        mockMvc.perform(get("/api/admin/users").header("Authorization", bearer(studentToken)))
                .andExpect(status().isForbidden());
        MvcResult studentDocuments = mockMvc.perform(get("/api/documents")
                        .param("size", "100")
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andReturn();
        for (JsonNode document : objectMapper.readTree(studentDocuments.getResponse().getContentAsString())
                .get("content")) {
            assertThat(document.get("uploadedBy").asLong()).isEqualTo(4L);
        }
        mockMvc.perform(get("/api/documents/1").header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk());

        // Admin analytics aggregates the seeded and new query logs.
        mockMvc.perform(get("/api/admin/analytics/queries").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQueries").value(org.hamcrest.Matchers.greaterThanOrEqualTo(4)))
                .andExpect(jsonPath("$.topQueries").isArray())
                .andExpect(jsonPath("$.topDocuments").isArray());

        // Ownership: READY seeded documents are readable, but only the owner/admin can delete them.
        mockMvc.perform(get("/api/documents/1").header("Authorization", bearer(instructor2Token)))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/documents/1").header("Authorization", bearer(instructor2Token)))
                .andExpect(status().isForbidden());

        // Upload TXT -> READY with a chunk; duplicate content -> 409.
        String unique = "End to end upload " + UUID.randomUUID()
                + " explains how a thread pool reuses worker threads and isolates process memory.";
        MockMultipartFile txtFile = new MockMultipartFile("file", "e2e-upload.txt", "text/plain",
                unique.getBytes(StandardCharsets.UTF_8));
        MvcResult uploadResult = mockMvc.perform(multipart("/api/documents")
                        .file(txtFile)
                        .param("title", "E2E Upload " + UUID.randomUUID())
                        .param("categoryId", "1")
                        .param("tags", "E2E, Threads")
                        .header("Authorization", bearer(instructorToken)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("READY"))
                .andExpect(jsonPath("$.chunkCount").value(1))
                .andExpect(jsonPath("$.tags").value("e2e,threads"))
                .andReturn();
        long uploadedId = objectMapper.readTree(uploadResult.getResponse().getContentAsString()).get("id").asLong();

        MockMultipartFile duplicate = new MockMultipartFile("file", "e2e-copy.txt", "text/plain",
                unique.getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/documents")
                        .file(duplicate)
                        .param("title", "E2E Duplicate")
                        .param("categoryId", "1")
                        .header("Authorization", bearer(instructorToken)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_DOCUMENT"));

        MockMultipartFile fakePdf = new MockMultipartFile("file", "fake.pdf", "application/pdf",
                unique.getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/documents")
                        .file(fakePdf)
                        .param("title", "Fake PDF")
                        .param("categoryId", "1")
                        .header("Authorization", bearer(instructorToken)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_FILE_CONTENT"));

        // A PDF with no extractable text becomes FAILED, not READY.
        ByteArrayOutputStream blankPdfBytes = new ByteArrayOutputStream();
        try (PDDocument blank = new PDDocument()) {
            blank.addPage(new PDPage());
            blank.save(blankPdfBytes);
        }
        MockMultipartFile blankPdf = new MockMultipartFile("file", "blank.pdf", "application/pdf",
                blankPdfBytes.toByteArray());
        MvcResult failedUpload = mockMvc.perform(multipart("/api/documents")
                        .file(blankPdf)
                        .param("title", "Blank PDF " + UUID.randomUUID())
                        .param("categoryId", "1")
                        .header("Authorization", bearer(instructorToken)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.chunkCount").value(0))
                .andExpect(jsonPath("$.errorMessage").value(org.hamcrest.Matchers.containsString("No extractable text")))
                .andReturn();
        long failedId = objectMapper.readTree(failedUpload.getResponse().getContentAsString()).get("id").asLong();

        // Download increments the document's download count (Day 6 change request).
        mockMvc.perform(get("/api/documents/{id}/file", uploadedId)
                        .header("Authorization", bearer(instructorToken)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/documents/{id}", uploadedId)
                        .header("Authorization", bearer(instructorToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.downloadCount").value(1));

        // Student upload, scoped listing, READY access, and cross-student delete protection.
        String studentTitle = "Student E2E Upload " + UUID.randomUUID();
        String studentNotes = "Student end to end upload " + UUID.randomUUID()
                + " explains AVL rotations and balanced binary search trees.";
        MockMultipartFile studentFile = new MockMultipartFile("file", "student-e2e-upload.txt",
                "text/plain", studentNotes.getBytes(StandardCharsets.UTF_8));
        MvcResult studentUploadResult = mockMvc.perform(multipart("/api/documents")
                        .file(studentFile)
                        .param("title", studentTitle)
                        .param("categoryId", "1")
                        .param("tags", "Student, E2E")
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("READY"))
                .andExpect(jsonPath("$.uploadedBy").value(4))
                .andExpect(jsonPath("$.tags").value("student,e2e"))
                .andReturn();
        long studentUploadedId = objectMapper.readTree(studentUploadResult.getResponse().getContentAsString())
                .get("id").asLong();

        mockMvc.perform(get("/api/documents").param("keyword", studentTitle)
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(studentUploadedId));
        mockMvc.perform(delete("/api/documents/1").header("Authorization", bearer(studentToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/documents/{id}", studentUploadedId)
                        .header("Authorization", bearer(student2Token)))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/documents/{id}", studentUploadedId)
                        .header("Authorization", bearer(student2Token)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/documents/{id}/file", studentUploadedId)
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/documents/{id}", studentUploadedId)
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.downloadCount").value(1));

        // Cleanup test rows; seeded data remains.
        mockMvc.perform(delete("/api/documents/{id}", uploadedId)
                        .header("Authorization", bearer(instructorToken)))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/documents/{id}", failedId)
                        .header("Authorization", bearer(instructorToken)))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/documents/{id}", studentUploadedId)
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/documents/{id}", uploadedId)
                        .header("Authorization", bearer(instructorToken)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/documents/{id}", studentUploadedId)
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isNotFound());
    }

    private String login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", username, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
