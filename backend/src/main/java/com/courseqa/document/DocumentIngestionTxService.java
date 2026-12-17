package com.courseqa.document;

import com.courseqa.common.ApiException;
import com.courseqa.domain.DocumentStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DocumentIngestionTxService {

    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository chunkRepository;

    @Transactional
    public void completeProcessing(Long documentId, ChunkingService.ChunkingResult result) {
        Document document = find(documentId);
        chunkRepository.deleteByDocumentId(documentId);

        List<DocumentChunk> chunks = new ArrayList<>();
        for (ChunkingService.ChunkDraft draft : result.chunks()) {
            DocumentChunk chunk = new DocumentChunk();
            chunk.setDocument(document);
            chunk.setChunkIndex(draft.index());
            chunk.setPageNumber(draft.pageNumber());
            chunk.setStartOffset(draft.startOffset());
            chunk.setEndOffset(draft.endOffset());
            chunk.setCharCount(draft.charCount());
            chunk.setChunkText(draft.text());
            chunks.add(chunk);
        }
        chunkRepository.saveAll(chunks);

        document.setExtractedText(result.fullText());
        document.setChunkCount(chunks.size());
        document.setStatus(DocumentStatus.READY);
        document.setErrorMessage(null);
        documentRepository.save(document);
    }

    @Transactional
    public void markFailed(Long documentId, String errorMessage) {
        Document document = find(documentId);
        chunkRepository.deleteByDocumentId(documentId);
        document.setExtractedText(null);
        document.setChunkCount(0);
        document.setStatus(DocumentStatus.FAILED);
        document.setErrorMessage(truncate(errorMessage, 1000));
        documentRepository.save(document);
    }

    private Document find(Long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Document not found."));
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
