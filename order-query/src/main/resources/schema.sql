CREATE TABLE IF NOT EXISTS read_model (
    kind VARCHAR(40) NOT NULL,
    id VARCHAR(36) NOT NULL,
    payload JSON NOT NULL,
    PRIMARY KEY (kind, id)
);
