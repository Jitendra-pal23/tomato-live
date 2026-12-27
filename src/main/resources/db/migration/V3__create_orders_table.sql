
CREATE TABLE orders (
                        id BIGINT PRIMARY KEY AUTO_INCREMENT,

                        customer_id BIGINT NOT NULL,
                        restaurant_id BIGINT NOT NULL,

                        total DECIMAL(10,2) NOT NULL,

                        status VARCHAR(30) NOT NULL,

                        created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

                        CONSTRAINT fk_orders_customer
                            FOREIGN KEY (customer_id) REFERENCES users(id),

                        CONSTRAINT fk_orders_restaurant
                            FOREIGN KEY (restaurant_id) REFERENCES users(id),

                        INDEX idx_orders_customer_id (customer_id),
                        INDEX idx_orders_restaurant_id (restaurant_id),
                        INDEX idx_orders_status (status)
);
