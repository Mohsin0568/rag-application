package com.systa.rag.controller;

import com.systa.rag.lifecycle.KnowledgeLifecycleService;
import com.systa.rag.lifecycle.model.KnowledgeRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/lifecycle")
@RequiredArgsConstructor
class LifecycleController {

    private final KnowledgeLifecycleService knowledgeLifecycleService;

    @PostMapping("/ingest")
    public ResponseEntity<Object> ingest(@RequestBody KnowledgeRequest request) throws Exception {
        knowledgeLifecycleService.ingest(request);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/delete")
    public ResponseEntity<Object> delete(@RequestBody KnowledgeRequest request) throws Exception {
        knowledgeLifecycleService.delete(request);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/ingest-all")
    public ResponseEntity<Object> ingestAll() throws Exception {
        knowledgeLifecycleService.ingestAll();
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/delete-all")
    public ResponseEntity<Object> deleteAll() {
        knowledgeLifecycleService.deleteAll();
        return ResponseEntity.ok().build();
    }

    // invalid names or empty results are client errors, not server failures
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> badRequest(final IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(e.getMessage());
    }

}
