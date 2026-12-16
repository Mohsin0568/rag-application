package com.systa.rag.lifecycle;

import com.systa.rag.lifecycle.model.KnowledgeRequest;
import com.systa.rag.lifecycle.model.SourceType;

public class KnowledgeIdentity {

    public static String from(final KnowledgeRequest request) {

        if (request.sourceType() == SourceType.PDF) {
            return "PDF#" + request.name();
        }

        if (request.sourceType() == SourceType.WIKI) {
            return "WIKI#" + request.name();
        }

        if (request.sourceType() == SourceType.DATABASE) {
            return "DB#" + request.name();
        }

        return "";
    }
}
