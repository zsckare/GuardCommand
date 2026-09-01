-- GuardCommand - Shift Hours Calculation persistence
-- GuardCommand - Persistencia de Shift Hours Calculation
--
-- The calculation engine continues working internally in seconds. Values are
-- converted to decimal hours before they are persisted in these tables.
--
-- El motor de cálculo continúa trabajando internamente en segundos. Los valores
-- se convierten a horas decimales antes de persistirse en estas tablas.

-- =============================================================================
-- 1. Calculation header
--    One row per Shift + timeline.
--    Un registro por Shift + timeline.
-- =============================================================================

CREATE TABLE shift_hours_calculation (
                                         id UUID PRIMARY KEY,

                                         company_id UUID NOT NULL,
                                         shift_id UUID NOT NULL,
                                         employee_id UUID NULL,

                                         timeline VARCHAR(20) NOT NULL,

    -- Physical totals for the calculation. Classification totals can overlap,
    -- especially when Pyramid OT or Holiday classification is involved.
    --
    -- Totales físicos del cálculo. Los totales por clasificación pueden
    -- superponerse, especialmente con Pyramid OT o Holiday.
                                         worked_hours NUMERIC(10,4) NOT NULL DEFAULT 0,
                                         projected_hours NUMERIC(10,4) NOT NULL DEFAULT 0,
                                         duration_hours NUMERIC(10,4) NOT NULL DEFAULT 0,

                                         calculated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                         created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                         updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                         CONSTRAINT fk_shift_hours_calculation_shift
                                             FOREIGN KEY (shift_id)
                                                 REFERENCES shifts(id),

                                         CONSTRAINT ck_shift_hours_calculation_timeline
                                             CHECK (timeline IN ('PAYROLL', 'BILLING')),

                                         CONSTRAINT ck_shift_hours_calculation_hours_non_negative
                                             CHECK (
                                                 worked_hours >= 0
                                                     AND projected_hours >= 0
                                                     AND duration_hours >= 0
                                                 ),

                                         CONSTRAINT uq_shift_hours_calculation_shift_timeline
                                             UNIQUE (shift_id, timeline)
);

CREATE INDEX idx_shift_hours_calculation_company
    ON shift_hours_calculation(company_id);

CREATE INDEX idx_shift_hours_calculation_employee
    ON shift_hours_calculation(employee_id)
    WHERE employee_id IS NOT NULL;

CREATE INDEX idx_shift_hours_calculation_timeline
    ON shift_hours_calculation(timeline);


-- =============================================================================
-- 2. Calculation periods
--    A Shift can produce more than one period because of calculation-day or
--    operational-week boundaries.
--
--    Un Shift puede producir más de un período debido a fronteras del día de
--    cálculo o de la semana operacional.
-- =============================================================================

CREATE TABLE shift_hours_calculation_period (
                                                id UUID PRIMARY KEY,

                                                calculation_id UUID NOT NULL,
                                                sequence INTEGER NOT NULL,

                                                calculation_day_start_utc TIMESTAMPTZ NOT NULL,
                                                operational_week_start_utc TIMESTAMPTZ NOT NULL,

                                                start_utc TIMESTAMPTZ NOT NULL,
                                                end_utc TIMESTAMPTZ NOT NULL,

    -- Physical hours represented by this period.
    -- Horas físicas representadas por este período.
                                                worked_hours NUMERIC(10,4) NOT NULL DEFAULT 0,
                                                projected_hours NUMERIC(10,4) NOT NULL DEFAULT 0,
                                                duration_hours NUMERIC(10,4) NOT NULL DEFAULT 0,

    -- Accumulation state before this period.
    -- Estado de acumulación antes de este período.
                                                previous_daily_worked_hours NUMERIC(10,4) NOT NULL DEFAULT 0,
                                                previous_daily_projected_hours NUMERIC(10,4) NOT NULL DEFAULT 0,

                                                previous_weekly_worked_hours NUMERIC(10,4) NOT NULL DEFAULT 0,
                                                previous_weekly_projected_hours NUMERIC(10,4) NOT NULL DEFAULT 0,

    -- Accumulation state after this period.
    -- Estado de acumulación después de este período.
                                                resulting_daily_worked_hours NUMERIC(10,4) NOT NULL DEFAULT 0,
                                                resulting_daily_projected_hours NUMERIC(10,4) NOT NULL DEFAULT 0,

                                                resulting_weekly_worked_hours NUMERIC(10,4) NOT NULL DEFAULT 0,
                                                resulting_weekly_projected_hours NUMERIC(10,4) NOT NULL DEFAULT 0,

    -- Once TRUE, the period is immutable. This is used to freeze periods that
    -- were consumed by Payroll, Billing, invoices, or another downstream flow.
    --
    -- Una vez TRUE, el período es inmutable. Se utiliza para congelar períodos
    -- consumidos por Payroll, Billing, invoices u otro flujo posterior.
                                                is_processed BOOLEAN NOT NULL DEFAULT FALSE,

                                                created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                                updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                                CONSTRAINT fk_shift_hours_calculation_period_calculation
                                                    FOREIGN KEY (calculation_id)
                                                        REFERENCES shift_hours_calculation(id)
                                                        ON DELETE CASCADE,

                                                CONSTRAINT uq_shift_hours_calculation_period_sequence
                                                    UNIQUE (calculation_id, sequence),

                                                CONSTRAINT ck_shift_hours_calculation_period_sequence
                                                    CHECK (sequence >= 0),

                                                CONSTRAINT ck_shift_hours_calculation_period_range
                                                    CHECK (end_utc > start_utc),

                                                CONSTRAINT ck_shift_hours_calculation_period_hours_non_negative
                                                    CHECK (
                                                        worked_hours >= 0
                                                            AND projected_hours >= 0
                                                            AND duration_hours >= 0
                                                            AND previous_daily_worked_hours >= 0
                                                            AND previous_daily_projected_hours >= 0
                                                            AND previous_weekly_worked_hours >= 0
                                                            AND previous_weekly_projected_hours >= 0
                                                            AND resulting_daily_worked_hours >= 0
                                                            AND resulting_daily_projected_hours >= 0
                                                            AND resulting_weekly_worked_hours >= 0
                                                            AND resulting_weekly_projected_hours >= 0
                                                        )
);

CREATE INDEX idx_shift_hours_calculation_period_calculation
    ON shift_hours_calculation_period(calculation_id);

CREATE INDEX idx_shift_hours_calculation_period_day
    ON shift_hours_calculation_period(
                                      calculation_id,
                                      calculation_day_start_utc
        );

CREATE INDEX idx_shift_hours_calculation_period_week
    ON shift_hours_calculation_period(
                                      calculation_id,
                                      operational_week_start_utc
        );

CREATE INDEX idx_shift_hours_calculation_period_unprocessed
    ON shift_hours_calculation_period(calculation_id)
    WHERE is_processed = FALSE;

CREATE INDEX idx_shift_hours_calculation_period_processed
    ON shift_hours_calculation_period(calculation_id)
    WHERE is_processed = TRUE;


-- =============================================================================
-- 3. Main hour classifications for a period
--
--    There can be only one OT row and one DBL row for each period.
--    Daily/Weekly/Seventh-Day are NOT main types; they are stored as subtypes.
--
--    Solo puede existir un registro OT y uno DBL por período.
--    Daily/Weekly/Seventh-Day NO son tipos principales; se guardan como subtipos.
-- =============================================================================

CREATE TABLE shift_hours_calculation_period_hours (
                                                      id UUID PRIMARY KEY,

                                                      period_id UUID NOT NULL,

                                                      type VARCHAR(20) NOT NULL,
                                                      hours NUMERIC(10,4) NOT NULL DEFAULT 0,

                                                      created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                                      updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                                      CONSTRAINT fk_shift_hours_calculation_period_hours_period
                                                          FOREIGN KEY (period_id)
                                                              REFERENCES shift_hours_calculation_period(id)
                                                              ON DELETE CASCADE,

                                                      CONSTRAINT ck_shift_hours_calculation_period_hours_type
                                                          CHECK (
                                                              type IN (
                                                                       'REGULAR',
                                                                       'BASE',
                                                                       'OT',
                                                                       'DBL',
                                                                       'HOLIDAY'
                                                                  )
                                                              ),

                                                      CONSTRAINT ck_shift_hours_calculation_period_hours_non_negative
                                                          CHECK (hours >= 0),

    -- This constraint guarantees one REGULAR, one BASE, one OT, one DBL and
    -- one HOLIDAY maximum per period.
    --
    -- Este constraint garantiza máximo un REGULAR, BASE, OT, DBL y HOLIDAY
    -- por período.
                                                      CONSTRAINT uq_shift_hours_calculation_period_hours_type
                                                          UNIQUE (period_id, type)
);

CREATE INDEX idx_shift_hours_calculation_period_hours_period
    ON shift_hours_calculation_period_hours(period_id);


-- =============================================================================
-- 4. OT / DBL subtypes
--
--    Main type answers: "How are these hours treated?" -> OT or DBL.
--    Subtype answers: "Which rule classified them?" -> DAILY, WEEKLY,
--    SEVENTH_DAY.
--
--    El tipo principal responde: "¿Cómo se tratan estas horas?" -> OT o DBL.
--    El subtipo responde: "¿Qué regla las clasificó?" -> DAILY, WEEKLY,
--    SEVENTH_DAY.
--
--    In Pyramid mode subtype hours may overlap, so their sum is NOT required
--    to equal the parent OT/DBL hours.
--
--    En modo Pyramid los subtipos pueden superponerse, por lo que su suma NO
--    tiene que ser igual a las horas OT/DBL del padre.
-- =============================================================================

CREATE TABLE shift_hours_calculation_period_hours_subtype (
                                                              id UUID PRIMARY KEY,

                                                              period_hours_id UUID NOT NULL,

                                                              subtype VARCHAR(20) NOT NULL,
                                                              hours NUMERIC(10,4) NOT NULL DEFAULT 0,

                                                              created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                                              updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                                              CONSTRAINT fk_shift_hours_calculation_period_hours_subtype_hours
                                                                  FOREIGN KEY (period_hours_id)
                                                                      REFERENCES shift_hours_calculation_period_hours(id)
                                                                      ON DELETE CASCADE,

                                                              CONSTRAINT ck_shift_hours_calculation_period_hours_subtype
                                                                  CHECK (
                                                                      subtype IN (
                                                                                  'DAILY',
                                                                                  'WEEKLY',
                                                                                  'SEVENTH_DAY'
                                                                          )
                                                                      ),

                                                              CONSTRAINT ck_shift_hours_calculation_period_hours_subtype_non_negative
                                                                  CHECK (hours >= 0),

                                                              CONSTRAINT uq_shift_hours_calculation_period_hours_subtype
                                                                  UNIQUE (period_hours_id, subtype)
);

CREATE INDEX idx_shift_hours_calculation_period_hours_subtype_parent
    ON shift_hours_calculation_period_hours_subtype(period_hours_id);


-- =============================================================================
-- 5. Processed-period immutability
-- =============================================================================

-- Prevent UPDATE or DELETE of a period once it has been processed.
-- The only allowed transition is FALSE -> TRUE.
--
-- Impide UPDATE o DELETE de un período una vez procesado.
-- La única transición permitida es FALSE -> TRUE.
CREATE OR REPLACE FUNCTION protect_processed_shift_hours_period()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF TG_OP = 'DELETE' THEN
        IF OLD.is_processed THEN
            RAISE EXCEPTION
                'Processed shift hours period % cannot be deleted',
                OLD.id;
END IF;

RETURN OLD;
END IF;

    IF OLD.is_processed THEN
        RAISE EXCEPTION
            'Processed shift hours period % cannot be modified',
            OLD.id;
END IF;

RETURN NEW;
END;
$$;

CREATE TRIGGER trg_protect_processed_shift_hours_period
    BEFORE UPDATE OR DELETE
ON shift_hours_calculation_period
FOR EACH ROW
EXECUTE FUNCTION protect_processed_shift_hours_period();


-- Prevent any mutation of period-hours rows that belong to a processed period.
--
-- Impide cualquier mutación de horas que pertenezcan a un período procesado.
CREATE OR REPLACE FUNCTION protect_processed_shift_hours_period_hours()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
v_period_id UUID;
    v_is_processed BOOLEAN;
BEGIN
    v_period_id := CASE
        WHEN TG_OP = 'DELETE' THEN OLD.period_id
        ELSE NEW.period_id
END;

SELECT p.is_processed
INTO v_is_processed
FROM shift_hours_calculation_period p
WHERE p.id = v_period_id;

IF COALESCE(v_is_processed, FALSE) THEN
        RAISE EXCEPTION
            'Hours for processed shift hours period % cannot be modified',
            v_period_id;
END IF;

RETURN CASE
           WHEN TG_OP = 'DELETE' THEN OLD
           ELSE NEW
    END;
END;
$$;

CREATE TRIGGER trg_protect_processed_shift_hours_period_hours
    BEFORE INSERT OR UPDATE OR DELETE
                     ON shift_hours_calculation_period_hours
                         FOR EACH ROW
                         EXECUTE FUNCTION protect_processed_shift_hours_period_hours();


-- Prevent any mutation of subtype rows whose parent hours belong to a
-- processed period.
--
-- Impide cualquier mutación de subtipos cuyas horas padre pertenezcan a un
-- período procesado.
CREATE OR REPLACE FUNCTION protect_processed_shift_hours_period_hours_subtype()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
v_period_hours_id UUID;
    v_period_id UUID;
    v_is_processed BOOLEAN;
BEGIN
    v_period_hours_id := CASE
        WHEN TG_OP = 'DELETE' THEN OLD.period_hours_id
        ELSE NEW.period_hours_id
END;

SELECT ph.period_id,
       p.is_processed
INTO v_period_id,
    v_is_processed
FROM shift_hours_calculation_period_hours ph
         JOIN shift_hours_calculation_period p
              ON p.id = ph.period_id
WHERE ph.id = v_period_hours_id;

IF COALESCE(v_is_processed, FALSE) THEN
        RAISE EXCEPTION
            'Subtypes for processed shift hours period % cannot be modified',
            v_period_id;
END IF;

RETURN CASE
           WHEN TG_OP = 'DELETE' THEN OLD
           ELSE NEW
    END;
END;
$$;

CREATE TRIGGER trg_protect_processed_shift_hours_period_hours_subtype
    BEFORE INSERT OR UPDATE OR DELETE
                     ON shift_hours_calculation_period_hours_subtype
                         FOR EACH ROW
                         EXECUTE FUNCTION protect_processed_shift_hours_period_hours_subtype();


-- Prevent deleting a complete calculation if at least one of its periods is
-- already processed. Without this guard, ON DELETE CASCADE could remove frozen
-- history from an invoice or payroll flow.
--
-- Impide borrar un cálculo completo si al menos uno de sus períodos ya está
-- procesado. Sin esta protección, ON DELETE CASCADE podría eliminar historial
-- congelado usado por invoices o payroll.
CREATE OR REPLACE FUNCTION protect_shift_hours_calculation_with_processed_periods()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM shift_hours_calculation_period p
        WHERE p.calculation_id = OLD.id
          AND p.is_processed = TRUE
    ) THEN
        RAISE EXCEPTION
            'Shift hours calculation % cannot be deleted because it contains processed periods',
            OLD.id;
END IF;

RETURN OLD;
END;
$$;

CREATE TRIGGER trg_protect_shift_hours_calculation_with_processed_periods
    BEFORE DELETE
    ON shift_hours_calculation
    FOR EACH ROW
    EXECUTE FUNCTION protect_shift_hours_calculation_with_processed_periods();


-- =============================================================================
-- 6. OT / DBL subtype integrity
-- =============================================================================

-- Subtypes are valid only below an OT or DBL parent row.
--
-- Los subtipos son válidos únicamente debajo de un registro padre OT o DBL.
CREATE OR REPLACE FUNCTION validate_shift_hours_ot_dbl_subtype_parent()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
v_parent_type VARCHAR(20);
BEGIN
SELECT ph.type
INTO v_parent_type
FROM shift_hours_calculation_period_hours ph
WHERE ph.id = NEW.period_hours_id;

IF v_parent_type IS NULL THEN
        RAISE EXCEPTION
            'Shift hours period-hours parent % does not exist',
            NEW.period_hours_id;
END IF;

    IF v_parent_type NOT IN ('OT', 'DBL') THEN
        RAISE EXCEPTION
            'Shift hours subtype % can only belong to OT or DBL, parent type is %',
            NEW.subtype,
            v_parent_type;
END IF;

RETURN NEW;
END;
$$;

CREATE TRIGGER trg_validate_shift_hours_ot_dbl_subtype_parent
    BEFORE INSERT OR UPDATE
                         ON shift_hours_calculation_period_hours_subtype
                         FOR EACH ROW
                         EXECUTE FUNCTION validate_shift_hours_ot_dbl_subtype_parent();
