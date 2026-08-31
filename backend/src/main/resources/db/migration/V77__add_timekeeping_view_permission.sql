-- Adds the read-only Timekeeping permission.
--
-- Timekeeping exposes payroll-oriented attendance data and therefore must not
-- inherit Schedule visibility implicitly.
INSERT INTO permissions (
    id,
    code,
    name,
    description,
    module
)
VALUES (
           'f3d8d5a5-8c31-4a15-9d64-2df9d11b8f70',
           'payroll.timekeeping.view',
           'View Timekeeping',
           'View employee attendance and payroll time records.',
           'payroll'
       )
    ON CONFLICT (code) DO NOTHING;
