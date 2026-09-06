-- GuardCommand - Client Portal V1
--
-- External client identities are intentionally separate from employees.
-- Portal feature permissions are portal-scoped and never reuse internal
-- employee Role/Permission assignments.

INSERT INTO permissions (id, code, name, description, module)
VALUES (
           gen_random_uuid(),
           'client.portal.manage',
           'Manage Client Portal',
           'Manage Client Portal users and shared Client Portal documents.',
           'client'
       )
    ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
         CROSS JOIN permissions p
WHERE r.scope = 'TENANT'
  AND r.name = 'Administrator'
  AND p.code = 'client.portal.manage'
    ON CONFLICT DO NOTHING;

CREATE TABLE client_portal_users (
                                     id UUID PRIMARY KEY,
                                     company_id UUID NOT NULL REFERENCES companies(id),
                                     client_id UUID NOT NULL REFERENCES clients(id) ON DELETE CASCADE,

                                     name VARCHAR(200) NOT NULL,
                                     email VARCHAR(320) NOT NULL,
                                     password_hash VARCHAR(500) NOT NULL,

                                     status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',

                                     created_by_employee_id UUID NOT NULL REFERENCES employees(id),
                                     created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                     updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                     last_login_at TIMESTAMPTZ NULL,

                                     CONSTRAINT chk_client_portal_users_status
                                         CHECK (status IN ('ACTIVE', 'DISABLED'))
);

CREATE UNIQUE INDEX uq_client_portal_users_company_email
    ON client_portal_users(company_id, LOWER(email));

CREATE INDEX idx_client_portal_users_company_client
    ON client_portal_users(company_id, client_id);

CREATE TABLE client_portal_user_permissions (
                                                user_id UUID NOT NULL REFERENCES client_portal_users(id) ON DELETE CASCADE,
                                                permission VARCHAR(60) NOT NULL,

                                                PRIMARY KEY (user_id, permission),

                                                CONSTRAINT chk_client_portal_permission
                                                    CHECK (
                                                        permission IN (
                                                                       'dashboard',
                                                                       'schedule',
                                                                       'live_operations',
                                                                       'dar',
                                                                       'incidents',
                                                                       'patrols',
                                                                       'post_orders',
                                                                       'invoices',
                                                                       'documents'
                                                            )
                                                        )
);

CREATE TABLE client_portal_sessions (
                                        id UUID PRIMARY KEY,
                                        user_id UUID NOT NULL REFERENCES client_portal_users(id) ON DELETE CASCADE,

                                        created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                        expires_at TIMESTAMPTZ NOT NULL,
                                        last_used_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                        revoked_at TIMESTAMPTZ NULL,

                                        ip_address VARCHAR(100) NULL,
                                        user_agent VARCHAR(500) NULL
);

CREATE INDEX idx_client_portal_sessions_user
    ON client_portal_sessions(user_id, expires_at);

CREATE TABLE client_portal_documents (
                                         id UUID PRIMARY KEY,
                                         company_id UUID NOT NULL REFERENCES companies(id),
                                         client_id UUID NOT NULL REFERENCES clients(id) ON DELETE CASCADE,

                                         title VARCHAR(250) NOT NULL,
                                         description TEXT NULL,
                                         category VARCHAR(50) NOT NULL DEFAULT 'OTHER',

                                         original_file_name VARCHAR(255) NOT NULL,
                                         storage_key VARCHAR(700) NOT NULL,
                                         mime_type VARCHAR(100) NOT NULL,
                                         file_size_bytes BIGINT NOT NULL,

                                         active BOOLEAN NOT NULL DEFAULT TRUE,

                                         created_by_employee_id UUID NOT NULL REFERENCES employees(id),
                                         created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                         updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                         CONSTRAINT chk_client_portal_document_category
                                             CHECK (
                                                 category IN (
                                                              'CONTRACT',
                                                              'CERTIFICATE',
                                                              'REPORT',
                                                              'SOP',
                                                              'OTHER'
                                                     )
                                                 ),
                                         CONSTRAINT chk_client_portal_document_size
                                             CHECK (file_size_bytes > 0)
);

CREATE INDEX idx_client_portal_documents_client
    ON client_portal_documents(company_id, client_id, active, created_at DESC);
