package com.inhouse.llmqueue.controller;

import com.inhouse.llmqueue.service.SynthesizerSessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@Tag(name = "Synthesizer")
public class SynthesizerController {

    private final SynthesizerSessionService synthesizerSessionService;

    @Operation(summary = "Request a synthesizer slot — increments counter if capacity available")
    @RequestBody(
        required = true,
        content = @Content(
            mediaType = "application/json",
            examples = @ExampleObject(value = """
                {
                    "model": "FlowTTS",
                    "session_id": "conv-uuid-1234",
                    "resource_request": true
                }
                """)
        )
    )
    @PostMapping("/synthesizer/v1/connect")
    public ResponseEntity<Map<String, Object>> connect(
            @org.springframework.web.bind.annotation.RequestBody Map<String, Object> payload) {

        Object modelRaw = payload.get("model");
        if (modelRaw == null || modelRaw.toString().isBlank()) {
            throw new IllegalArgumentException("'model' field is required");
        }
        String modelName = modelRaw.toString().trim();

        Object sessionRaw = payload.get("session_id");
        if (sessionRaw == null || sessionRaw.toString().isBlank()) {
            throw new IllegalArgumentException("'session_id' field is required");
        }
        String sessionId = sessionRaw.toString().trim();

        if (!Boolean.TRUE.equals(payload.get("resource_request"))) {
            throw new IllegalArgumentException("'resource_request: true' is required");
        }

        Map<String, Object> response = new HashMap<>();
        boolean allocated = synthesizerSessionService.tryAllocate(modelName, sessionId);
        if (allocated) {
            response.put("resource_allocated", true);
        } else {
            response.put("resource_allocated", false);
            response.put("reason", "no_resource_found");
        }
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Release a synthesizer slot — call this when the WebSocket connection closes")
    @PostMapping("/synthesizer/v1/disconnect")
    public ResponseEntity<Void> disconnect(@RequestParam("session_id") String sessionId) {
        synthesizerSessionService.release(sessionId.trim());
        return ResponseEntity.noContent().build();
    }
}
