CREATE TABLE payment_events (
                                id BIGINT NOT NULL AUTO_INCREMENT,
                                event_id VARCHAR(255) NOT NULL,
                                order_id BIGINT NOT NULL,
                                status VARCHAR(50) NOT NULL,
                                received_at DATETIME(6) NOT NULL,

                                PRIMARY KEY (id),
                                CONSTRAINT uk_payment_event_id UNIQUE (event_id)
);