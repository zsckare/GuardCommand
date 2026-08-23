INSERT INTO permissions (
    id,
    code,
    name,
    description,
    module
)
VALUES
    (
        '00000000-0000-0000-0000-000000000001',
        'employee.view',
        'View Employees',
        'Allows viewing employees.',
        'employee'
    ),
    (
        '00000000-0000-0000-0000-000000000002',
        'employee.create',
        'Create Employees',
        'Allows creating employees.',
        'employee'
    );