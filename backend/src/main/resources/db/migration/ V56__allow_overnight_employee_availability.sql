-- Vxxx__allow_overnight_employee_availability.sql

ALTER TABLE employee_availability_rules
DROP CONSTRAINT IF EXISTS
        employee_availability_rules_valid_time;

ALTER TABLE employee_availability_rules
    ADD CONSTRAINT employee_availability_rules_valid_time
        CHECK (start_time <> end_time);


ALTER TABLE employee_availability_exceptions
DROP CONSTRAINT IF EXISTS
        employee_availability_exceptions_valid_time;

ALTER TABLE employee_availability_exceptions
    ADD CONSTRAINT employee_availability_exceptions_valid_time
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
                    AND start_time <> end_time
                )
            );