-- GuardCommand - Billing / Invoicing Site scope
--
-- V95 established the invoice persistence core. GuardCommand distinguishes
-- Location and Site, and a Shift can point to both. SINGLE_SITE invoice
-- generation therefore needs an immutable Site snapshot inside the invoice.
--
-- This migration also prepares Contract Additional Items to be scoped to a Site
-- so the same catalog item can be billed independently at different Sites.

-- =============================================================================
-- 1. Invoice Location/Site snapshot
-- =============================================================================

ALTER TABLE invoice_locations
    ADD COLUMN site_id UUID NULL,
    ADD COLUMN site_name VARCHAR(200) NULL;

ALTER TABLE invoice_locations
    ADD CONSTRAINT fk_invoice_locations_site
        FOREIGN KEY (site_id)
            REFERENCES sites(id);

-- V95 allowed only one Location row per invoice. A Location can contain
-- multiple Sites, so COMBINED invoices must allow one row per Site.
ALTER TABLE invoice_locations
DROP CONSTRAINT uq_invoice_locations_invoice_location;

-- Normal case: one block per Site in an invoice.
CREATE UNIQUE INDEX uq_invoice_locations_invoice_site
    ON invoice_locations(invoice_id, site_id)
    WHERE site_id IS NOT NULL;

-- Defensive fallback for legacy/no-site shifts. At most one location-level
-- block is allowed for the same Location in the same invoice.
CREATE UNIQUE INDEX uq_invoice_locations_invoice_location_without_site
    ON invoice_locations(invoice_id, location_id)
    WHERE site_id IS NULL;

CREATE INDEX idx_invoice_locations_site
    ON invoice_locations(site_id)
    WHERE site_id IS NOT NULL;


-- =============================================================================
-- 2. Contract Additional Items Site scope
-- =============================================================================

ALTER TABLE contract_additional_items
    ADD COLUMN site_id UUID NULL;

ALTER TABLE contract_additional_items
    ADD CONSTRAINT fk_contract_additional_items_site
        FOREIGN KEY (site_id)
            REFERENCES sites(id);

-- The old constraint prevented using the same Additional Item at two Sites in
-- the same Contract Version.
ALTER TABLE contract_additional_items
DROP CONSTRAINT uq_contract_additional_items_version_item;

-- Site-scoped items can repeat across Sites, but not twice inside the same Site.
CREATE UNIQUE INDEX uq_contract_additional_items_version_site_item
    ON contract_additional_items(
                                 contract_version_id,
                                 site_id,
                                 additional_item_id
        )
    WHERE site_id IS NOT NULL;

-- Existing rows remain valid as unscoped/legacy items until the Contract UI is
-- updated. Only one unscoped instance of a catalog item is allowed per version.
CREATE UNIQUE INDEX uq_contract_additional_items_version_unscoped_item
    ON contract_additional_items(
                                 contract_version_id,
                                 additional_item_id
        )
    WHERE site_id IS NULL;

CREATE INDEX idx_contract_additional_items_site
    ON contract_additional_items(site_id)
    WHERE site_id IS NOT NULL;
