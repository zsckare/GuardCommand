INSERT INTO permissions (id, code, name, description, module)
VALUES
    (
        '00000000-0000-0000-0000-000000000003',
        'role.view',
        'View Roles',
        'Allows viewing company roles.',
        'authorization'
    ),
    (
        '00000000-0000-0000-0000-000000000004',
        'role.create',
        'Create Roles',
        'Allows creating company roles.',
        'authorization'
    ),
    (
        '00000000-0000-0000-0000-000000000005',
        'role.update',
        'Update Roles',
        'Allows updating company roles.',
        'authorization'
    ),
    (
        '00000000-0000-0000-0000-000000000006',
        'role.permissions.manage',
        'Manage Role Permissions',
        'Allows assigning permissions to roles.',
        'authorization'
    ),
    (
        '00000000-0000-0000-0000-000000000007',
        'employee.roles.manage',
        'Manage Employee Roles',
        'Allows assigning roles to employees.',
        'authorization'
    ),
    (
        '00000000-0000-0000-0000-000000000008',
        'permission.view',
        'View Permissions',
        'Allows viewing the system permission catalog.',
        'authorization'
    );