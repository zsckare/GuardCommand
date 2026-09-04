-- GuardCommand - Billing logo file storage metadata and immutable invoice snapshots

ALTER TABLE company_billing_settings
    ADD COLUMN logo_storage_key VARCHAR(1000) NULL,
    ADD COLUMN logo_file_name VARCHAR(255) NULL,
    ADD COLUMN logo_mime_type VARCHAR(100) NULL,
    ADD COLUMN logo_file_size_bytes BIGINT NULL;

ALTER TABLE invoices
    ADD COLUMN seller_logo_storage_key VARCHAR(1000) NULL,
    ADD COLUMN seller_logo_file_name VARCHAR(255) NULL,
    ADD COLUMN seller_logo_mime_type VARCHAR(100) NULL;

-- logo_url / seller_logo_url are intentionally retained for backwards
-- compatibility with installations that already applied V100. New uploads use
-- immutable storage keys instead of external URLs.
