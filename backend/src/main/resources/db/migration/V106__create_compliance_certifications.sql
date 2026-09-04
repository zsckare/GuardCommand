-- GuardCommand - Compliance / Certifications

CREATE TABLE compliance_credential_types (
                                             id UUID PRIMARY KEY,
                                             company_id UUID NOT NULL REFERENCES companies(id),
                                             name VARCHAR(150) NOT NULL,
                                             description TEXT NULL,
                                             requires_expiration BOOLEAN NOT NULL DEFAULT TRUE,
                                             warning_days_before_expiration INTEGER NOT NULL DEFAULT 30,
                                             active BOOLEAN NOT NULL DEFAULT TRUE,
                                             created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                             updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                             CONSTRAINT uq_compliance_credential_type_name UNIQUE (company_id, name),
                                             CONSTRAINT chk_compliance_warning_days CHECK (warning_days_before_expiration BETWEEN 0 AND 3650)
);

CREATE TABLE compliance_employee_credentials (
                                                 id UUID PRIMARY KEY,
                                                 company_id UUID NOT NULL REFERENCES companies(id),
                                                 employee_id UUID NOT NULL REFERENCES employees(id),
                                                 credential_type_id UUID NOT NULL REFERENCES compliance_credential_types(id),
                                                 credential_number VARCHAR(150) NULL,
                                                 issued_date DATE NULL,
                                                 expiration_date DATE NULL,
                                                 issuing_authority VARCHAR(250) NULL,
                                                 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
                                                 notes TEXT NULL,
                                                 storage_key VARCHAR(1000) NULL,
                                                 original_file_name VARCHAR(500) NULL,
                                                 content_type VARCHAR(150) NULL,
                                                 created_by_employee_id UUID NOT NULL REFERENCES employees(id),
                                                 created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                                 updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                                 CONSTRAINT chk_compliance_credential_status CHECK (status IN ('ACTIVE','SUSPENDED')),
                                                 CONSTRAINT chk_compliance_credential_dates CHECK (expiration_date IS NULL OR issued_date IS NULL OR expiration_date >= issued_date)
);
CREATE INDEX idx_compliance_employee_credentials_employee ON compliance_employee_credentials(company_id, employee_id);
CREATE INDEX idx_compliance_employee_credentials_expiration ON compliance_employee_credentials(company_id, expiration_date) WHERE expiration_date IS NOT NULL;

CREATE TABLE compliance_assignment_requirements (
                                                    id UUID PRIMARY KEY,
                                                    company_id UUID NOT NULL REFERENCES companies(id),
                                                    credential_type_id UUID NOT NULL REFERENCES compliance_credential_types(id),
                                                    location_id UUID NULL REFERENCES locations(id) ON DELETE CASCADE,
                                                    site_id UUID NULL REFERENCES sites(id) ON DELETE CASCADE,
                                                    requirement_level VARCHAR(20) NOT NULL DEFAULT 'REQUIRED',
                                                    created_by_employee_id UUID NOT NULL REFERENCES employees(id),
                                                    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                                    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                                    CONSTRAINT chk_compliance_requirement_scope CHECK (location_id IS NOT NULL OR site_id IS NOT NULL),
                                                    CONSTRAINT chk_compliance_requirement_level CHECK (requirement_level IN ('REQUIRED','OPTIONAL'))
);
CREATE UNIQUE INDEX uq_compliance_requirement_location
    ON compliance_assignment_requirements(company_id, credential_type_id, location_id)
    WHERE site_id IS NULL AND location_id IS NOT NULL;
CREATE UNIQUE INDEX uq_compliance_requirement_site
    ON compliance_assignment_requirements(company_id, credential_type_id, site_id)
    WHERE site_id IS NOT NULL;

INSERT INTO permissions (id, code, name, description, module) VALUES
                                                                  (gen_random_uuid(), 'compliance.credential.view', 'View Compliance', 'View credential types, employee credentials, requirements and compliance dashboard.', 'compliance'),
                                                                  (gen_random_uuid(), 'compliance.credential.update', 'Manage Compliance', 'Create and update credentials and assignment requirements.', 'compliance')
    ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p
WHERE r.name IN ('TENANT_ADMINISTRATOR', 'Administrator')
  AND p.code IN ('compliance.credential.view','compliance.credential.update')
    ON CONFLICT DO NOTHING;
