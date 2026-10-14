import {
  createBrowserRouter,
} from 'react-router-dom'

import { PermissionRoute } from '../auth/components/PermissionRoute'
import { ProtectedRoute } from '../auth/components/ProtectedRoute'
import { LoginPage } from '../auth/pages/LoginPage'

import { CompaniesPage } from '../companies/pages/CompaniesPage'
import { CreateCompanyPage } from '../companies/pages/CreateCompanyPage'
import { CompanyDetailPage } from '../companies/pages/CompanyDetailPage'

import { EmployeesPage } from '../employees/pages/EmployeesPage'
import { CreateEmployeePage } from '../employees/pages/CreateEmployeePage'
import { EmployeeDetailPage } from '../employees/pages/EmployeeDetailPage'
import { EditEmployeePage } from '../employees/pages/EditEmployeePage'

import { RolesPage } from '../roles/pages/RolesPage'
import { CreateRolePage } from '../roles/pages/CreateRolePage'
import { RoleDetailPage } from '../roles/pages/RoleDetailPage'

import { ClientsPage } from '../clients/pages/ClientsPage'
import { CreateClientPage } from '../clients/pages/CreateClientPage'
import { ClientDetailPage } from '../clients/pages/ClientDetailPage'
import { EditClientPage } from '../clients/pages/EditClientPage'

import { CreateLocationPage } from '../locations/pages/CreateLocationPage'
import { LocationDetailPage } from '../locations/pages/LocationDetailPage'
import { EditLocationPage } from '../locations/pages/EditLocationPage'

import { AppLayout } from '../layout/AppLayout'

import { ForbiddenPage } from './ForbiddenPage'
import { LandingPage } from './LandingPage'
import { HomePage } from '@/dashboard/pages/HomePage'
import { SiteDetailPage } from '@/sites/pages/SiteDetailPage'
import { EditSitePage } from '@/sites/pages/EditSitePage'
import { CreateSitePage } from '@/sites/pages/CreateSitePage'
import { HolidaysPage } from '../payroll/holidays/pages/HolidaysPage'
import { CreateHolidayPage } from '@/payroll/holidays/pages/CreateHolidayPage'
import { EditHolidayPage } from '@/payroll/holidays/pages/EditHolidayPage'
import { CreateContractPage } from '../contracts/pages/CreateContractPage'
import { BranchesPage } from '../branches/pages/BranchesPage'
import { CreateBranchPage } from '../branches/pages/CreateBranchPage'
import { EditBranchPage } from '../branches/pages/EditBranchPage'
import { ContractVersionPage } from '@/contracts/pages/ContractVersionPage'
import { EditContractVersionPage } from '@/contracts/pages/EditContractVersionPage'

import {
  OvertimeSettingsPage,
} from '@/payroll/overtime/pages/OvertimeSettingsPage'

import {
  EditOvertimeSettingsPage,
} from '@/payroll/overtime/pages/EditOvertimeSettingsPage'
import { ScheduleSettingsPage } from '@/schedule/settings/pages/ScheduleSettingsPage'
import { SchedulePage } from '@/schedule/pages/SchedulePage'
import { ShiftActivityPage } from '@/operations/shift-activity/pages/ShiftActivityPage'
import { ShiftActivityDetailPage } from '@/operations/shift-activity/pages/ShiftActivityDetailPage'
import { LiveOperationsPage } from '@/operations/live/pages/LiveOperationsPage' 
import { CoveragePage } from '@/operations/coverage/pages/CoveragePage'
import { TimesheetsPage } from '@/payroll/timekeeping/pages/TimesheetsPage'
import { TimeAttendanceDashboardPage } from '@/payroll/timekeeping/pages/TimeAttendanceDashboardPage'
import { TimeOffPage } from '@/time-off/pages/TimeOffPage'
import { NotificationsPage } from '@/notifications/pages/NotificationsPage'
import { AuditLogPage } from '@/audit-log/pages/AuditLogPage'
import { AdditionalItemsPage } from '@/additional-items/pages/AdditionalItemsPage'
import { CreateAdditionalItemPage } from '@/additional-items/pages/CreateAdditionalItemPage'
import { EditAdditionalItemPage } from '@/additional-items/pages/EditAdditionalItemPage'
import { InvoicesPage } from '@/billing/pages/InvoicesPage'
import { InvoiceGeneratorPage } from '@/billing/pages/InvoiceGeneratorPage'
import { InvoiceDetailPage } from '@/billing/pages/InvoiceDetailPage'
import { AccountsReceivablePage } from '@/billing/pages/AccountsReceivablePage'
import { BillingSettingsPage } from '@/billing/pages/BillingSettingsPage'
import { InvoiceRunDetailPage } from '@/billing/pages/InvoiceRunDetailPage'
import { PayPeriodsPage } from '@/payroll/core/pages/PayPeriodsPage'
import { PayrollRunsPage } from '@/payroll/core/pages/PayrollRunsPage'
import { PayrollRunDetailPage } from '@/payroll/core/pages/PayrollRunDetailPage'
import { EmployeePayRatesPage } from '@/payroll/core/pages/EmployeePayRatesPage'
import { ComplianceDashboardPage } from '@/compliance/pages/ComplianceDashboardPage'
import { CredentialTypesPage } from '@/compliance/pages/CredentialTypesPage'
import { EmployeeCredentialsPage } from '@/compliance/pages/EmployeeCredentialsPage'
import { ComplianceRequirementsPage } from '@/compliance/pages/ComplianceRequirementsPage'
import { TrainingDashboardPage } from '@/training/pages/TrainingDashboardPage'
import { TrainingCoursesPage } from '@/training/pages/TrainingCoursesPage'
import { TrainingRequirementsPage } from '@/training/pages/TrainingRequirementsPage'
import { EmployeeTrainingPage } from '@/training/pages/EmployeeTrainingPage'
import { OpenShiftRequestsPage } from '@/self-service/pages/OpenShiftRequestsPage'
import { ShiftSwapsPage } from '@/self-service/pages/ShiftSwapsPage'
import { ProfitabilityPage } from '@/analytics/pages/ProfitabilityPage' 
import { ClientPortalAuthRoot } from '@/client-portal/auth/ClientPortalAuthRoot'
import { ClientPortalProtectedRoute } from '@/client-portal/auth/ClientPortalProtectedRoute'
import { ClientPortalLoginPage } from '@/client-portal/pages/ClientPortalLoginPage'
import { ClientPortalLayout } from '@/client-portal/layout/ClientPortalLayout'
import {
  ClientPortalDashboardPage,
  ClientPortalSchedulePage,
  ClientPortalLivePage,
  ClientPortalDarPage,
  ClientPortalIncidentsPage,
  ClientPortalPatrolsPage,
  ClientPortalPostOrdersPage,
  ClientPortalInvoicesPage,
  ClientPortalDocumentsPage,
} from '@/client-portal/pages/ClientPortalPages'
import { CommandCenterPage } from '@/operations/command-center/pages/CommandCenterPage'
import { ReportsPage } from '@/reports/pages/ReportsPage'
import { EmployeeHrPage } from '@/hr/pages/EmployeeHrPage'
import { HrDashboardPage } from '@/hr/pages/HrDashboardPage'


export const router =
  createBrowserRouter([
    { path: '/', element: <LandingPage /> },
    {
      path: '/login',
      element: <LoginPage />,
    },


    {
      element: <ClientPortalAuthRoot />,
      children: [
        {
          path: '/portal/login',
          element: <ClientPortalLoginPage />,
        },
        {
          element: <ClientPortalProtectedRoute />,
          children: [
            {
              element: <ClientPortalLayout />,
              children: [
                {
                  path: '/portal',
                  element: <ClientPortalDashboardPage />,
                },
                {
                  path: '/portal/schedule',
                  element: <ClientPortalSchedulePage />,
                },
                {
                  path: '/portal/live',
                  element: <ClientPortalLivePage />,
                },
                {
                  path: '/portal/dar',
                  element: <ClientPortalDarPage />,
                },
                {
                  path: '/portal/incidents',
                  element: <ClientPortalIncidentsPage />,
                },
                {
                  path: '/portal/patrols',
                  element: <ClientPortalPatrolsPage />,
                },
                {
                  path: '/portal/post-orders',
                  element: <ClientPortalPostOrdersPage />,
                },
                {
                  path: '/portal/invoices',
                  element: <ClientPortalInvoicesPage />,
                },
                {
                  path: '/portal/documents',
                  element: <ClientPortalDocumentsPage />,
                },
              ],
            },
          ],
        },
      ],
    },

    {
      path: '/forbidden',
      element: <ForbiddenPage />,
    },

    {
      element: <ProtectedRoute />,

      children: [
        {
          element: <AppLayout />,

          children: [
            {
              path: '/dashboard',
              element: <HomePage />,
            },

            {
              path: '/notifications',
              element: <NotificationsPage />,
            },

            /*
             * Companies
             */

            {
              element: (
                <PermissionRoute
                  permission="platform.company.view"
                />
              ),

              children: [
                {
                  path: '/companies',
                  element: <CompaniesPage />,
                },

                {
                  path: '/companies/:companyId',
                  element: <CompanyDetailPage />,
                },
              ],
            },

            {
              element: (
                <PermissionRoute
                  permission="platform.company.create"
                />
              ),

              children: [
                {
                  path: '/companies/new',
                  element: <CreateCompanyPage />,
                },
              ],
            },

            /*
             * Employees - View
             */

            {
              element: (
                <PermissionRoute
                  permission="employee.view"
                />
              ),

              children: [
                {
                  path: '/employees',
                  element: <EmployeesPage />,
                },

                {
                  path: '/employees/:employeeId',
                  element: <EmployeeDetailPage />,
                },
              ],
            },

            /*
             * Employees - Create
             */

            {
              element: (
                <PermissionRoute
                  permission="employee.create"
                />
              ),

              children: [
                {
                  path: '/employees/new',
                  element: <CreateEmployeePage />,
                },
              ],
            },

            /*
             * Employees - Update
             */

            {
              element: (
                <PermissionRoute
                  permission="employee.update"
                />
              ),

              children: [
                {
                  path: '/employees/:employeeId/edit',
                  element: <EditEmployeePage />,
                },
              ],
            },

            /*
             * Time Off
             */

            {
              element: (
                <PermissionRoute
                  permission="timeoff.view"
                />
              ),

              children: [
                {
                  path: '/time-off',
                  element: <TimeOffPage />,
                },
              ],
            },

            /*
             * Global Audit Log
             */

            {
              element: (
                <PermissionRoute
                  permission="audit.view"
                />
              ),

              children: [
                {
                  path: '/audit-log',
                  element: <AuditLogPage />,
                },
              ],
            },

            /*
             * Roles - View
             */

            {
              element: (
                <PermissionRoute
                  permission="role.view"
                />
              ),

              children: [
                {
                  path: '/roles',
                  element: <RolesPage />,
                },

                {
                  path: '/roles/:roleId',
                  element: <RoleDetailPage />,
                },
              ],
            },

            /*
             * Roles - Create
             */

            {
              element: (
                <PermissionRoute
                  permission="role.create"
                />
              ),

              children: [
                {
                  path: '/roles/new',
                  element: <CreateRolePage />,
                },
              ],
            },

            /*
             * Clients - View
             */

            {
              element: (
                <PermissionRoute
                  permission="client.view"
                />
              ),

              children: [
                {
                  path: '/clients',
                  element: <ClientsPage />,
                },

                {
                  path: '/clients/:clientId',
                  element: <ClientDetailPage />,
                },
              ],
            },

            /*
             * Clients - Create
             */

            {
              element: (
                <PermissionRoute
                  permission="client.create"
                />
              ),

              children: [
                {
                  path: '/clients/new',
                  element: <CreateClientPage />,
                },
              ],
            },

            /*
             * Clients - Update
             */

            {
              element: (
                <PermissionRoute
                  permission="client.update"
                />
              ),

              children: [
                {
                  path: '/clients/:clientId/edit',
                  element: <EditClientPage />,
                },
              ],
            },

            /*
             * Locations - View
             */

            {
              element: (
                <PermissionRoute
                  permission="location.view"
                />
              ),

              children: [
                {
                  path: '/locations/:locationId',
                  element: <LocationDetailPage />,
                },
              ],
            },

            /*
             * Locations - Create
             */

            {
              element: (
                <PermissionRoute
                  permission="location.create"
                />
              ),

              children: [
                {
                  path: '/clients/:clientId/locations/new',
                  element: <CreateLocationPage />,
                },
              ],
            },

            /*
             * Locations - Update
             */

            {
              element: (
                <PermissionRoute
                  permission="location.update"
                />
              ),

              children: [
                {
                  path: '/locations/:locationId/edit',
                  element: <EditLocationPage />,
                },
              ],
            },
            /*
             * Sites - View
             */

            {
              element: (
                <PermissionRoute
                  permission="site.view"
                />
              ),

              children: [
                {
                  path: '/sites/:siteId',
                  element: <SiteDetailPage />,
                },
              ],
            },

            /*
             * Sites - Create
             */

            {
              element: (
                <PermissionRoute
                  permission="site.create"
                />
              ),

              children: [
                {
                  path: '/locations/:locationId/sites/new',
                  element: <CreateSitePage />,
                },
              ],
            },

            /*
             * Sites - Update
             */

            {
              element: (
                <PermissionRoute
                  permission="site.update"
                />
              ),

              children: [
                {
                  path: '/sites/:siteId/edit',
                  element: <EditSitePage />,
                },
              ],
            },


            {
              element: (
                <PermissionRoute
                  permission="payroll.holiday.view"
                />
              ),

              children: [
                {
                  path: '/payroll/holidays',
                  element: <HolidaysPage />,
                },
              ],
            },
            {
              element: (
                <PermissionRoute
                  permission="payroll.holiday.create"
                />
              ),

              children: [
                {
                  path: '/payroll/holidays/new',
                  element: <CreateHolidayPage />,
                },
              ],
            },
            {
              element: (
                <PermissionRoute
                  permission="payroll.holiday.update"
                />
              ),

              children: [
                {
                  path: '/payroll/holidays/:holidayId/edit',
                  element: <EditHolidayPage />,
                },
              ],
            },

            /*
             * Billing / Invoices
             */

            {
              element: (
                <PermissionRoute
                  permission="billing.invoice.view"
                />
              ),

              children: [
                {
                  path: '/billing/invoices',
                  element: <InvoicesPage />,
                },

                {
                  path: '/billing/invoices/:invoiceId',
                  element: <InvoiceDetailPage />,
                },

                {
                  path: '/billing/invoice-runs/:runId',
                  element: <InvoiceRunDetailPage />,
                },
              ],
            },

            {
              element: (
                <PermissionRoute
                  permission="billing.payment.view"
                />
              ),

              children: [
                {
                  path: '/billing/accounts-receivable',
                  element: <AccountsReceivablePage />,
                },
              ],
            },

            {
              element: (
                <PermissionRoute
                  permission="billing.settings.view"
                />
              ),

              children: [
                {
                  path: '/billing/settings',
                  element: <BillingSettingsPage />,
                },
              ],
            },

            {
              element: (
                <PermissionRoute
                  permission="billing.invoice.generate"
                />
              ),

              children: [
                {
                  path: '/billing/invoices/generate',
                  element: <InvoiceGeneratorPage />,
                },
              ],
            },

            /*
             * Additional Items
             */
            {
              element: (
                <PermissionRoute permission="additionalitem.view" />
              ),
              children: [
                {
                  path: '/additional-items',
                  element: <AdditionalItemsPage />,
                },
              ],
            },
            {
              element: (
                <PermissionRoute permission="additionalitem.create" />
              ),
              children: [
                {
                  path: '/additional-items/new',
                  element: <CreateAdditionalItemPage />,
                },
              ],
            },
            {
              element: (
                <PermissionRoute permission="additionalitem.update" />
              ),
              children: [
                {
                  path: '/additional-items/:additionalItemId/edit',
                  element: <EditAdditionalItemPage />,
                },
              ],
            },

            {
              element: (
                <PermissionRoute
                  permission="contract.create"
                />
              ),
              children: [
                {
                  path: '/clients/:clientId/contracts/new',
                  element: <CreateContractPage />,
                },
              ],
            },
            {
              element: (
                <PermissionRoute
                  permission="contract.update"
                />
              ),
              children: [
                {
                  path: '/clients/:clientId/contracts/:contractId/versions/:versionId/edit',
                  element: <EditContractVersionPage />,
                },
              ],
            },
            {
              element: (
                <PermissionRoute
                  permission="contract.view"
                />
              ),
              children: [
                {
                  path: '/clients/:clientId/contracts/:contractId/versions/:versionId',
                  element: <ContractVersionPage />,
                },
              ],
            },
            {
              element: (
                <PermissionRoute
                  permission="branch.view"
                />
              ),
              children: [
                {
                  path: '/branches',
                  element: <BranchesPage />,
                },
              ],
            },
            {
              element: (
                <PermissionRoute
                  permission="branch.create"
                />
              ),
              children: [
                {
                  path: '/branches/new',
                  element: <CreateBranchPage />,
                },
              ],
            },
            {
              element: (
                <PermissionRoute
                  permission="branch.update"
                />
              ),
              children: [
                {
                  path: '/branches/:branchId/edit',
                  element: <EditBranchPage />,
                },
              ],
            },

            {
              element: (
                <PermissionRoute
                  permission="payroll.overtime.view"
                />
              ),

              children: [
                {
                  path:
                    '/payroll/overtime-settings',

                  element:
                    <OvertimeSettingsPage />,
                },
              ],
            },

            {
              element: (
                <PermissionRoute
                  permission="payroll.overtime.update"
                />
              ),

              children: [
                {
                  path:
                    '/payroll/overtime-settings/:stateCode',

                  element:
                    <EditOvertimeSettingsPage />,
                },
              ],
            },

            {
              element: (
                <PermissionRoute
                  permission="payroll.timekeeping.view"
                />
              ),

              children: [
                {
                  path: '/payroll/time-attendance',
                  element: <TimeAttendanceDashboardPage />,
                },
                {
                  path: '/payroll/timesheets',
                  element: <TimesheetsPage />,
                },
              ],
            },

            {
              element: (
                <PermissionRoute
                  permission="schedule.settings.view"
                />
              ),

              children: [
                {
                  path:
                    '/schedule/settings',

                  element:
                    <ScheduleSettingsPage />,
                },
              ],
            },

            /* Payroll Core */
            {
              element: <PermissionRoute permission="payroll.period.view" />,
              children: [
                { path: '/payroll/periods', element: <PayPeriodsPage /> },
              ],
            },
            {
              element: <PermissionRoute permission="payroll.run.view" />,
              children: [
                { path: '/payroll/runs', element: <PayrollRunsPage /> },
                { path: '/payroll/runs/:runId', element: <PayrollRunDetailPage /> },
              ],
            },
            {
              element: <PermissionRoute permission="payroll.rate.view" />,
              children: [
                { path: '/employees/:employeeId/pay-rates', element: <EmployeePayRatesPage /> },
              ],
            },

            /* Compliance */
            {
              element: <PermissionRoute permission="compliance.credential.view" />,
              children: [
                { path: '/compliance', element: <ComplianceDashboardPage /> },
                { path: '/compliance/credential-types', element: <CredentialTypesPage /> },
                { path: '/compliance/requirements', element: <ComplianceRequirementsPage /> },
                { path: '/employees/:employeeId/credentials', element: <EmployeeCredentialsPage /> },
              ],
            },

            /* Professional HR */
            {
              element: <PermissionRoute permission="hr.dashboard.view" />,
              children: [{ path: '/hr', element: <HrDashboardPage /> }],
            },
            {
              element: <PermissionRoute permission="employee.view" />,
              children: [{ path: '/employees/:employeeId/hr', element: <EmployeeHrPage /> }],
            },

            /* HR / Training */
            {
              element: <PermissionRoute permission="training.view" />,
              children: [
                { path: '/training', element: <TrainingDashboardPage /> },
                { path: '/training/courses', element: <TrainingCoursesPage /> },
                { path: '/training/requirements', element: <TrainingRequirementsPage /> },
                { path: '/employees/:employeeId/training', element: <EmployeeTrainingPage /> },
              ],
            },

            /* Employee self-service administration */
            {
              element: <PermissionRoute permission="schedule.open_shift.view" />,
              children: [
                { path: '/operations/open-shift-requests', element: <OpenShiftRequestsPage /> },
              ],
            },
            {
              element: <PermissionRoute permission="schedule.shift_swap.view" />,
              children: [
                { path: '/operations/shift-swaps', element: <ShiftSwapsPage /> },
              ],
            },

            /* Profitability */
            {
              element: <PermissionRoute permission="analytics.profitability.view" />,
              children: [
                { path: '/analytics/profitability', element: <ProfitabilityPage /> },
                { path: '/reports/operations', element: <ReportsPage kind="operations" /> },
                { path: '/reports/labor', element: <ReportsPage kind="labor" /> },
                { path: '/reports/billing', element: <ReportsPage kind="billing" /> },
                { path: '/reports/hr', element: <ReportsPage kind="hr" /> },
              ],
            },

            /**
 * Schedule 
 */
            {
              element: (
                <PermissionRoute
                  permission="operations.command_center.view"
                />
              ),
              children: [
                {
                  path: '/operations/command-center',
                  element: <CommandCenterPage />,
                },
              ],
            },

            {
              element: (
                <PermissionRoute
                  permission="schedule.view"
                />
              ),

              children: [
                {
                  path:
                    '/schedule',

                  element:
                    <SchedulePage />,

                },
                {
                  path: '/operations/live',
                  element: <LiveOperationsPage />,
                },
                {
                  path: '/operations/coverage',
                  element: <CoveragePage />,
                },
                {
                  path:
                    '/operations/shift-activity',

                  element:
                    <ShiftActivityPage />,
                },
                {
                  path:
                    '/operations/shift-activity/:shiftId',

                  element:
                    <ShiftActivityDetailPage />,
                },
              ],
            },



          ],
        },
      ],
    },
  ])