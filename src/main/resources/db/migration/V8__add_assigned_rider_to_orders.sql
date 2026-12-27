ALTER TABLE orders
    ADD COLUMN assigned_rider_profile_id BIGINT NULL;

ALTER TABLE orders
    ADD CONSTRAINT fk_orders_assigned_rider
        FOREIGN KEY (assigned_rider_profile_id)
            REFERENCES rider_profiles(id);