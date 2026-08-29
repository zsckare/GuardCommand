/*
 * Incident Reports V1
 *
 * Reports belong to one concrete Shift and employee. A report starts as DRAFT
 * and becomes immutable once SUBMITTED. Evidence bytes live outside PostgreSQL;
 * this schema stores only attachment metadata.
 */

CREATE TABLE incident_reports (
                                  id UUID PRIMARY KEY,
                                  company_id UUID NOT NULL REFERENCES companies(id),
                                  shift_id UUID NOT NULL REFERENCES shifts(id),
                                  employee_id UUID NOT NULL REFERENCES employees(id),

                                  incident_type VARCHAR(40) NOT NULL,
                                  severity VARCHAR(20) NOT NULL,
                                  status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',

                                  occurred_at TIMESTAMPTZ NOT NULL,
                                  location_details VARCHAR(500),
                                  persons_involved TEXT,
                                  description TEXT NOT NULL,
                                  action_taken TEXT,

                                  submitted_at TIMESTAMPTZ,
                                  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                  CONSTRAINT chk_incident_type CHECK (
                                      incident_type IN (
                                                        'SECURITY',
                                                        'THEFT',
                                                        'TRESPASS',
                                                        'MEDICAL',
                                                        'FIRE',
                                                        'PROPERTY_DAMAGE',
                                                        'SAFETY',
                                                        'DISTURBANCE',
                                                        'ACCESS_CONTROL',
                                                        'OTHER'
                                          )
                                      ),

                                  CONSTRAINT chk_incident_severity CHECK (
                                      severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')
                                      ),

                                  CONSTRAINT chk_incident_status CHECK (
                                      status IN ('DRAFT', 'SUBMITTED')
                                      ),

                                  CONSTRAINT chk_incident_submission CHECK (
                                      (status = 'DRAFT' AND submitted_at IS NULL)
                                          OR
                                      (status = 'SUBMITTED' AND submitted_at IS NOT NULL)
                                      )
);

CREATE INDEX idx_incident_reports_shift_occurred
    ON incident_reports(shift_id, occurred_at DESC);

CREATE INDEX idx_incident_reports_company_shift
    ON incident_reports(company_id, shift_id);

CREATE INDEX idx_incident_reports_employee_status
    ON incident_reports(employee_id, status);


CREATE TABLE incident_report_attachments (
                                             id UUID PRIMARY KEY,
                                             company_id UUID NOT NULL REFERENCES companies(id),
                                             shift_id UUID NOT NULL REFERENCES shifts(id),
                                             incident_report_id UUID NOT NULL
                                                 REFERENCES incident_reports(id)
                                                     ON DELETE CASCADE,

                                             attachment_type VARCHAR(20) NOT NULL,
                                             original_file_name VARCHAR(255) NOT NULL,
                                             storage_key VARCHAR(700) NOT NULL UNIQUE,
                                             mime_type VARCHAR(100) NOT NULL,
                                             file_size_bytes BIGINT NOT NULL,

                                             created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                             CONSTRAINT chk_incident_attachment_type CHECK (
                                                 attachment_type IN ('PHOTO', 'FILE')
                                                 ),

                                             CONSTRAINT chk_incident_attachment_size CHECK (
                                                 file_size_bytes > 0
                                                 )
);

CREATE INDEX idx_incident_attachments_report
    ON incident_report_attachments(incident_report_id);

CREATE INDEX idx_incident_attachments_shift
    ON incident_report_attachments(shift_id);
