/*
 * Post Orders are Location-scoped operational documents.
 *
 * One Location can have multiple logical Post Orders.
 * Each Post Order has an immutable version history and one current version.
 */
CREATE TABLE post_orders (
                             id UUID PRIMARY KEY,
                             company_id UUID NOT NULL REFERENCES companies(id),
                             client_id UUID NOT NULL REFERENCES clients(id),
                             location_id UUID NOT NULL REFERENCES locations(id),

                             title VARCHAR(200) NOT NULL,
                             status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
                             current_version_id UUID NULL,

                             created_by_employee_id UUID NOT NULL REFERENCES employees(id),
                             created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                             updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                             CONSTRAINT chk_post_orders_status
                                 CHECK (status IN ('ACTIVE', 'ARCHIVED'))
);

CREATE INDEX idx_post_orders_company_client
    ON post_orders(company_id, client_id);

CREATE INDEX idx_post_orders_location
    ON post_orders(location_id);

CREATE TABLE post_order_versions (
                                     id UUID PRIMARY KEY,
                                     post_order_id UUID NOT NULL REFERENCES post_orders(id) ON DELETE CASCADE,

                                     version_number INTEGER NOT NULL,

                                     original_file_name VARCHAR(255) NOT NULL,
                                     storage_key VARCHAR(700) NOT NULL,
                                     file_size_bytes BIGINT NOT NULL,
                                     mime_type VARCHAR(100) NOT NULL,

                                     notes VARCHAR(1000) NULL,

                                     created_by_employee_id UUID NOT NULL REFERENCES employees(id),
                                     created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                     published_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                     CONSTRAINT uq_post_order_versions_number
                                         UNIQUE (post_order_id, version_number),

                                     CONSTRAINT uq_post_order_versions_storage_key
                                         UNIQUE (storage_key),

                                     CONSTRAINT chk_post_order_versions_size
                                         CHECK (file_size_bytes > 0)
);

ALTER TABLE post_orders
    ADD CONSTRAINT fk_post_orders_current_version
        FOREIGN KEY (current_version_id)
            REFERENCES post_order_versions(id);

CREATE INDEX idx_post_order_versions_post_order
    ON post_order_versions(post_order_id, version_number DESC);
