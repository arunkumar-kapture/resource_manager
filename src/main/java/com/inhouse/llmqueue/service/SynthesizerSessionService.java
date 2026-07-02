package com.inhouse.llmqueue.service;

import com.inhouse.llmqueue.entity.ModelConfig;
import com.inhouse.llmqueue.repository.ModelConfigRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
@RequiredArgsConstructor
public class SynthesizerSessionService {

    private final ModelConfigRepository modelConfigRepository;

    // modelName (lowercase) -> active connection count
    private final ConcurrentHashMap<String, AtomicInteger> counters = new ConcurrentHashMap<>();
    // sessionId -> modelName (lowercase), for decrement on disconnect
    private final ConcurrentHashMap<String, String> sessionModel = new ConcurrentHashMap<>();

    public boolean tryAllocate(String modelName, String sessionId) {
        ModelConfig config = modelConfigRepository.findByModelNameIgnoreCase(modelName)
                .filter(ModelConfig::isActive)
                .orElseThrow(() -> new ModelUnavailableException(modelName));

        String key = config.getModelName().toLowerCase();
        int max = config.getMaxWsConnections();
        AtomicInteger counter = counters.computeIfAbsent(key, k -> new AtomicInteger(0));

        int current = counter.get();
        while (current < max) {
            if (counter.compareAndSet(current, current + 1)) {
                sessionModel.put(sessionId, key);
                log.info("[SYNTHESIZER] Session allocated | session_id={} model={} ({}/{})", sessionId, key, current + 1, max);
                return true;
            }
            current = counter.get();
        }

        log.info("[SYNTHESIZER] Rejected — at capacity | session_id={} model={} ({}/{})", sessionId, key, current, max);
        return false;
    }

    public void release(String sessionId) {
        String key = sessionModel.remove(sessionId);
        if (key == null) {
            log.warn("[SYNTHESIZER] Session not found for release | session_id={}", sessionId);
            return;
        }
        AtomicInteger counter = counters.get(key);
        if (counter != null) {
            counter.updateAndGet(n -> Math.max(0, n - 1));
        }
        log.info("[SYNTHESIZER] Session released | session_id={} model={}", sessionId, key);
    }

    public Map<String, Integer> activeCountByModel() {
        Map<String, Integer> snapshot = new ConcurrentHashMap<>();
        counters.forEach((model, counter) -> snapshot.put(model, counter.get()));
        return snapshot;
    }
}
