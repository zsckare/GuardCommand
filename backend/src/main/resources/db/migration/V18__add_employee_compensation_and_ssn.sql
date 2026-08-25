ALTER TABLE employees
    ADD COLUMN pay_type VARCHAR(20);

ALTER TABLE employees
    ADD COLUMN salary_amount NUMERIC(12, 2);

ALTER TABLE employees
    ADD COLUMN pay_frequency VARCHAR(20);

ALTER TABLE employees
    ADD COLUMN hourly_rate NUMERIC(12, 2);

ALTER TABLE employees
    ADD COLUMN ssn_encrypted TEXT;

ALTER TABLE employees
    ADD COLUMN ssn_last4 VARCHAR(4);

ALTER TABLE employees
    ADD CONSTRAINT chk_employee_pay_type
        CHECK (
            pay_type IS NULL
                OR pay_type IN ('SALARY', 'HOURLY')
            );

ALTER TABLE employees
    ADD CONSTRAINT chk_employee_pay_frequency
        CHECK (
            pay_frequency IS NULL
                OR pay_frequency IN (
                                     'DAILY',
                                     'WEEKLY',
                                     'BIWEEKLY',
                                     'MONTHLY'
                )
            );

ALTER TABLE employees
    ADD CONSTRAINT chk_employee_compensation
        CHECK (
            (
                pay_type IS NULL
                    AND salary_amount IS NULL
                    AND pay_frequency IS NULL
                    AND hourly_rate IS NULL
                )
                OR
            (
                pay_type = 'SALARY'
                    AND salary_amount IS NOT NULL
                    AND salary_amount >= 0
                    AND pay_frequency IS NOT NULL
                    AND hourly_rate IS NULL
                )
                OR
            (
                pay_type = 'HOURLY'
                    AND hourly_rate IS NOT NULL
                    AND hourly_rate >= 0
                    AND salary_amount IS NULL
                    AND pay_frequency IS NULL
                )
            );

ALTER TABLE employees
    ADD CONSTRAINT chk_employee_ssn_last4
        CHECK (
            ssn_last4 IS NULL
                OR ssn_last4 ~ '^[0-9]{4}$'
    );