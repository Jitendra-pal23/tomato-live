CREATE TABLE rider_profiles (
                                id BIGINT PRIMARY KEY AUTO_INCREMENT,

                                user_id BIGINT NOT NULL UNIQUE,

                                vehicle_type VARCHAR(30) NOT NULL,

                                vehicle_number VARCHAR(30) NOT NULL UNIQUE,

                                max_capacity INT NOT NULL DEFAULT 2,

                                current_orders INT NOT NULL DEFAULT 0,

                                available BOOLEAN NOT NULL DEFAULT TRUE,

                                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                CONSTRAINT fk_rider_profiles_user
                                    FOREIGN KEY (user_id) REFERENCES users(id),

                                CONSTRAINT chk_rider_max_capacity
                                    CHECK (max_capacity > 0),

                                CONSTRAINT chk_rider_current_orders
                                    CHECK (current_orders >= 0 AND current_orders <= max_capacity),

                                INDEX idx_rider_profiles_available (available)
);