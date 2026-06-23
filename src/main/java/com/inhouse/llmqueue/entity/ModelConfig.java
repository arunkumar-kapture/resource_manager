package com.inhouse.llmqueue.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.List;

@Entity
@Table(name = "model_configs")
@Getter
@Setter
public class ModelConfig {

    @Id
    @Column(name = "model_name")
    private String modelName;

    /** LLM models only — null for non-LLM models like LIT. */
    @Column(name = "rpm_limit")
    private Integer rpmLimit;

    /** LLM models only — null for non-LLM models like LIT. */
    @Column(name = "batch_threshold_pct")
    private Double batchThresholdPct;

    /** LLM models only — null for non-LLM models like LIT. */
    @Column(name = "max_concurrent_requests")
    private Integer maxConcurrentRequests;

    /** LLM models only — TTFT P95 danger threshold in seconds. */
    @Column(name = "p95_threshold_seconds")
    private Double p95ThresholdSeconds;

    /** LLM models only — weighted load score threshold. */
    @Column(name = "load_score_threshold")
    private Double loadScoreThreshold;

    /** Transcriber/WS models only — max concurrent WebSocket connections. */
    @Column(name = "max_ws_connections", nullable = false)
    private int maxWsConnections;

    /** LLM models only — Prometheus /metrics URLs for all vLLM instances. */
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "metrics_urls", columnDefinition = "TEXT[]")
    private List<String> metricsUrls;

    @Column(name = "is_active", nullable = false)
    private boolean isActive;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
