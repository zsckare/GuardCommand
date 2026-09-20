CREATE TABLE published_schedule_changes (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL REFERENCES companies(id),
    shift_id UUID NOT NULL REFERENCES shifts(id) ON DELETE CASCADE,
    changed_by_employee_id UUID NOT NULL REFERENCES employees(id),
    reason TEXT NOT NULL,
    previous_snapshot TEXT NOT NULL,
    new_snapshot TEXT NOT NULL,
    changed_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_published_schedule_changes_shift ON published_schedule_changes(company_id, shift_id, changed_at DESC);
