CREATE TABLE break_types (
                             id UUID PRIMARY KEY,

                             company_id UUID NOT NULL,

                             code VARCHAR(50) NOT NULL,
                             name VARCHAR(100) NOT NULL,

                             payroll_treatment VARCHAR(20) NOT NULL,
                             billing_treatment VARCHAR(20) NOT NULL,

                             default_duration_minutes INTEGER,

                             status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',

                             created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                             updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                             CONSTRAINT fk_break_types_company
                                 FOREIGN KEY (company_id)
                                     REFERENCES companies(id),

                             CONSTRAINT uq_break_types_company_code
                                 UNIQUE (
                                         company_id,
                                         code
                                     ),

                             CONSTRAINT chk_break_types_payroll_treatment
                                 CHECK (
                                     payroll_treatment IN (
                                                           'NONE',
                                                           'BASE',
                                                           'WORK'
                                         )
                                     ),

                             CONSTRAINT chk_break_types_billing_treatment
                                 CHECK (
                                     billing_treatment IN (
                                                           'NONE',
                                                           'BASE',
                                                           'WORK'
                                         )
                                     ),

                             CONSTRAINT chk_break_types_status
                                 CHECK (
                                     status IN (
                                                'ACTIVE',
                                                'INACTIVE'
                                         )
                                     ),

                             CONSTRAINT chk_break_types_duration
                                 CHECK (
                                     default_duration_minutes IS NULL
                                         OR default_duration_minutes > 0
                                     )
);