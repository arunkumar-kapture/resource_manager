-- LIT transcriber and future non-LLM models only need model_name, max_ws_connections, is_active.
-- Make LLM-specific columns nullable so they can be omitted for non-LLM models.
ALTER TABLE model_configs ALTER COLUMN rpm_limit DROP NOT NULL;
ALTER TABLE model_configs ALTER COLUMN batch_threshold_pct DROP NOT NULL;
ALTER TABLE model_configs ALTER COLUMN max_concurrent_requests DROP NOT NULL;
ALTER TABLE model_configs ALTER COLUMN p95_threshold_seconds DROP NOT NULL;
ALTER TABLE model_configs ALTER COLUMN load_score_threshold DROP NOT NULL;
