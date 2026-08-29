/*
 * Shift Tasks / Checklists V1
 *
 * Tasks are assigned directly to one Shift. Completion is performed by the
 * employee assigned to that published Shift while actively clocked in.
 */
CREATE TABLE shift_tasks (
                             id UUID PRIMARY KEY,
                             company_id UUID NOT NULL REFERENCES companies(id),
                             shift_id UUID NOT NULL REFERENCES shifts(id) ON DELETE CASCADE,

                             title VARCHAR(200) NOT NULL,
                             instructions TEXT,
                             sort_order INTEGER NOT NULL DEFAULT 0,
                             due_at TIMESTAMPTZ,

                             status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
                             completed_at TIMESTAMPTZ,
                             completed_by_employee_id UUID REFERENCES employees(id),

                             created_by_employee_id UUID NOT NULL REFERENCES employees(id),
                             updated_by_employee_id UUID NOT NULL REFERENCES employees(id),
                             created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                             updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                             CONSTRAINT chk_shift_task_status CHECK (
                                 status IN ('PENDING', 'COMPLETED')
                                 ),

                             CONSTRAINT chk_shift_task_completion CHECK (
                                 (
                                     status = 'PENDING'
                                         AND completed_at IS NULL
                                         AND completed_by_employee_id IS NULL
                                     )
                                     OR
                                 (
                                     status = 'COMPLETED'
                                         AND completed_at IS NOT NULL
                                         AND completed_by_employee_id IS NOT NULL
                                     )
                                 )
);

CREATE INDEX idx_shift_tasks_shift_sort
    ON shift_tasks(shift_id, sort_order, created_at);

CREATE INDEX idx_shift_tasks_company_shift
    ON shift_tasks(company_id, shift_id);
