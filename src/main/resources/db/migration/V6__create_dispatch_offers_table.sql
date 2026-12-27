CREATE TABLE dispatch_offers (
                                 id BIGINT PRIMARY KEY AUTO_INCREMENT,

                                 order_id BIGINT NOT NULL,

                                 rider_profile_id BIGINT NOT NULL,

                                 status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

                                 expires_at TIMESTAMP NOT NULL,

                                 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                 responded_at TIMESTAMP NULL,

                                 CONSTRAINT fk_dispatch_offer_order
                                     FOREIGN KEY (order_id) REFERENCES orders(id),

                                 CONSTRAINT fk_dispatch_offer_rider
                                     FOREIGN KEY (rider_profile_id) REFERENCES rider_profiles(id),

                                 CONSTRAINT chk_dispatch_offer_status
                                     CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED', 'EXPIRED')),

                                 INDEX idx_dispatch_offer_order (order_id),

                                 INDEX idx_dispatch_offer_rider_status (rider_profile_id, status),

                                 INDEX idx_dispatch_offer_expiry (status, expires_at)
);