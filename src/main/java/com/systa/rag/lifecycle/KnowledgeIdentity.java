package com.systa.rag.lifecycle;

import com.systa.rag.lifecycle.model.KnowledgeRequest;

public class KnowledgeIdentity {

    static final int MAX_NAME_LENGTH = 255;

    public static String from(final KnowledgeRequest request) {

        if (request.sourceType() == null) {
            throw new IllegalArgumentException("sourceType is required");
        }
        final String name = validateName(request.name());

        return switch (request.sourceType()) {
            case PDF -> "PDF#" + name;
            case WIKI -> "WIKI#" + name;
            case DATABASE -> "DB#" + name;
        };
    }

    /**
     * Rejects names that would be split or mangled by the TAG index (commas are its default
     * separator), that carry control characters (log injection), or that are unbounded.
     */
    static String validateName(final String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name is required");
        }
        if (name.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("name must be at most " + MAX_NAME_LENGTH + " characters");
        }
        for (int i = 0; i < name.length(); i++) {
            final char c = name.charAt(i);
            if (c == ',' || Character.isISOControl(c)) {
                throw new IllegalArgumentException("name contains an unsupported character");
            }
        }
        return name;
    }
}
