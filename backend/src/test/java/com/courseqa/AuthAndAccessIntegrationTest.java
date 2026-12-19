package com.courseqa;

import com.courseqa.category.CourseCategory;
import com.courseqa.category.CourseCategoryRepository;
import com.courseqa.document.DocumentChunkRepository;
import com.courseqa.document.DocumentRepository;
import com.courseqa.domain.FaqStatus;
import com.courseqa.domain.UserRole;
import com.courseqa.domain.UserStatus;
import com.courseqa.faq.Faq;
import com.courseqa.faq.FaqRepository;
import com.courseqa.qa.QueryLogRepository;
import com.courseqa.qa.QueryLogSourceRepository;
import com.courseqa.user.User;
import com.courseqa.user.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndAccessIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private CourseCategoryRepository categoryRepository;
    @Autowired
    private DocumentRepository documentRepository;
    @Autowired
    private DocumentChunkRepository chunkRepository;
    @Autowired
    private FaqRepository faqRepository;
    @Autowired
    private QueryLogRepository queryLogRepository;
    @Autowired
    private QueryLogSourceRepository queryLogSourceRepository;

    private User admin;
    private User instructor;
    private User instructor2;
    private User student;
    private CourseCategory category;

    @BeforeEach
    void setUp() {
        queryLogSourceRepository.deleteAll();
        queryLogRepository.deleteAll();
        chunkRepository.deleteAll();
        documentRepository.deleteAll();
        faqRepository.deleteAll();
        categoryRepository.deleteAll();
        userRepository.deleteAll();

        admin = createUser("admin01", "Admin User", UserRole.ADMIN);
        instructor = createUser("instructor01", "Maya Lin", UserRole.INSTRUCTOR);
        instructor2 = createUser("instructor02", "Daniel Ortiz", UserRole.INSTRUCTOR);
        student = createUser("student01", "Alex Chen", UserRole.STUDENT);

        category = new CourseCategory();
        category.setName("Computer Science Fundamentals");
        category.setCode("CS101");
        category.setDescription("Core topics");
        category.setActive(true);
        category.setCreatedBy(admin);
        category = categoryRepository.save(category);

        Faq faq = new Faq();
        faq.setCategory(category);
        faq.setCreatedBy(instructor);
        faq.setQuestion("What is a process?");
        faq.setAnswer("A process is an independent program in execution.");
        faq.setPriority(1);
        faq.setStatus(FaqStatus.ACTIVE);
        faqRepository.save(faq);
    }

    @Test
    void loginRoleEnforcementAndDisabledAccountFlow() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", "student01", "password", "wrong-password"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));

        String studentToken = login("student01", "Student@123");
        mockMvc.perform(get("/api/auth/me").header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("student01"))
                .andExpect(jsonPath("$.role").value("STUDENT"));

        mockMvc.perform(get("/api/admin/users").header("Authorization", bearer(studentToken)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mockMvc.perform(get("/api/documents").header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        String adminToken = login("admin01", "Admin@123");
        mockMvc.perform(get("/api/admin/users").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(4));

        mockMvc.perform(patch("/api/admin/users/{id}/role", admin.getId())
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("role", "STUDENT"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SELF_ROLE_CHANGE"));

        mockMvc.perform(patch("/api/admin/users/{id}/status", admin.getId())
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "DISABLED"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SELF_DISABLE"));

        String instructorToken = login("instructor01", "Instructor@123");
        mockMvc.perform(patch("/api/admin/users/{id}/status", instructor.getId())
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "DISABLED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DISABLED"));

        mockMvc.perform(get("/api/auth/me").header("Authorization", bearer(instructorToken)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCOUNT_DISABLED"));
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", "instructor01", "password", "Instructor@123"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCOUNT_DISABLED"));
    }

    @Test
    void uploadOwnershipFaqArchiveAndCategoryRules() throws Exception {
        String instructorToken = login("instructor01", "Instructor@123");
        String instructor2Token = login("instructor02", "Instructor@123");
        String adminToken = login("admin01", "Admin@123");
        String studentToken = login("student01", "Student@123");
        createUser("student02", "Priya Nair", UserRole.STUDENT);
        String student2Token = login("student02", "Student@123");

        byte[] notes = "Threads share the address space of their process. Use a mutex to protect shared data."
                .getBytes(StandardCharsets.UTF_8);
        MockMultipartFile goodFile = new MockMultipartFile("file", "week-notes.txt", "text/plain", notes);
        MvcResult uploadResult = mockMvc.perform(multipart("/api/documents")
                        .file(goodFile)
                        .param("title", "Week 3 Notes")
                        .param("categoryId", category.getId().toString())
                        .param("description", "Uploaded in integration test")
                        .param("tags", "Review, Threads")
                        .header("Authorization", bearer(instructorToken)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("READY"))
                .andExpect(jsonPath("$.chunkCount").value(1))
                .andExpect(jsonPath("$.tags").value("review,threads"))
                .andReturn();
        long documentId = objectMapper.readTree(uploadResult.getResponse().getContentAsString()).get("id").asLong();

        MockMultipartFile duplicateFile = new MockMultipartFile("file", "week-notes-copy.txt", "text/plain", notes);
        mockMvc.perform(multipart("/api/documents")
                        .file(duplicateFile)
                        .param("title", "Duplicate Notes")
                        .param("categoryId", category.getId().toString())
                        .header("Authorization", bearer(instructorToken)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_DOCUMENT"))
                .andExpect(jsonPath("$.details.existingDocumentId").value(documentId));

        MockMultipartFile executable = new MockMultipartFile("file", "virus.exe", "application/octet-stream", notes);
        mockMvc.perform(multipart("/api/documents")
                        .file(executable)
                        .param("title", "Bad format")
                        .param("categoryId", category.getId().toString())
                        .header("Authorization", bearer(instructorToken)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_FILE"));

        MockMultipartFile fakePdf = new MockMultipartFile("file", "fake.pdf", "application/pdf", notes);
        mockMvc.perform(multipart("/api/documents")
                        .file(fakePdf)
                        .param("title", "Fake PDF")
                        .param("categoryId", category.getId().toString())
                        .header("Authorization", bearer(instructorToken)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_FILE_CONTENT"));

        byte[] studentNotes = ("Student seminar notes on balanced binary search trees and AVL rotations. "
                + "Use single and double rotations to keep tree height logarithmic.")
                .getBytes(StandardCharsets.UTF_8);
        MockMultipartFile studentFile = new MockMultipartFile(
                "file", "student-avl-notes.txt", "text/plain", studentNotes);
        MvcResult studentUploadResult = mockMvc.perform(multipart("/api/documents")
                        .file(studentFile)
                        .param("title", "Student AVL Notes")
                        .param("categoryId", category.getId().toString())
                        .param("tags", "Student, Review")
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("READY"))
                .andExpect(jsonPath("$.uploadedBy").value(student.getId()))
                .andExpect(jsonPath("$.tags").value("student,review"))
                .andReturn();
        long studentDocumentId = objectMapper.readTree(
                studentUploadResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/documents").header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(studentDocumentId));
        mockMvc.perform(get("/api/documents").param("tag", "student")
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
        mockMvc.perform(get("/api/documents").param("keyword", "Week 3")
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(get("/api/documents/{id}", documentId).header("Authorization", bearer(instructor2Token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.uploadedBy").value(instructor.getId()));
        mockMvc.perform(delete("/api/documents/{id}", documentId).header("Authorization", bearer(instructor2Token)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/documents").header("Authorization", bearer(instructor2Token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
        mockMvc.perform(get("/api/documents").header("Authorization", bearer(instructorToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
        mockMvc.perform(get("/api/documents").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));
        mockMvc.perform(get("/api/documents").param("mine", "true")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(get("/api/documents/{id}", documentId).header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/documents/{id}", documentId).header("Authorization", bearer(studentToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/documents/{id}", studentDocumentId).header("Authorization", bearer(student2Token)))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/documents/{id}", studentDocumentId).header("Authorization", bearer(student2Token)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/documents").param("tag", "review")
                        .header("Authorization", bearer(instructorToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
        mockMvc.perform(get("/api/documents").param("tag", "missing-tag")
                        .header("Authorization", bearer(instructorToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(get("/api/documents/{id}/file", documentId)
                        .header("Authorization", bearer(instructorToken)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/documents/{id}", documentId)
                        .header("Authorization", bearer(instructorToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.downloadCount").value(1));
        mockMvc.perform(get("/api/documents/{id}/file", documentId)
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/documents/{id}", documentId)
                        .header("Authorization", bearer(instructorToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.downloadCount").value(2));
        mockMvc.perform(get("/api/documents/{id}/file", studentDocumentId)
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/documents/{id}", studentDocumentId)
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.downloadCount").value(1));

        MvcResult faqResult = mockMvc.perform(post("/api/faqs")
                        .header("Authorization", bearer(instructorToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "question", "How do threads share memory?",
                                "answer", "Threads in the same process share the address space.",
                                "categoryId", category.getId(),
                                "priority", 5))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn();
        long faqId = objectMapper.readTree(faqResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/api/faqs/{id}", faqId)
                        .header("Authorization", bearer(instructor2Token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("question", "Hijacked?", "answer", "No", "priority", 0))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/faqs").param("categoryId", category.getId().toString())
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(patch("/api/faqs/{id}/status", faqId)
                        .header("Authorization", bearer(instructorToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "ARCHIVED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ARCHIVED"));

        mockMvc.perform(get("/api/faqs").param("categoryId", category.getId().toString())
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(delete("/api/categories/{id}", category.getId())
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CATEGORY_IN_USE"));

        mockMvc.perform(delete("/api/documents/{id}", documentId)
                        .header("Authorization", bearer(instructorToken)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/documents").header("Authorization", bearer(instructorToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
        mockMvc.perform(delete("/api/documents/{id}", studentDocumentId)
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/documents").header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    private User createUser(String username, String fullName, UserRole role) {
        User user = new User();
        user.setUsername(username);
        user.setFullName(fullName);
        user.setEmail(username + "@example.edu");
        user.setPasswordHash(passwordEncoder.encode(
                role == UserRole.ADMIN ? "Admin@123" : role == UserRole.INSTRUCTOR ? "Instructor@123" : "Student@123"));
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        return userRepository.save(user);
    }

    private String login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", username, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(body.get("token").asText()).isNotBlank();
        return body.get("token").asText();
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
