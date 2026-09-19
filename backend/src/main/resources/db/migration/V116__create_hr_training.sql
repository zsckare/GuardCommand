-- GuardCommand - HR / Training

CREATE TABLE training_courses (
                                  id UUID PRIMARY KEY,
                                  company_id UUID NOT NULL REFERENCES companies(id),
                                  code VARCHAR(50) NOT NULL,
                                  name VARCHAR(200) NOT NULL,
                                  description TEXT NULL,
                                  validity_days INTEGER NULL,
                                  warning_days_before_expiration INTEGER NOT NULL DEFAULT 30,
                                  active BOOLEAN NOT NULL DEFAULT TRUE,
                                  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                  CONSTRAINT uq_training_course_code UNIQUE (company_id, code),
                                  CONSTRAINT chk_training_validity_days CHECK (validity_days IS NULL OR validity_days > 0),
                                  CONSTRAINT chk_training_warning_days CHECK (warning_days_before_expiration BETWEEN 0 AND 3650)
);

CREATE TABLE training_employee_assignments (
                                               id UUID PRIMARY KEY,
                                               company_id UUID NOT NULL REFERENCES companies(id),
                                               employee_id UUID NOT NULL REFERENCES employees(id),
                                               course_id UUID NOT NULL REFERENCES training_courses(id),
                                               assigned_date DATE NOT NULL DEFAULT CURRENT_DATE,
                                               due_date DATE NULL,
                                               started_date DATE NULL,
                                               completed_date DATE NULL,
                                               expiration_date DATE NULL,
                                               status VARCHAR(20) NOT NULL DEFAULT 'ASSIGNED',
                                               score NUMERIC(6,2) NULL,
                                               provider VARCHAR(250) NULL,
                                               notes TEXT NULL,
                                               storage_key VARCHAR(1000) NULL,
                                               original_file_name VARCHAR(500) NULL,
                                               content_type VARCHAR(150) NULL,
                                               created_by_employee_id UUID NOT NULL REFERENCES employees(id),
                                               created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                               updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                               CONSTRAINT chk_training_assignment_status CHECK (status IN ('ASSIGNED','IN_PROGRESS','COMPLETED','WAIVED')),
                                               CONSTRAINT chk_training_assignment_score CHECK (score IS NULL OR (score >= 0 AND score <= 100)),
                                               CONSTRAINT chk_training_assignment_dates CHECK (
                                                   (due_date IS NULL OR due_date >= assigned_date) AND
                                                   (completed_date IS NULL OR completed_date >= assigned_date) AND
                                                   (expiration_date IS NULL OR completed_date IS NULL OR expiration_date >= completed_date)
                                                   )
);
CREATE INDEX idx_training_assignment_employee ON training_employee_assignments(company_id, employee_id);
CREATE INDEX idx_training_assignment_course ON training_employee_assignments(company_id, course_id);
CREATE INDEX idx_training_assignment_expiration ON training_employee_assignments(company_id, expiration_date) WHERE expiration_date IS NOT NULL;

CREATE TABLE training_assignment_requirements (
                                                  id UUID PRIMARY KEY,
                                                  company_id UUID NOT NULL REFERENCES companies(id),
                                                  course_id UUID NOT NULL REFERENCES training_courses(id),
                                                  location_id UUID NULL REFERENCES locations(id) ON DELETE CASCADE,
                                                  site_id UUID NULL REFERENCES sites(id) ON DELETE CASCADE,
                                                  requirement_level VARCHAR(20) NOT NULL DEFAULT 'REQUIRED',
                                                  created_by_employee_id UUID NOT NULL REFERENCES employees(id),
                                                  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                                  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                                  CONSTRAINT chk_training_requirement_scope CHECK (location_id IS NOT NULL OR site_id IS NOT NULL),
                                                  CONSTRAINT chk_training_requirement_level CHECK (requirement_level IN ('REQUIRED','OPTIONAL'))
);
CREATE UNIQUE INDEX uq_training_requirement_location
    ON training_assignment_requirements(company_id, course_id, location_id)
    WHERE site_id IS NULL AND location_id IS NOT NULL;
CREATE UNIQUE INDEX uq_training_requirement_site
    ON training_assignment_requirements(company_id, course_id, site_id)
    WHERE site_id IS NOT NULL;

INSERT INTO permissions (id, code, name, description, module) VALUES
                                                                  (gen_random_uuid(), 'training.view', 'View Training', 'View courses, employee training, requirements and training dashboard.', 'training'),
                                                                  (gen_random_uuid(), 'training.manage', 'Manage Training', 'Create courses, assign and complete employee training, manage requirements and evidence.', 'training')
    ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p
WHERE r.name IN ('TENANT_ADMINISTRATOR', 'Administrator')
  AND p.code IN ('training.view', 'training.manage')
    ON CONFLICT DO NOTHING;
