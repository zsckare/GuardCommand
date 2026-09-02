-- GuardCommand - Patrol and Task execution requirements
-- GuardCommand - Requisitos de ejecución para Patrols y Tasks
--
-- This migration introduces execution requirements and completion metadata
-- for Patrol checkpoints and Shift Tasks.
--
-- Esta migración introduce requisitos de ejecución y metadatos de finalización
-- para checkpoints de Patrol y Shift Tasks.
--
-- IMPORTANT / IMPORTANTE:
--
-- Reusable definitions and operational snapshots intentionally store their own
-- copies of these fields.
--
-- Las definiciones reutilizables y los snapshots operacionales almacenan
-- intencionalmente sus propias copias de estos campos.
--
-- This preserves GuardCommand's snapshot rule:
-- editing a Template or Catalog entry later must never rewrite already assigned
-- Shift work.
--
-- Esto conserva la regla de snapshots de GuardCommand:
-- editar posteriormente un Template o una entrada del Catalog nunca debe
-- modificar trabajo que ya fue asignado a un Shift.


/*
 * =====================================================================
 * Client Patrol Template Checkpoints
 * =====================================================================
 *
 * These fields describe what a future guard must provide when completing
 * a checkpoint created from this Template.
 *
 * Estos campos describen lo que un guardia deberá proporcionar al completar
 * un checkpoint creado desde este Template.
 */

ALTER TABLE client_patrol_template_checkpoints
    ADD COLUMN require_note BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN require_photo BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN require_gps BOOLEAN NOT NULL DEFAULT FALSE;


/*
 * =====================================================================
 * Shift Patrol Checkpoint Snapshots
 * =====================================================================
 *
 * Requirements are copied from the Template when the Patrol is assigned.
 *
 * Los requisitos se copian desde el Template cuando el Patrol es asignado.
 *
 * Completion metadata records what actually happened during execution.
 *
 * Los metadatos de finalización registran lo que realmente ocurrió durante
 * la ejecución.
 */

ALTER TABLE shift_patrol_checkpoints
    ADD COLUMN require_note BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN require_photo BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN require_gps BOOLEAN NOT NULL DEFAULT FALSE,

    ADD COLUMN completion_note TEXT,

    ADD COLUMN completion_latitude DOUBLE PRECISION,
    ADD COLUMN completion_longitude DOUBLE PRECISION;


/*
 * Latitude must remain inside the valid geographic range.
 *
 * Latitude debe permanecer dentro del rango geográfico válido.
 */

ALTER TABLE shift_patrol_checkpoints
    ADD CONSTRAINT chk_shift_patrol_checkpoint_latitude
        CHECK (
            completion_latitude IS NULL
                OR (
                completion_latitude >= -90
                    AND completion_latitude <= 90
                )
            );


/*
 * Longitude must remain inside the valid geographic range.
 *
 * Longitude debe permanecer dentro del rango geográfico válido.
 */

ALTER TABLE shift_patrol_checkpoints
    ADD CONSTRAINT chk_shift_patrol_checkpoint_longitude
        CHECK (
            completion_longitude IS NULL
                OR (
                completion_longitude >= -180
                    AND completion_longitude <= 180
                )
            );


/*
 * GPS coordinates are treated as one value.
 *
 * Coordenadas GPS se consideran un solo valor.
 *
 * We never allow latitude without longitude or longitude without latitude.
 *
 * Nunca permitimos latitude sin longitude ni longitude sin latitude.
 */

ALTER TABLE shift_patrol_checkpoints
    ADD CONSTRAINT chk_shift_patrol_checkpoint_gps_pair
        CHECK (
            (
                completion_latitude IS NULL
                    AND completion_longitude IS NULL
                )
                OR
            (
                completion_latitude IS NOT NULL
                    AND completion_longitude IS NOT NULL
                )
            );


/*
 * =====================================================================
 * Client Task Catalog
 * =====================================================================
 *
 * Catalog requirements become defaults for operational Shift Task snapshots.
 *
 * Los requisitos del Catalog se convierten en defaults para los snapshots
 * operacionales de Shift Tasks.
 */

ALTER TABLE client_task_catalog
    ADD COLUMN require_note BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN require_photo BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN require_gps BOOLEAN NOT NULL DEFAULT FALSE;


/*
 * =====================================================================
 * Shift Task Snapshots
 * =====================================================================
 *
 * Just like Patrol checkpoints, the operational Shift Task owns its copied
 * execution requirements and its completion metadata.
 *
 * Igual que los checkpoints de Patrol, el Shift Task operacional conserva
 * su propia copia de requisitos y sus metadatos de finalización.
 */

ALTER TABLE shift_tasks
    ADD COLUMN require_note BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN require_photo BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN require_gps BOOLEAN NOT NULL DEFAULT FALSE,

    ADD COLUMN completion_note TEXT,

    ADD COLUMN completion_latitude DOUBLE PRECISION,
    ADD COLUMN completion_longitude DOUBLE PRECISION;


/*
 * Validate Task completion GPS coordinates.
 *
 * Validar coordenadas GPS de finalización de Tasks.
 */

ALTER TABLE shift_tasks
    ADD CONSTRAINT chk_shift_task_latitude
        CHECK (
            completion_latitude IS NULL
                OR (
                completion_latitude >= -90
                    AND completion_latitude <= 90
                )
            );


ALTER TABLE shift_tasks
    ADD CONSTRAINT chk_shift_task_longitude
        CHECK (
            completion_longitude IS NULL
                OR (
                completion_longitude >= -180
                    AND completion_longitude <= 180
                )
            );


ALTER TABLE shift_tasks
    ADD CONSTRAINT chk_shift_task_gps_pair
        CHECK (
            (
                completion_latitude IS NULL
                    AND completion_longitude IS NULL
                )
                OR
            (
                completion_latitude IS NOT NULL
                    AND completion_longitude IS NOT NULL
                )
            );