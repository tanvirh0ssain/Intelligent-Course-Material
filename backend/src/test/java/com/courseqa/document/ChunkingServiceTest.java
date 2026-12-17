package com.courseqa.document;

import com.courseqa.config.AppProperties;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ChunkingServiceTest {

    private ChunkingService service(int maxChunks) {
        AppProperties properties = new AppProperties();
        properties.getStorage().setMaxChunks(maxChunks);
        return new ChunkingService(properties);
    }

    @Test
    void shortTextProducesOneChunkWithOffsets() {
        ChunkingService.ChunkingResult result = service(100).chunk(
                List.of(new TextSection(null, "  A short course note about threads.  ")));

        assertThat(result.chunks()).hasSize(1);
        ChunkingService.ChunkDraft chunk = result.chunks().get(0);
        assertThat(chunk.text()).isEqualTo("A short course note about threads.");
        assertThat(chunk.startOffset()).isZero();
        assertThat(chunk.endOffset()).isEqualTo(chunk.text().length());
        assertThat(chunk.charCount()).isEqualTo(chunk.text().length());
        assertThat(chunk.pageNumber()).isNull();
    }

    @Test
    void longTextSplitsIntoBoundedOverlappingChunks() {
        String sentence = "Operating systems schedule processes and threads while protecting shared data. ";
        String text = sentence.repeat(70);
        ChunkingService.ChunkingResult result = service(1000).chunk(List.of(new TextSection(null, text)));

        assertThat(result.chunks().size()).isGreaterThan(1);
        int previousIndex = -1;
        for (ChunkingService.ChunkDraft chunk : result.chunks()) {
            assertThat(chunk.index()).isEqualTo(previousIndex + 1);
            previousIndex = chunk.index();
            assertThat(chunk.charCount()).isEqualTo(chunk.text().length());
            assertThat(chunk.charCount()).isLessThanOrEqualTo(1500);
            assertThat(result.fullText().substring(chunk.startOffset(), chunk.endOffset())).isEqualTo(chunk.text());
        }
        assertThat(result.chunks().size()).isLessThan(result.fullText().length() / 500 + 2);
    }

    @Test
    void pageNumbersArePreservedForPdfSections() {
        String pageOne = "Page one discusses processes and threads. ".repeat(30);
        String pageTwo = "Page two covers scheduling and deadlock. ".repeat(80);
        ChunkingService.ChunkingResult result = service(100).chunk(List.of(
                new TextSection(1, pageOne),
                new TextSection(2, pageTwo)
        ));

        assertThat(result.chunks().size()).isGreaterThan(1);
        assertThat(result.chunks().stream().map(ChunkingService.ChunkDraft::pageNumber).distinct().toList())
                .contains(1, 2);
        assertThat(result.chunks().stream().filter(chunk -> chunk.pageNumber() != null).count())
                .isEqualTo(result.chunks().size());
    }

    @Test
    void blankSectionsProduceNoChunks() {
        ChunkingService.ChunkingResult result = service(100).chunk(List.of(new TextSection(1, "   \n\t ")));
        assertThat(result.chunks()).isEmpty();
        assertThat(result.fullText()).isEmpty();
    }

    @Test
    void tooManyChunksFailsClearly() {
        String text = "Word ".repeat(2000);
        assertThatThrownBy(() -> service(1).chunk(List.of(new TextSection(null, text))))
                .isInstanceOf(DocumentProcessingException.class)
                .hasMessageContaining("too large");
    }
}
