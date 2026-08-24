ALTER TABLE roles
    ADD COLUMN scope VARCHAR(30) NOT NULL DEFAULT 'TENANT';

ALTER TABLE roles
    ALTER COLUMN company_id DROP NOT NULL;

ALTER TABLE roles
    ADD CONSTRAINT chk_roles_scope_company
        CHECK (
            (scope = 'TENANT' AND company_id IS NOT NULL)
                OR
            (scope = 'PLATFORM' AND company_id IS NULL)
            );

CREATE UNIQUE INDEX uq_roles_platform_name
    ON roles(name)
    WHERE scope = 'PLATFORM';