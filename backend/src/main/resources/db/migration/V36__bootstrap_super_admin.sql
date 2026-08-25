INSERT INTO employee_roles (
    employee_id,
    role_id
)
SELECT
    e.id,
    r.id
FROM employees e
         CROSS JOIN roles r
WHERE LOWER(e.email) =
      LOWER('admin@example.com')
  AND r.name = 'SUPER_ADMIN'
  AND r.scope = 'PLATFORM'
  AND r.company_id IS NULL
  AND NOT EXISTS (
    SELECT 1
    FROM employee_roles er
    WHERE er.employee_id = e.id
      AND er.role_id = r.id
);