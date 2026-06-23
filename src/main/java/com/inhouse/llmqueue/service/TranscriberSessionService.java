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
public class TranscriberSessionService {

    private final ModelConfigRepository modelConfigRepository;

    private final AtomicInteger activeTranscriberConnections = new AtomicInteger(0);

    /**
     * Try to allocate a transcriber slot.
     * Increments counter if under the limit, returns true.
     * Returns false without incrementing if at capacity.
     */
    public boolean tryAllocate(String modelName, String sessionId) {
        ModelConfig config = modelConfigRepository.findByModelNameIgnoreCase(modelName)
                .filter(ModelConfig::isActive)
                .orElseThrow(() -> new ModelUnavailableException(modelName));

        int max = config.getMaxWsConnections();
        int current = activeTranscriberConnections.get();

        while (current < max) {
            if (activeTranscriberConnections.compareAndSet(current, current + 1)) {
                log.info("[TRANSCRIBER] Session allocated | session_id={} ({}/{})", sessionId, current + 1, max);
                return true;
            }
            current = activeTranscriberConnections.get();
        }

        log.info("[TRANSCRIBER] Rejected — at capacity | session_id={} ({}/{})", sessionId, current, max);
        return false;
    }

    // Decrement the active connections
    public void release(String sessionId) {
        activeTranscriberConnections.updateAndGet(n -> Math.max(0, n - 1));
        log.info("[TRANSCRIBER] Session released | session_id={}", sessionId);
    }

    // Get the active connections
    public int activeCount() {
        return activeTranscriberConnections.get();
    }
}
