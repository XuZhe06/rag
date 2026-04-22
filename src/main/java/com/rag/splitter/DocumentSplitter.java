package com.rag.splitter;

import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Component
public class DocumentSplitter {

    @Value("${rag.chunk.size:500}")
    int chunkSize;

    @Value("${rag.chunk.overlap:50}")
    int overlap;

    public List<Chunk> split(String content) {
        if (content == null || content.isEmpty()) {
            return Collections.emptyList();
        }

        List<Chunk> chunks = new ArrayList<>();
        int step = chunkSize - overlap;
        int index = 0;

        for (int start = 0; start < content.length(); start += step) {
            int end = Math.min(start + chunkSize, content.length());
            chunks.add(new Chunk(content.substring(start, end), index++));
            if (end == content.length()) {
                break;
            }
        }

        return chunks;
    }

    @Data
    public static class Chunk {
        private final String content;
        private final int index;

        public Chunk(String content, int index) {
            this.content = content;
            this.index = index;
        }
    }
}
