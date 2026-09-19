INSERT INTO permissions (id,code,name,description,module) VALUES
                                                              (gen_random_uuid(),'reports.operations.view','View Operations Reports','View operational reporting and KPIs.','reports'),
                                                              (gen_random_uuid(),'reports.labor.view','View Labor Reports','View labor and payroll-hour reporting.','reports'),
                                                              (gen_random_uuid(),'reports.billing.view','View Billing Reports','View billing and financial reporting.','reports'),
                                                              (gen_random_uuid(),'reports.hr.view','View HR Reports','View compliance and training reporting.','reports') ON CONFLICT DO NOTHING;
INSERT INTO role_permissions(role_id,permission_id)
SELECT r.id,p.id FROM roles r CROSS JOIN permissions p WHERE r.name IN('TENANT_ADMINISTRATOR','Administrator') AND p.code LIKE 'reports.%.view' ON CONFLICT DO NOTHING;
