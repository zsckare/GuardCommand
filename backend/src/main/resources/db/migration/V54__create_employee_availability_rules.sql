-- Vxxx__create_employee_availability_rules.sql

CREATE TABLE employee_availability_rules (
                                             id UUID PRIMARY KEY,

                                             company_id UUID NOT NULL,
                                             employee_id UUID NOT NULL,

                                             day_of_week VARCHAR(16) NOT NULL,

                                             start_time TIME NOT NULL,
                                             end_time TIME NOT NULL,

                                             created_at TIMESTAMP NOT NULL,
                                             updated_at TIMESTAMP NOT NULL,

                                             CONSTRAINT employee_availability_rules_valid_time
                                                 CHECK (start_time < end_time)
);

CREATE INDEX idx_employee_availability_rules_company_employee
    ON employee_availability_rules (
                                    company_id,
                                    employee_id
        );

CREATE INDEX idx_employee_availability_rules_employee_day
    ON employee_availability_rules (
                                    employee_id,
                                    day_of_week
        );