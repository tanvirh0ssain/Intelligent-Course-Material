package com.courseqa.qa;

import com.courseqa.common.TimeUtil;
import com.courseqa.document.Document;
import com.courseqa.document.DocumentChunk;
import com.courseqa.domain.QuerySourceType;
import com.courseqa.faq.Faq;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "query_log_sources")
@Getter
@Setter
@NoArgsConstructor
public class QueryLogSource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "query_log_id", nullable = false)
    private QueryLog queryLog;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 10)
    private QuerySourceType sourceType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "faq_id")
    private Faq faq;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_id")
    private Document document;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chunk_id")
    private DocumentChunk chunk;

    @Column(name = "faq_id", insertable = false, updatable = false)
    private Long faqId;

    @Column(name = "document_id", insertable = false, updatable = false)
    private Long documentId;

    @Column(name = "chunk_id", insertable = false, updatable = false)
    private Long chunkId;

    @Column(name = "title_snapshot", nullable = false, length = 255)
    private String titleSnapshot;

    @Column(name = "locator_snapshot", length = 100)
    private String locatorSnapshot;

    @Column(name = "snippet_snapshot", length = 1000)
    private String snippetSnapshot;

    @Column(name = "rank_no", nullable = false)
    private int rankNo;

    @Column(nullable = false, precision = 10, scale = 4)
    private BigDecimal score = BigDecimal.ZERO;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void prePersist() {
        if (createdAt == null) {
            createdAt = TimeUtil.nowUtc();
        }
    }
}
