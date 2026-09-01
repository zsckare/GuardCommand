-- GuardCommand - Add cascade delete from Shift to Shift Hours Calculation
-- GuardCommand - Agrega borrado en cascada de Shift hacia Shift Hours Calculation
--
-- V086 already created the internal calculation hierarchy with ON DELETE CASCADE:
-- shift_hours_calculation -> period -> period_hours -> subtype.
-- This migration updates the remaining Shift foreign key so deleting an
-- unprocessed Shift also removes its Payroll/Billing calculation hierarchy.
--
-- V086 ya creó la jerarquía interna del cálculo con ON DELETE CASCADE:
-- shift_hours_calculation -> period -> period_hours -> subtype.
-- Esta migración actualiza la llave foránea restante de Shift para que al borrar
-- un Shift no procesado también se elimine su jerarquía de cálculo Payroll/Billing.
--
-- IMPORTANT / IMPORTANTE:
-- The protection trigger created in V086 remains authoritative. If a calculation
-- contains a period with is_processed = TRUE, deletion of the calculation is
-- blocked and therefore deletion of the parent Shift is also rejected.
--
-- El trigger de protección creado en V086 continúa siendo autoritativo. Si un
-- cálculo contiene un período con is_processed = TRUE, el borrado del cálculo
-- se bloquea y, por consecuencia, también se rechaza el borrado del Shift padre.

ALTER TABLE shift_hours_calculation
DROP CONSTRAINT IF EXISTS fk_shift_hours_calculation_shift;

ALTER TABLE shift_hours_calculation
    ADD CONSTRAINT fk_shift_hours_calculation_shift
        FOREIGN KEY (shift_id)
            REFERENCES shifts(id)
            ON DELETE CASCADE;
