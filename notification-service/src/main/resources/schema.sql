CREATE TABLE IF NOT EXISTS notifications (
    event_id VARCHAR(36) PRIMARY KEY,
    subject VARCHAR(255) NOT NULL,
    reference VARCHAR(36) NOT NULL,
    status VARCHAR(10) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX IF NOT EXISTS inbox ON notifications(subject, occurred_at);
