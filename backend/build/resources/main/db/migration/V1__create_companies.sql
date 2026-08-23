CREATE TABLE companies (
    id UUID PRIMARY KEY,

    name VARCHAR(255) NOT NULL,
    slug VARCHAR(100) NOT NULL,

    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    tenant_code VARCHAR(12) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_companies_slug UNIQUE (slug)

);

CREATE UNIQUE INDEX uq_companies_tenant_code
    ON companies(UPPER(tenant_code));