package com.rag.splitter;

import com.rag.splitter.DocumentSplitter.Chunk;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DocumentSplitterTest {

    private DocumentSplitter splitter;

    @BeforeEach
    void setUp() {
        splitter = new DocumentSplitter();
        splitter.chunkSize = 500;
        splitter.overlap = 50;
    }

    @Test
    void split_nullInput_returnsEmptyList() {
        assertTrue(splitter.split(null).isEmpty());
    }

    @Test
    void split_emptyInput_returnsEmptyList() {
        assertTrue(splitter.split("").isEmpty());
    }

    @Test
    void split_textShorterThanChunkSize_returnsSingleChunk() {
        String text = "这是一段很短的文本";
        List<Chunk> chunks = splitter.split(text);

        assertEquals(1, chunks.size());
        assertEquals(text, chunks.get(0).getContent());
        assertEquals(0, chunks.get(0).getIndex());
    }

    @Test
    void split_textExactlyChunkSize_returnsSingleChunk() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 500; i++) {
            sb.append("A");
        }
        String text = sb.toString();
        List<Chunk> chunks = splitter.split(text);

        assertEquals(1, chunks.size());
        assertEquals(500, chunks.get(0).getContent().length());
    }

    @Test
    void split_1000CharText_returnsThreeChunks() {
        // 500 chars first, then step=450, so:
        // chunk1: [0,500), chunk2: [450,950), chunk3: [900,1000)
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 1000; i++) {
            sb.append((char) ('A' + (i % 26)));
        }
        String text = sb.toString();
        List<Chunk> chunks = splitter.split(text);

        assertEquals(3, chunks.size());
        assertEquals(500, chunks.get(0).getContent().length());
        assertEquals(500, chunks.get(1).getContent().length());
        assertEquals(100, chunks.get(2).getContent().length());
    }

    @Test
    void split_overlapContentIsCorrect() {
        String text = "0123456789";
        splitter.chunkSize = 5;
        splitter.overlap = 2;

        List<Chunk> chunks = splitter.split(text);

        // [0,5)=[01234], step=3, [3,8)=[34567], step=3, [6,10)=[6789]
        assertEquals(3, chunks.size());
        assertEquals("01234", chunks.get(0).getContent());
        assertEquals("34567", chunks.get(1).getContent());
        assertEquals("6789", chunks.get(2).getContent());

        // Verify overlap: chunk1 ends with "34", chunk2 starts with "34"
        String end1 = chunks.get(0).getContent().substring(3);
        String start2 = chunks.get(1).getContent().substring(0, 2);
        assertEquals(end1, start2);
    }

    @Test
    void split_chineseText_handlesCorrectly() {
        String text = "这是一个中文测试文本。用于验证文档切片器能够正确处理中文字符。中文字符每个字算一个字符，"
                + "切片器应该按照字符数进行分割，而不是按字节数。继续添加更多文本以达到超过五百个字符的长度要求，"
                + "这样才能测试多chunk分割是否正确。这里是补充的文本内容，确保总长度足够。"
                + "再添加一些重复内容来增加长度，测试分割效果。继续添加文本直到超过五百字符。"
                + "最后的补充文本。";

        List<Chunk> chunks = splitter.split(text);

        assertFalse(chunks.isEmpty());
        // Verify all chunks are non-empty
        for (Chunk chunk : chunks) {
            assertFalse(chunk.getContent().isEmpty());
        }
        // Verify indices are sequential
        for (int i = 0; i < chunks.size(); i++) {
            assertEquals(i, chunks.get(i).getIndex());
        }
    }

    @Test
    void split_chunkIndexesAreSequential() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 2000; i++) {
            sb.append("A");
        }
        List<Chunk> chunks = splitter.split(sb.toString());

        for (int i = 0; i < chunks.size(); i++) {
            assertEquals(i, chunks.get(i).getIndex());
        }
    }
}
