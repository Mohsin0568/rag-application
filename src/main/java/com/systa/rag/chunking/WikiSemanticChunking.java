package com.systa.rag.chunking;

import com.systa.rag.chunking.model.Chunk;
import com.systa.rag.ingestion.model.IngestedDocument;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class WikiSemanticChunking {

    public List<Chunk> chunks(final IngestedDocument ingestedDocument){

        final List<Chunk> chunks = new ArrayList<>();
        final String content = ingestedDocument.content();

        final String[] sectionContents = content.split("\n(?=#+\\s)");
        int chunkIndex = 0;

        for(String section: sectionContents){

            final String trimmedSection = section.trim();
            if(trimmedSection.isEmpty()){
                continue;
            }

            log.info("Chunk at index {} is ", chunkIndex);
            log.info(trimmedSection);

            final Map<String, Object> metadata = new HashMap<>(ingestedDocument.metaData());
            metadata.put("index", chunkIndex);

            chunks.add(new Chunk(
                    ingestedDocument.source(),
                    trimmedSection,
                    metadata,
                    chunkIndex
            ));

            chunkIndex += 1;
        }
        return chunks;
    }
}
