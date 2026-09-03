CREATE TABLE additional_items (
                                  id UUID PRIMARY KEY,
                                  company_id UUID NOT NULL REFERENCES companies(id),
                                  name VARCHAR(150) NOT NULL,
                                  description VARCHAR(500),
                                  created_at TIMESTAMPTZ NOT NULL,
                                  updated_at TIMESTAMPTZ NOT NULL,
                                  CONSTRAINT uq_additional_items_company_name UNIQUE (company_id, name)
);

CREATE TABLE contract_additional_items (
                                           id UUID PRIMARY KEY,
                                           company_id UUID NOT NULL REFERENCES companies(id),
                                           contract_version_id UUID NOT NULL REFERENCES contract_versions(id) ON DELETE CASCADE,
                                           additional_item_id UUID NOT NULL REFERENCES additional_items(id),
                                           item_name VARCHAR(150) NOT NULL,
                                           item_description VARCHAR(500),
                                           quantity INTEGER NOT NULL,
                                           unit_price NUMERIC(12, 2) NOT NULL,
                                           created_at TIMESTAMPTZ NOT NULL,
                                           updated_at TIMESTAMPTZ NOT NULL,
                                           CONSTRAINT chk_contract_additional_items_quantity CHECK (quantity > 0),
                                           CONSTRAINT chk_contract_additional_items_unit_price CHECK (unit_price >= 0),
                                           CONSTRAINT uq_contract_additional_items_version_item UNIQUE (contract_version_id, additional_item_id)
);

CREATE INDEX idx_additional_items_company_id ON additional_items(company_id);
CREATE INDEX idx_contract_additional_items_company_id ON contract_additional_items(company_id);
CREATE INDEX idx_contract_additional_items_version_id ON contract_additional_items(contract_version_id);

INSERT INTO permissions (id, code, name, description, module)
VALUES
    (gen_random_uuid(), 'additionalitem.view', 'View Additional Items', 'Allows viewing the Additional Items catalog.', 'additionalitem'),
    (gen_random_uuid(), 'additionalitem.create', 'Create Additional Items', 'Allows creating Additional Items catalog entries.', 'additionalitem'),
    (gen_random_uuid(), 'additionalitem.update', 'Update Additional Items', 'Allows editing Additional Items catalog entries.', 'additionalitem')
    ON CONFLICT DO NOTHING;

-- Catalog maintenance is administrative.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
         CROSS JOIN permissions p
WHERE r.name IN ('TENANT_ADMINISTRATOR', 'Administrator')
  AND p.code IN ('additionalitem.view', 'additionalitem.create', 'additionalitem.update')
    ON CONFLICT DO NOTHING;

-- Roles that can work with contracts also need read access to the catalog
-- so they can select Additional Items while creating/editing a contract.
INSERT INTO role_permissions (role_id, permission_id)
SELECT DISTINCT rp.role_id, catalog_permission.id
FROM role_permissions rp
         JOIN permissions contract_permission ON contract_permission.id = rp.permission_id
         CROSS JOIN permissions catalog_permission
WHERE contract_permission.code IN ('contract.view', 'contract.create', 'contract.update')
  AND catalog_permission.code = 'additionalitem.view'
    ON CONFLICT DO NOTHING;
