-- Vxxx__create_employee_availability_exceptions.sql

CREATE TABLE employee_availability_exceptions (
                                                  id UUID PRIMARY KEY,

                                                  company_id UUID NOT NULL,
                                                  employee_id UUID NOT NULL,

                                                  date DATE NOT NULL,

                                                  available BOOLEAN NOT NULL,

                                                  start_time TIME NULL,
                                                  end_time TIME NULL,

                                                  created_at TIMESTAMP NOT NULL,
                                                  updated_at TIMESTAMP NOT NULL,

                                                  CONSTRAINT employee_availability_exceptions_valid_time
                                                      CHECK (
                                                          (
                                                              available = FALSE
                                                                  AND start_time IS NULL
                                                                  AND end_time IS NULL
                                                              )
                                                              OR
                                                          (
                                                              available = TRUE
                                                                  AND start_time IS NOT NULL
                                                                  AND end_time IS NOT NULL
                                                                  AND start_time < end_time
                                                              )
                                                          )
);

CREATE INDEX idx_employee_availability_exceptions_company_employee
    ON employee_availability_exceptions (
                                         company_id,
                                         employee_id
        );

CREATE INDEX idx_employee_availability_exceptions_employee_date
    ON employee_availability_exceptions (
                                         employee_id,
                                         date
        );