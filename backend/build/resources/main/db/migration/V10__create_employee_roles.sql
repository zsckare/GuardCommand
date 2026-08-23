CREATE TABLE employee_roles (
                                employee_id UUID NOT NULL,
                                role_id UUID NOT NULL,

                                CONSTRAINT fk_employee_roles_employee
                                    FOREIGN KEY (employee_id)
                                        REFERENCES employees(id),

                                CONSTRAINT fk_employee_roles_role
                                    FOREIGN KEY (role_id)
                                        REFERENCES roles(id),

                                PRIMARY KEY (employee_id, role_id)
);