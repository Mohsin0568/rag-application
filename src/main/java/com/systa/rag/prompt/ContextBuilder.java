package com.systa.rag.prompt;

import com.systa.rag.chunking.model.Chunk;
import com.systa.rag.prompt.model.PromptContext;
import com.systa.rag.retrieval.model.RetrievalResult;

import java.util.Map;

public class ContextBuilder {

        public PromptContext buildContext(final RetrievalResult retrievalResult){

        int index = 0;
        final StringBuilder sb = new StringBuilder();

        for(Chunk chunk: retrievalResult.chunks()){
            sb.append("Context: ")
                    .append(index++)
                    .append("\n")
                    .append(appendCitation(chunk))
                    .append(chunk.content())
                    .append("\n\n");
        }
        return new PromptContext(sb.toString());
    }

    private String appendCitation( Chunk chunk) {
        // [PDF:HR_Leave_policy.pdf]
        // [DB:faqs#5]
        final StringBuilder sb = new StringBuilder();
        Map<String, Object> metadata = chunk.metadata();
        String source = metadata.get("source").toString();

        switch(source) {
            case "PDF":
            case "WIKI":
                sb.append("[")
                        .append(source)
                        .append(": ").append(metadata.get("fileName"))
                        .append("]\n");
                break;
            case "DB":
                sb.append("[DB: ")
                        .append(metadata.get("table")).append("#")
                        .append(metadata.get("id"))
                        .append("]\n");
                break;
        }
        return sb.toString();
    }
}
