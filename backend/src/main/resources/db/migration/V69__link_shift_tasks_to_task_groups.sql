/*
 * Shift Task Group assignments + operational snapshot provenance.
 *
 * A Task Group is only a reusable definition. Assigning it to a Shift creates
 * immutable task-definition snapshots in shift_tasks so historical records do
 * not change when the Client catalog/group is edited later.
 */
ALTER TABLE shift_tasks
    ADD COLUMN source_task_catalog_id UUID
        REFERENCES client_task_catalog(id),
    ADD COLUMN source_task_group_id UUID
        REFERENCES client_task_groups(id),
    ADD COLUMN required BOOLEAN NOT NULL DEFAULT TRUE;

CREATE INDEX idx_shift_tasks_source_group
    ON shift_tasks(company_id, shift_id, source_task_group_id);

CREATE TABLE shift_task_group_assignments (
                                              id UUID PRIMARY KEY,
                                              company_id UUID NOT NULL REFERENCES companies(id),
                                              shift_id UUID NOT NULL REFERENCES shifts(id) ON DELETE CASCADE,
                                              task_group_id UUID NOT NULL REFERENCES client_task_groups(id),

                                              assigned_by_employee_id UUID NOT NULL REFERENCES employees(id),
                                              assigned_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                              CONSTRAINT uq_shift_task_group_assignment
                                                  UNIQUE (shift_id, task_group_id)
);

CREATE INDEX idx_shift_task_group_assignments_shift
    ON shift_task_group_assignments(company_id, shift_id);
