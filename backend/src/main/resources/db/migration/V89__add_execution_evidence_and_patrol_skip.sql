-- GuardCommand - Task/Patrol execution evidence and Patrol checkpoint skip.
-- GuardCommand - Evidencia de ejecución de Tasks/Patrols y skip de checkpoints.
--
-- V088 introduced execution requirements and completion metadata.
-- V089 completes the persistence layer needed for:
--
-- - Patrol checkpoint SKIPPED state.
-- - Task photo evidence.
-- - Patrol checkpoint photo evidence.
--
-- V088 introdujo requisitos de ejecución y metadatos de finalización.
-- V089 completa la persistencia necesaria para:
--
-- - Estado SKIPPED en checkpoints de Patrol.
-- - Evidencia fotográfica de Tasks.
-- - Evidencia fotográfica de checkpoints de Patrol.


/*
 * =====================================================================
 * Patrol Checkpoint Status
 * =====================================================================
 *
 * A checkpoint may now be explicitly skipped.
 *
 * Un checkpoint ahora puede ser omitido explícitamente.
 *
 * Business rules such as requiring a reason when skipping a required
 * checkpoint remain in Kotlin.
 *
 * Reglas como requerir una razón cuando se omite un checkpoint requerido
 * permanecen en Kotlin.
 */

ALTER TABLE shift_patrol_checkpoints
DROP CONSTRAINT chk_shift_patrol_checkpoint_status;

ALTER TABLE shift_patrol_checkpoints
    ADD CONSTRAINT chk_shift_patrol_checkpoint_status
        CHECK (
            status IN (
                       'PENDING',
                       'COMPLETED',
                       'SKIPPED'
                )
            );


/*
 * =====================================================================
 * Shift Task Evidence
 * =====================================================================
 *
 * Photos belong to the operational Shift Task snapshot, not to the reusable
 * Task Catalog definition.
 *
 * Las fotos pertenecen al snapshot operacional de Shift Task, no a la
 * definición reutilizable del Task Catalog.
 */

CREATE TABLE shift_task_attachments (
                                        id UUID PRIMARY KEY,

                                        company_id UUID NOT NULL
                                            REFERENCES companies(id),

                                        shift_id UUID NOT NULL
                                            REFERENCES shifts(id)
                                                ON DELETE CASCADE,

                                        shift_task_id UUID NOT NULL
                                            REFERENCES shift_tasks(id)
                                                ON DELETE CASCADE,

                                        original_file_name VARCHAR(255) NOT NULL,

    /*
     * The database stores only the opaque storage key.
     *
     * La base de datos solamente almacena la llave opaca del storage.
     */
                                        storage_key VARCHAR(700) NOT NULL,

                                        mime_type VARCHAR(100) NOT NULL,

                                        file_size_bytes BIGINT NOT NULL,

                                        created_by_employee_id UUID NOT NULL
                                            REFERENCES employees(id),

                                        created_at TIMESTAMPTZ NOT NULL
                                            DEFAULT NOW(),

                                        CONSTRAINT chk_shift_task_attachment_size
                                            CHECK (
                                                file_size_bytes > 0
                                                )
);

CREATE INDEX idx_shift_task_attachments_task
    ON shift_task_attachments (
                               company_id,
                               shift_id,
                               shift_task_id,
                               created_at
        );


/*
 * =====================================================================
 * Shift Patrol Checkpoint Evidence
 * =====================================================================
 *
 * Evidence belongs to the materialized checkpoint snapshot.
 *
 * La evidencia pertenece al snapshot materializado del checkpoint.
 */

CREATE TABLE shift_patrol_checkpoint_attachments (
                                                     id UUID PRIMARY KEY,

                                                     company_id UUID NOT NULL
                                                         REFERENCES companies(id),

                                                     shift_id UUID NOT NULL
                                                         REFERENCES shifts(id)
                                                             ON DELETE CASCADE,

                                                     shift_patrol_id UUID NOT NULL
                                                         REFERENCES shift_patrols(id)
                                                             ON DELETE CASCADE,

                                                     checkpoint_id UUID NOT NULL
                                                         REFERENCES shift_patrol_checkpoints(id)
                                                             ON DELETE CASCADE,

                                                     original_file_name VARCHAR(255) NOT NULL,

                                                     storage_key VARCHAR(700) NOT NULL,

                                                     mime_type VARCHAR(100) NOT NULL,

                                                     file_size_bytes BIGINT NOT NULL,

                                                     created_by_employee_id UUID NOT NULL
                                                         REFERENCES employees(id),

                                                     created_at TIMESTAMPTZ NOT NULL
                                                         DEFAULT NOW(),

                                                     CONSTRAINT chk_shift_patrol_checkpoint_attachment_size
                                                         CHECK (
                                                             file_size_bytes > 0
                                                             )
);

CREATE INDEX idx_shift_patrol_checkpoint_attachments_checkpoint
    ON shift_patrol_checkpoint_attachments (
                                            company_id,
                                            shift_id,
                                            shift_patrol_id,
                                            checkpoint_id,
                                            created_at
        );