package com.inhouse.llmqueue.controller;

import com.inhouse.llmqueue.entity.ModelConfig;
import com.inhouse.llmqueue.repository.ModelConfigRepository;
import com.inhouse.llmqueue.service.SynthesizerSessionService;
import com.inhouse.llmqueue.service.TranscriberSessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
@Tag(name = "Admin - Socket", description = "Configure and monitor WebSocket-based models (LIT transcriber, FlowTTS synthesizer)")
public class AdminSocketController {

    private final ModelConfigRepository modelConfigRepository;
    private final TranscriberSessionService transcriberSessionService;
    private final SynthesizerSessionService synthesizerSessionService;

    @Operation(summary = "Create or update a socket model config (LIT, FlowTTS, etc.)")
    @RequestBody(
        required = true,
        content = @Content(
            mediaType = "application/json",
            examples = @ExampleObject(value = """
                {
                    "model": "LIT",
                    "max_ws_connections": 50,
                    "active": true
                }
                """)
        )
    )
    @PutMapping("/socket")
    public ResponseEntity<ModelConfig> upsertSocketModel(
            @org.springframework.web.bind.annotation.RequestBody Map<String, Object> body) {

        Object modelNameRaw = body.get("model");
        if (modelNameRaw == null || modelNameRaw.toString().isBlank()) {
            throw new IllegalArgumentException("'model' field is required");
        }
        String modelName = modelNameRaw.toString().trim();

        if (!body.containsKey("max_ws_connections")) {
            throw new IllegalArgumentException("'max_ws_connections' is required for socket models");
        }

        int maxWs = ((Number) body.get("max_ws_connections")).intValue();
        if (maxWs <= 0) throw new IllegalArgumentException("max_ws_connections must be > 0");

        ModelConfig config = modelConfigRepository.findByModelNameIgnoreCase(modelName)
                .orElseGet(() -> {
                    ModelConfig c = new ModelConfig();
                    c.setModelName(modelName);
                    return c;
                });

        config.setMaxWsConnections(maxWs);

        if (body.containsKey("active")) {
            config.setActive((Boolean) body.get("active"));
        } else {
            config.setActive(true);
        }

        return ResponseEntity.ok(modelConfigRepository.save(config));
    }

    @GetMapping("/socket/stats")
    public Map<String, Object> socketStats() {
        List<ModelConfig> models = modelConfigRepository.findAll();
        Map<String, Integer> transcriberCounts = transcriberSessionService.activeCountByModel();
        Map<String, Integer> synthesizerCounts = synthesizerSessionService.activeCountByModel();
        Map<String, Object> result = new HashMap<>();
        for (ModelConfig m : models) {
            if (m.getRpmLimit() != null) continue; // skip LLM models
            Map<String, Object> stat = new HashMap<>();
            stat.put("max_ws_connections", m.getMaxWsConnections());
            stat.put("is_active", m.isActive());
            String name = m.getModelName().trim().toLowerCase();
            int active = transcriberCounts.getOrDefault(name, synthesizerCounts.getOrDefault(name, 0));
            stat.put("active_connections", active);
            result.put(m.getModelName(), stat);
        }
        return result;
    }
}
