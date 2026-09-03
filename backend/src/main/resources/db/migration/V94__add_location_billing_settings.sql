ALTER TABLE locations
    ADD COLUMN purchase_order_number VARCHAR(100),
    ADD COLUMN sales_tax_rate NUMERIC(7, 4) NOT NULL DEFAULT 0.0000;

ALTER TABLE locations
    ADD CONSTRAINT chk_locations_sales_tax_rate
        CHECK (
            sales_tax_rate >= 0
                AND sales_tax_rate <= 100
            );