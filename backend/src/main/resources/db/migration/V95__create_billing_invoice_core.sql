-- GuardCommand - Billing / Invoicing core persistence
--
-- This migration creates the first persistence layer for Billing / Invoicing.
-- Invoice generation logic is intentionally NOT included here. The goal of
-- V95 is to establish immutable financial snapshots and traceability back to
-- the Shift Hours Calculation periods consumed by an invoice.

-- =============================================================================
-- 1. Invoice runs
--    A run represents one batch/execution of invoice generation.
-- =============================================================================
CREATE TABLE invoice_runs (
                              id UUID PRIMARY KEY,
                              company_id UUID NOT NULL,

                              period_from DATE NOT NULL,
                              period_to DATE NOT NULL,

                              status VARCHAR(20) NOT NULL,

                              generated_invoice_count INTEGER NOT NULL DEFAULT 0,

                              subtotal NUMERIC(14,2) NOT NULL DEFAULT 0,
                              sales_tax_total NUMERIC(14,2) NOT NULL DEFAULT 0,
                              total NUMERIC(14,2) NOT NULL DEFAULT 0,

                              created_by_employee_id UUID NOT NULL,

                              created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                              updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                              CONSTRAINT fk_invoice_runs_company
                                  FOREIGN KEY (company_id)
                                      REFERENCES companies(id),

                              CONSTRAINT fk_invoice_runs_created_by_employee
                                  FOREIGN KEY (created_by_employee_id)
                                      REFERENCES employees(id),

                              CONSTRAINT ck_invoice_runs_period
                                  CHECK (period_to >= period_from),

                              CONSTRAINT ck_invoice_runs_status
                                  CHECK (status IN ('GENERATING', 'COMPLETED', 'FAILED')),

                              CONSTRAINT ck_invoice_runs_count
                                  CHECK (generated_invoice_count >= 0),

                              CONSTRAINT ck_invoice_runs_amounts
                                  CHECK (
                                      subtotal >= 0
                                          AND sales_tax_total >= 0
                                          AND total >= 0
                                      )
);

CREATE INDEX idx_invoice_runs_company_period
    ON invoice_runs(company_id, period_from, period_to);

CREATE INDEX idx_invoice_runs_company_status
    ON invoice_runs(company_id, status);


-- =============================================================================
-- 2. Invoices
--    The invoice header stores the commercial/document-level snapshot.
-- =============================================================================
CREATE TABLE invoices (
                          id UUID PRIMARY KEY,
                          company_id UUID NOT NULL,
                          invoice_run_id UUID NOT NULL,

                          client_id UUID NOT NULL,
                          contract_id UUID NOT NULL,
                          contract_version_id UUID NOT NULL,

    -- Draft invoices do not receive their final number until finalization.
                          invoice_number VARCHAR(50) NULL,

                          period_from DATE NOT NULL,
                          period_to DATE NOT NULL,

                          invoice_date DATE NOT NULL,
                          due_date DATE NULL,

                          status VARCHAR(20) NOT NULL,

    -- Billing identity/address snapshot. These values intentionally do not
    -- change when Client or Contract data is edited later.
                          billing_name VARCHAR(200) NOT NULL,
                          billing_address_line_1 VARCHAR(300) NULL,
                          billing_address_line_2 VARCHAR(300) NULL,
                          billing_city VARCHAR(150) NULL,
                          billing_state VARCHAR(150) NULL,
                          billing_postal_code VARCHAR(30) NULL,
                          billing_country VARCHAR(100) NULL,

                          notes TEXT NULL,

                          subtotal NUMERIC(14,2) NOT NULL DEFAULT 0,
                          sales_tax_total NUMERIC(14,2) NOT NULL DEFAULT 0,
                          total NUMERIC(14,2) NOT NULL DEFAULT 0,

                          created_by_employee_id UUID NOT NULL,
                          finalized_by_employee_id UUID NULL,

                          finalized_at TIMESTAMPTZ NULL,
                          voided_at TIMESTAMPTZ NULL,

                          created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                          updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                          CONSTRAINT fk_invoices_company
                              FOREIGN KEY (company_id)
                                  REFERENCES companies(id),

                          CONSTRAINT fk_invoices_run
                              FOREIGN KEY (invoice_run_id)
                                  REFERENCES invoice_runs(id),

                          CONSTRAINT fk_invoices_client
                              FOREIGN KEY (client_id)
                                  REFERENCES clients(id),

                          CONSTRAINT fk_invoices_contract
                              FOREIGN KEY (contract_id)
                                  REFERENCES contracts(id),

                          CONSTRAINT fk_invoices_contract_version
                              FOREIGN KEY (contract_version_id)
                                  REFERENCES contract_versions(id),

                          CONSTRAINT fk_invoices_created_by_employee
                              FOREIGN KEY (created_by_employee_id)
                                  REFERENCES employees(id),

                          CONSTRAINT fk_invoices_finalized_by_employee
                              FOREIGN KEY (finalized_by_employee_id)
                                  REFERENCES employees(id),

                          CONSTRAINT ck_invoices_period
                              CHECK (period_to >= period_from),

                          CONSTRAINT ck_invoices_due_date
                              CHECK (due_date IS NULL OR due_date >= invoice_date),

                          CONSTRAINT ck_invoices_status
                              CHECK (status IN ('DRAFT', 'FINALIZED', 'VOID')),

                          CONSTRAINT ck_invoices_amounts
                              CHECK (
                                  subtotal >= 0
                                      AND sales_tax_total >= 0
                                      AND total >= 0
                                  )
);

-- PostgreSQL allows multiple NULL values in a UNIQUE constraint, which is what
-- we want while invoices remain in DRAFT status.
CREATE UNIQUE INDEX uq_invoices_company_invoice_number
    ON invoices(company_id, invoice_number)
    WHERE invoice_number IS NOT NULL;

CREATE INDEX idx_invoices_company_client
    ON invoices(company_id, client_id);

CREATE INDEX idx_invoices_company_status
    ON invoices(company_id, status);

CREATE INDEX idx_invoices_run
    ON invoices(invoice_run_id);

CREATE INDEX idx_invoices_period
    ON invoices(company_id, period_from, period_to);


-- =============================================================================
-- 3. Invoice locations
--    Every Site/Location represented in the invoice receives its own financial
--    block. This is required even for COMBINED invoices because PO Number and
--    Sales Tax Rate belong to Location.
-- =============================================================================
CREATE TABLE invoice_locations (
                                   id UUID PRIMARY KEY,
                                   company_id UUID NOT NULL,
                                   invoice_id UUID NOT NULL,
                                   location_id UUID NOT NULL,

                                   location_name VARCHAR(200) NOT NULL,
                                   location_address_line_1 VARCHAR(300) NULL,
                                   location_address_line_2 VARCHAR(300) NULL,
                                   location_city VARCHAR(150) NULL,
                                   location_state VARCHAR(150) NULL,
                                   location_postal_code VARCHAR(30) NULL,
                                   location_country VARCHAR(100) NULL,

                                   purchase_order_number VARCHAR(100) NULL,

    -- Snapshot of locations.sales_tax_rate at invoice generation time.
                                   sales_tax_rate NUMERIC(7,4) NOT NULL DEFAULT 0,

                                   subtotal NUMERIC(14,2) NOT NULL DEFAULT 0,
                                   sales_tax_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
                                   total NUMERIC(14,2) NOT NULL DEFAULT 0,

                                   sort_order INTEGER NOT NULL DEFAULT 0,

                                   created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                   updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                   CONSTRAINT fk_invoice_locations_company
                                       FOREIGN KEY (company_id)
                                           REFERENCES companies(id),

                                   CONSTRAINT fk_invoice_locations_invoice
                                       FOREIGN KEY (invoice_id)
                                           REFERENCES invoices(id)
                                           ON DELETE CASCADE,

                                   CONSTRAINT fk_invoice_locations_location
                                       FOREIGN KEY (location_id)
                                           REFERENCES locations(id),

                                   CONSTRAINT uq_invoice_locations_invoice_location
                                       UNIQUE (invoice_id, location_id),

                                   CONSTRAINT ck_invoice_locations_sales_tax_rate
                                       CHECK (sales_tax_rate >= 0 AND sales_tax_rate <= 100),

                                   CONSTRAINT ck_invoice_locations_amounts
                                       CHECK (
                                           subtotal >= 0
                                               AND sales_tax_amount >= 0
                                               AND total >= 0
                                           ),

                                   CONSTRAINT ck_invoice_locations_sort_order
                                       CHECK (sort_order >= 0)
);

CREATE INDEX idx_invoice_locations_company
    ON invoice_locations(company_id);

CREATE INDEX idx_invoice_locations_invoice
    ON invoice_locations(invoice_id);

CREATE INDEX idx_invoice_locations_location
    ON invoice_locations(location_id);


-- =============================================================================
-- 4. Invoice shifts
--    One row per Shift represented inside an invoice location.
--    This stores the hours/rates/multipliers as immutable invoice snapshots.
-- =============================================================================
CREATE TABLE invoice_shifts (
                                id UUID PRIMARY KEY,
                                company_id UUID NOT NULL,
                                invoice_location_id UUID NOT NULL,

                                shift_id UUID NOT NULL,
                                employee_id UUID NULL,

    -- Employee name is a snapshot for historical rendering/audit.
                                employee_name VARCHAR(250) NULL,

                                shift_date DATE NOT NULL,
                                shift_start_utc TIMESTAMPTZ NOT NULL,
                                shift_end_utc TIMESTAMPTZ NOT NULL,

                                regular_hours NUMERIC(10,4) NOT NULL DEFAULT 0,
                                overtime_hours NUMERIC(10,4) NOT NULL DEFAULT 0,
                                double_time_hours NUMERIC(10,4) NOT NULL DEFAULT 0,
                                holiday_hours NUMERIC(10,4) NOT NULL DEFAULT 0,

    -- Base rate is copied from Location at generation time.
                                base_bill_rate NUMERIC(14,4) NOT NULL,

                                overtime_multiplier NUMERIC(8,4) NOT NULL DEFAULT 1,
                                double_time_multiplier NUMERIC(8,4) NOT NULL DEFAULT 1,
                                holiday_multiplier NUMERIC(8,4) NOT NULL DEFAULT 1,

                                subtotal NUMERIC(14,2) NOT NULL DEFAULT 0,

                                created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                CONSTRAINT fk_invoice_shifts_company
                                    FOREIGN KEY (company_id)
                                        REFERENCES companies(id),

                                CONSTRAINT fk_invoice_shifts_invoice_location
                                    FOREIGN KEY (invoice_location_id)
                                        REFERENCES invoice_locations(id)
                                        ON DELETE CASCADE,

                                CONSTRAINT fk_invoice_shifts_shift
                                    FOREIGN KEY (shift_id)
                                        REFERENCES shifts(id),

                                CONSTRAINT fk_invoice_shifts_employee
                                    FOREIGN KEY (employee_id)
                                        REFERENCES employees(id),

                                CONSTRAINT uq_invoice_shifts_location_shift
                                    UNIQUE (invoice_location_id, shift_id),

                                CONSTRAINT ck_invoice_shifts_time_range
                                    CHECK (shift_end_utc > shift_start_utc),

                                CONSTRAINT ck_invoice_shifts_hours
                                    CHECK (
                                        regular_hours >= 0
                                            AND overtime_hours >= 0
                                            AND double_time_hours >= 0
                                            AND holiday_hours >= 0
                                        ),

                                CONSTRAINT ck_invoice_shifts_rates
                                    CHECK (
                                        base_bill_rate >= 0
                                            AND overtime_multiplier >= 0
                                            AND double_time_multiplier >= 0
                                            AND holiday_multiplier >= 0
                                        ),

                                CONSTRAINT ck_invoice_shifts_subtotal
                                    CHECK (subtotal >= 0)
);

CREATE INDEX idx_invoice_shifts_company
    ON invoice_shifts(company_id);

CREATE INDEX idx_invoice_shifts_invoice_location
    ON invoice_shifts(invoice_location_id);

CREATE INDEX idx_invoice_shifts_shift
    ON invoice_shifts(shift_id);


-- =============================================================================
-- 5. Invoice lines
--    Financial detail for labor, additional items and future manual lines.
-- =============================================================================
CREATE TABLE invoice_lines (
                               id UUID PRIMARY KEY,
                               company_id UUID NOT NULL,
                               invoice_location_id UUID NOT NULL,
                               invoice_shift_id UUID NULL,

                               type VARCHAR(30) NOT NULL,
                               description VARCHAR(500) NOT NULL,

                               quantity NUMERIC(10,4) NOT NULL,
                               unit_price NUMERIC(14,4) NOT NULL,
                               amount NUMERIC(14,2) NOT NULL,

    -- V1 treats every line as taxable, but the snapshot is persisted so the
    -- financial model can evolve without rewriting historical invoices.
                               taxable BOOLEAN NOT NULL DEFAULT TRUE,

    -- Optional reference back to the source domain record, e.g.
    -- CONTRACT_ADDITIONAL_ITEM. This is audit metadata, not a hard FK because
    -- source types can differ.
                               source_type VARCHAR(40) NULL,
                               source_id UUID NULL,

                               sort_order INTEGER NOT NULL DEFAULT 0,

                               created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                               updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                               CONSTRAINT fk_invoice_lines_company
                                   FOREIGN KEY (company_id)
                                       REFERENCES companies(id),

                               CONSTRAINT fk_invoice_lines_invoice_location
                                   FOREIGN KEY (invoice_location_id)
                                       REFERENCES invoice_locations(id)
                                       ON DELETE CASCADE,

                               CONSTRAINT fk_invoice_lines_invoice_shift
                                   FOREIGN KEY (invoice_shift_id)
                                       REFERENCES invoice_shifts(id)
                                       ON DELETE CASCADE,

                               CONSTRAINT ck_invoice_lines_type
                                   CHECK (
                                       type IN (
                                                'REGULAR',
                                                'OVERTIME',
                                                'DOUBLE_TIME',
                                                'HOLIDAY',
                                                'ADDITIONAL_ITEM',
                                                'MANUAL'
                                           )
                                       ),

                               CONSTRAINT ck_invoice_lines_values
                                   CHECK (
                                       quantity >= 0
                                           AND unit_price >= 0
                                           AND amount >= 0
                                       ),

                               CONSTRAINT ck_invoice_lines_sort_order
                                   CHECK (sort_order >= 0),

                               CONSTRAINT ck_invoice_lines_source_pair
                                   CHECK (
                                       (source_type IS NULL AND source_id IS NULL)
                                           OR
                                       (source_type IS NOT NULL AND source_id IS NOT NULL)
                                       )
);

CREATE INDEX idx_invoice_lines_company
    ON invoice_lines(company_id);

CREATE INDEX idx_invoice_lines_invoice_location
    ON invoice_lines(invoice_location_id);

CREATE INDEX idx_invoice_lines_invoice_shift
    ON invoice_lines(invoice_shift_id)
    WHERE invoice_shift_id IS NOT NULL;

CREATE INDEX idx_invoice_lines_source
    ON invoice_lines(source_type, source_id)
    WHERE source_type IS NOT NULL AND source_id IS NOT NULL;


-- =============================================================================
-- 6. Invoice shift periods
--    Technical traceability table. is_processed belongs to
--    shift_hours_calculation_period, so the invoice must remember exactly which
--    periods it consumed. This lets a DRAFT be voided/released safely later.
-- =============================================================================
CREATE TABLE invoice_shift_periods (
                                       id UUID PRIMARY KEY,
                                       invoice_shift_id UUID NOT NULL,
                                       shift_hours_calculation_period_id UUID NOT NULL,

                                       created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                       CONSTRAINT fk_invoice_shift_periods_invoice_shift
                                           FOREIGN KEY (invoice_shift_id)
                                               REFERENCES invoice_shifts(id)
                                               ON DELETE CASCADE,

                                       CONSTRAINT fk_invoice_shift_periods_calculation_period
                                           FOREIGN KEY (shift_hours_calculation_period_id)
                                               REFERENCES shift_hours_calculation_period(id),

                                       CONSTRAINT uq_invoice_shift_periods_pair
                                           UNIQUE (invoice_shift_id, shift_hours_calculation_period_id)
);

CREATE INDEX idx_invoice_shift_periods_invoice_shift
    ON invoice_shift_periods(invoice_shift_id);

CREATE INDEX idx_invoice_shift_periods_period
    ON invoice_shift_periods(shift_hours_calculation_period_id);
