-- Batch capacity now uses a straight rpm_limit comparison (requests served in
-- the last 60s vs rpm_limit) instead of a free-ratio threshold. Drop the column.
ALTER TABLE model_configs DROP COLUMN batch_threshold_pct;

-- Table refactor: reset all stored data.
TRUNCATE TABLE audit_log, queue_requests, model_configs;
