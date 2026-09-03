-- GuardCommand - Contract Additional Items Location scope
--
-- Additional Items are configured at the Location level and inherited by the
-- Sites that belong to that Location. V96 temporarily introduced site_id; this
-- migration corrects that model before invoice generation is implemented.

-- Remove the temporary Site scope introduced by V96.
DROP INDEX IF EXISTS uq_contract_additional_items_version_site_item;
DROP INDEX IF EXISTS uq_contract_additional_items_version_unscoped_item;
DROP INDEX IF EXISTS idx_contract_additional_items_site;

ALTER TABLE contract_additional_items
DROP CONSTRAINT IF EXISTS fk_contract_additional_items_site;

ALTER TABLE contract_additional_items
DROP COLUMN IF EXISTS site_id;

-- Add the correct Location scope. These fields remain nullable at the database
-- level so contract versions created before V97 can still be loaded. All new
-- writes through the application require a Location.
ALTER TABLE contract_additional_items
    ADD COLUMN location_id UUID NULL,
    ADD COLUMN location_name VARCHAR(200) NULL;

ALTER TABLE contract_additional_items
    ADD CONSTRAINT fk_contract_additional_items_location
        FOREIGN KEY (location_id)
            REFERENCES locations(id);

-- A catalog item can be configured once per Location in the same Contract
-- Version, and the same catalog item can be reused at another Location.
CREATE UNIQUE INDEX uq_contract_additional_items_version_location_item
    ON contract_additional_items(
                                 contract_version_id,
                                 location_id,
                                 additional_item_id
        )
    WHERE location_id IS NOT NULL;

-- Preserve uniqueness for legacy rows that have not yet been assigned to a
-- Location. Editing that Contract Version in Admin will require assigning one.
CREATE UNIQUE INDEX uq_contract_additional_items_version_unscoped_item
    ON contract_additional_items(
                                 contract_version_id,
                                 additional_item_id
        )
    WHERE location_id IS NULL;

CREATE INDEX idx_contract_additional_items_location
    ON contract_additional_items(location_id)
    WHERE location_id IS NOT NULL;
