CREATE TABLE ubiquitous_term (
    id BIGINT NOT NULL AUTO_INCREMENT,
    subdomain VARCHAR(100) NOT NULL,
    korean VARCHAR(100) NOT NULL,
    english VARCHAR(100) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    created_by VARCHAR(100) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_by VARCHAR(100) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_ubiquitous_term PRIMARY KEY (id),
    CONSTRAINT uk_ubiquitous_term_subdomain_korean UNIQUE (subdomain, korean),
    CONSTRAINT uk_ubiquitous_term_subdomain_english UNIQUE (subdomain, english)
);

CREATE TABLE ubiquitous_term_history (
    history_id BIGINT NOT NULL AUTO_INCREMENT,
    term_id BIGINT NOT NULL,
    revision_type VARCHAR(20) NOT NULL,
    subdomain VARCHAR(100) NOT NULL,
    korean VARCHAR(100) NOT NULL,
    english VARCHAR(100) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    changed_by VARCHAR(100) NOT NULL,
    changed_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_ubiquitous_term_history PRIMARY KEY (history_id)
);

CREATE INDEX idx_ubiquitous_term_subdomain ON ubiquitous_term (subdomain);
CREATE INDEX idx_ubiquitous_term_korean ON ubiquitous_term (korean);
CREATE INDEX idx_ubiquitous_term_english ON ubiquitous_term (english);
CREATE INDEX idx_ubiquitous_term_history_term_id ON ubiquitous_term_history (term_id);
