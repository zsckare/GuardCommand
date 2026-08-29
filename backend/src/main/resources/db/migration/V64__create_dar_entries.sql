/*
 * Daily Activity Report (DAR)
 *
 * Entries belong to one concrete Shift and employee. Evidence is stored
 * outside PostgreSQL; the database only stores immutable attachment metadata.
 */

CREATE TABLE dar_entries (
                             id UUID PRIMARY KEY,
                             company_id UUID NOT NULL REFERENCES companies(id),
                             shift_id UUID NOT NULL REFERENCES shifts(id),
                             employee_id UUID NOT NULL REFERENCES employees(id),

                             activity_type VARCHAR(40) NOT NULL,
                             priority VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
                             occurred_at TIMESTAMPTZ NOT NULL,
                             notes TEXT NOT NULL,

                             created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                             updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                             CONSTRAINT chk_dar_activity_type CHECK (
                                 activity_type IN (
                                                   'GENERAL',
                                                   'PATROL',
                                                   'OBSERVATION',
                                                   'VISITOR',
                                                   'DELIVERY',
                                                   'ACCESS_CONTROL',
                                                   'OPENING',
                                                   'CLOSING',
                                                   'BREAK',
                                                   'OTHER'
                                     )
                                 ),

                             CONSTRAINT chk_dar_priority CHECK (
                                 priority IN ('NORMAL', 'IMPORTANT')
                                 )
);

CREATE INDEX idx_dar_entries_shift_occurred
    ON dar_entries(shift_id, occurred_at DESC);

CREATE INDEX idx_dar_entries_company_shift
    ON dar_entries(company_id, shift_id);


CREATE TABLE dar_entry_attachments (
                                       id UUID PRIMARY KEY,
                                       company_id UUID NOT NULL REFERENCES companies(id),
                                       shift_id UUID NOT NULL REFERENCES shifts(id),
                                       dar_entry_id UUID NOT NULL
                                           REFERENCES dar_entries(id)
                                               ON DELETE CASCADE,

                                       attachment_type VARCHAR(20) NOT NULL,
                                       original_file_name VARCHAR(255) NOT NULL,
                                       storage_key VARCHAR(700) NOT NULL UNIQUE,
                                       mime_type VARCHAR(100) NOT NULL,
                                       file_size_bytes BIGINT NOT NULL,

                                       created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                       CONSTRAINT chk_dar_attachment_type CHECK (
                                           attachment_type IN ('PHOTO', 'FILE')
                                           ),

                                       CONSTRAINT chk_dar_attachment_size CHECK (
                                           file_size_bytes > 0
                                           )
);

CREATE INDEX idx_dar_attachments_entry
    ON dar_entry_attachments(dar_entry_id);

CREATE INDEX idx_dar_attachments_shift
    ON dar_entry_attachments(shift_id);
