package com.inhouse.llmqueue.service;

import com.inhouse.llmqueue.entity.ModelConfig;
import com.inhouse.llmqueue.repository.ModelConfigRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
@RequiredArgsConstructor
public class SynthesizerSessionService {

    private final ModelConfigRepository modelConfigRepository;

    private final AtomicInteger activeSynthesizerConnections = new AtomicInteger(0);

    public boolean tryAllocate(String modelName, String sessionId) {
        ModelConfig config = modelConfigRepository.findByModelNameIgnoreCase(modelName)
                .filter(ModelConfig::isActive)
                .orElseThrow(() -> new ModelUnavailableException(modelName));

        int max = config.getMaxWsConnections();
        int current = activeSynthesizerConnections.get();

        while (current < max) {
            if (activeSynthesizerConnections.compareAndSet(current, current + 1)) {
                log.info("[SYNTHESIZER] Session allocated | session_id={} ({}/{})", sessionId, current + 1, max);
                return true;
            }
            current = activeSynthesizerConnections.get();
        }

        log.info("[SYNTHESIZER] Rejected — at capacity | session_id={} ({}/{})", sessionId, current, max);
        return false;
    }

    public void release(String sessionId) {
        activeSynthesizerConnections.updateAndGet(n -> Math.max(0, n - 1));
        log.info("[SYNTHESIZER] Session released | session_id={}", sessionId);
    }

    public int activeCount() {
        return activeSynthesizerConnections.get();
    }
}
