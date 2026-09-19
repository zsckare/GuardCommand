ALTER TABLE employees ADD COLUMN IF NOT EXISTS hire_date DATE;
ALTER TABLE employees ADD COLUMN IF NOT EXISTS termination_date DATE;
ALTER TABLE employees ADD COLUMN IF NOT EXISTS job_title VARCHAR(150);

CREATE TABLE hr_emergency_contacts (
                                       id UUID PRIMARY KEY, company_id UUID NOT NULL REFERENCES companies(id), employee_id UUID NOT NULL REFERENCES employees(id) ON DELETE CASCADE,
                                       name VARCHAR(200) NOT NULL, relationship VARCHAR(100), phone VARCHAR(50) NOT NULL, alternate_phone VARCHAR(50), email VARCHAR(320), is_primary BOOLEAN NOT NULL DEFAULT FALSE, notes TEXT,
                                       created_by_employee_id UUID NOT NULL REFERENCES employees(id), created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW());
CREATE INDEX idx_hr_emergency_contacts_employee ON hr_emergency_contacts(company_id,employee_id);

CREATE TABLE hr_employee_documents (
                                       id UUID PRIMARY KEY, company_id UUID NOT NULL REFERENCES companies(id), employee_id UUID NOT NULL REFERENCES employees(id) ON DELETE CASCADE,
                                       category VARCHAR(40) NOT NULL, title VARCHAR(250) NOT NULL, description TEXT, issued_date DATE, signed_date DATE, expiration_date DATE,
                                       storage_key VARCHAR(1000) NOT NULL, original_file_name VARCHAR(500) NOT NULL, content_type VARCHAR(150), archived BOOLEAN NOT NULL DEFAULT FALSE,
                                       created_by_employee_id UUID NOT NULL REFERENCES employees(id), created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                       CONSTRAINT chk_hr_document_category CHECK(category IN ('EMPLOYMENT_CONTRACT','IDENTIFICATION','SIGNED_POLICY','TAX_PAYROLL','CERTIFICATION','OTHER')));
CREATE INDEX idx_hr_documents_employee ON hr_employee_documents(company_id,employee_id);
CREATE INDEX idx_hr_documents_expiration ON hr_employee_documents(company_id,expiration_date) WHERE expiration_date IS NOT NULL AND archived=FALSE;

CREATE TABLE hr_employment_history (
                                       id UUID PRIMARY KEY, company_id UUID NOT NULL REFERENCES companies(id), employee_id UUID NOT NULL REFERENCES employees(id) ON DELETE CASCADE,
                                       event_type VARCHAR(40) NOT NULL, effective_date DATE NOT NULL, previous_value TEXT, new_value TEXT, reason TEXT, notes TEXT,
                                       created_by_employee_id UUID NOT NULL REFERENCES employees(id), created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                       CONSTRAINT chk_hr_employment_event CHECK(event_type IN ('HIRED','POSITION_CHANGED','BRANCH_CHANGED','STATUS_CHANGED','COMPENSATION_CHANGED','LEAVE_STARTED','LEAVE_ENDED','TERMINATED','REHIRED','OTHER')));
CREATE INDEX idx_hr_employment_history_employee ON hr_employment_history(company_id,employee_id,effective_date DESC);

CREATE TABLE hr_employee_notes (
                                   id UUID PRIMARY KEY, company_id UUID NOT NULL REFERENCES companies(id), employee_id UUID NOT NULL REFERENCES employees(id) ON DELETE CASCADE,
                                   category VARCHAR(40) NOT NULL DEFAULT 'GENERAL', note TEXT NOT NULL, created_by_employee_id UUID NOT NULL REFERENCES employees(id), created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW());
CREATE INDEX idx_hr_employee_notes_employee ON hr_employee_notes(company_id,employee_id,created_at DESC);

CREATE TABLE hr_corrective_actions (
                                       id UUID PRIMARY KEY, company_id UUID NOT NULL REFERENCES companies(id), employee_id UUID NOT NULL REFERENCES employees(id) ON DELETE CASCADE,
                                       action_type VARCHAR(40) NOT NULL, incident_date DATE, action_date DATE NOT NULL, status VARCHAR(30) NOT NULL DEFAULT 'OPEN', description TEXT NOT NULL, corrective_plan TEXT,
                                       acknowledged BOOLEAN NOT NULL DEFAULT FALSE, acknowledged_date DATE, storage_key VARCHAR(1000), original_file_name VARCHAR(500), content_type VARCHAR(150),
                                       created_by_employee_id UUID NOT NULL REFERENCES employees(id), created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                       CONSTRAINT chk_hr_corrective_type CHECK(action_type IN ('VERBAL_WARNING','WRITTEN_WARNING','FINAL_WARNING','SUSPENSION','OTHER')),
                                       CONSTRAINT chk_hr_corrective_status CHECK(status IN ('OPEN','ACKNOWLEDGED','CLOSED')));
CREATE INDEX idx_hr_corrective_employee ON hr_corrective_actions(company_id,employee_id,action_date DESC);

INSERT INTO permissions(id,code,name,description,module) VALUES
                                                             (gen_random_uuid(),'hr.dashboard.view','View HR Dashboard','View HR workforce dashboard.','hr'),
                                                             (gen_random_uuid(),'hr.documents.view','View Employee Documents','View employee HR documents.','hr'),
                                                             (gen_random_uuid(),'hr.documents.manage','Manage Employee Documents','Upload and archive employee HR documents.','hr'),
                                                             (gen_random_uuid(),'hr.emergency_contacts.view','View Emergency Contacts','View employee emergency contacts.','hr'),
                                                             (gen_random_uuid(),'hr.emergency_contacts.manage','Manage Emergency Contacts','Manage employee emergency contacts.','hr'),
                                                             (gen_random_uuid(),'hr.employment_history.view','View Employment History','View employee employment history.','hr'),
                                                             (gen_random_uuid(),'hr.employment_history.manage','Manage Employment History','Record employee employment history.','hr'),
                                                             (gen_random_uuid(),'hr.notes.view','View HR Notes','View confidential HR notes.','hr'),
                                                             (gen_random_uuid(),'hr.notes.manage','Manage HR Notes','Create and update confidential HR notes.','hr'),
                                                             (gen_random_uuid(),'hr.corrective_actions.view','View Corrective Actions','View employee corrective actions.','hr'),
                                                             (gen_random_uuid(),'hr.corrective_actions.manage','Manage Corrective Actions','Manage employee corrective actions.','hr') ON CONFLICT DO NOTHING;
INSERT INTO role_permissions(role_id,permission_id) SELECT r.id,p.id FROM roles r CROSS JOIN permissions p WHERE r.name IN('TENANT_ADMINISTRATOR','Administrator') AND p.code LIKE 'hr.%' ON CONFLICT DO NOTHING;
