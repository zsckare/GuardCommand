import {
  Building07,
  Calendar,
  ChevronDown,
  HomeLine,
  LogOut01,
  Settings04,
  User01,
  Wallet03,
} from '@untitledui/icons'
import { useState } from 'react'
import { NavLink } from 'react-router-dom'

import { useAuth } from '../auth/hooks/useAuth'

export function Sidebar() {
  const {
    user,
    logout,
    hasPermission,
  } = useAuth()

  const [
    payrollOpen,
    setPayrollOpen,
  ] = useState(false)
  const [operationsOpen, setOperationsOpen] = useState(true)
  const [billingOpen, setBillingOpen] = useState(true)
  const [companySettingsOpen, setCompanySettingsOpen] = useState(false)
  const [reportsOpen, setReportsOpen] = useState(true)
  const [hrOpen, setHrOpen] = useState(true)

  async function handleLogout() {
    await logout()

    window.location.href = '/login'
  }

  return (
    <aside className="flex min-h-screen w-72 shrink-0 flex-col border-r border-gray-200 bg-white">
      <div className="flex h-20 items-center px-6">
        <div className="flex items-center gap-3">
          <div className="flex size-9 items-center justify-center rounded-lg bg-gray-900 text-sm font-semibold text-white">
            GC
          </div>

          <div>
            <div className="text-base font-semibold text-gray-900">
              GuardCommand
            </div>

            <div className="text-xs text-gray-500">
              Security Operations
            </div>
          </div>
        </div>
      </div>

      <div className="flex-1 px-4 py-2">
        <div className="mb-3 px-3 text-xs font-medium uppercase tracking-wide text-gray-500">
          Platform
        </div>

        <nav className="space-y-1">
          <SidebarLink
            to="/"
            label="Overview"
            icon={
              <HomeLine className="size-5" />
            }
          />

          {hasPermission(
            'platform.company.view',
          ) && (
              <SidebarLink
                to="/companies"
                label="Companies"
                icon={
                  <Building07 className="size-5" />
                }
              />
            )}

          {hasPermission(
            'employee.view',
          ) && (
              <SidebarLink
                to="/employees"
                label="Employees"
                icon={
                  <User01 className="size-5" />
                }
              />
            )}

          {hasPermission(
            'timeoff.view',
          ) && (
              <SidebarLink
                to="/time-off"
                label="Time Off"
                icon={
                  <Calendar className="size-5" />
                }
              />
            )}

          {hasPermission(
            'client.view',
          ) && (
              <SidebarLink
                to="/clients"
                label="Clients"
                icon={
                  <Building07 className="size-5" />
                }
              />
            )}


          {(
            hasPermission('operations.command_center.view') ||
            hasPermission('schedule.view') ||
            hasPermission('schedule.open_shift.view') ||
            hasPermission('schedule.shift_swap.view')
          ) && (
              <SidebarGroup
                label="Operations"
                icon={
                  <Calendar className="size-5" />
                }
                open={operationsOpen}
                onToggle={() =>
                  setOperationsOpen(
                    (current) => !current,
                  )
                }
              >
                {hasPermission('operations.command_center.view') && (
                  <SidebarSubLink
                    to="/operations/command-center"
                    label="Command Center"
                  />
                )}
                {hasPermission('schedule.view') && (
                  <>
                    <SidebarSubLink
                      to="/operations/live"
                      label="Live Operations"
                    />
                    <SidebarSubLink
                      to="/operations/coverage"
                      label="Dispatch / Coverage"
                    />
                    <SidebarSubLink
                      to="/schedule"
                      label="Schedule"
                    />
                    <SidebarSubLink
                      to="/operations/shift-activity"
                      label="Shift Activity"
                    />
                  </>
                )}
                {hasPermission('schedule.open_shift.view') && (
                  <SidebarSubLink
                    to="/operations/open-shift-requests"
                    label="Open Shift Requests"
                  />
                )}
                {hasPermission('schedule.shift_swap.view') && (
                  <SidebarSubLink
                    to="/operations/shift-swaps"
                    label="Shift Swaps"
                  />
                )}
              </SidebarGroup>
            )}


          {(
            hasPermission(
              'payroll.holiday.view',
            ) ||
            hasPermission(
              'payroll.overtime.view',
            ) ||
            hasPermission(
              'payroll.timekeeping.view',
            ) ||
            hasPermission(
              'payroll.period.view',
            ) ||
            hasPermission(
              'payroll.run.view',
            )
          ) && (<SidebarGroup
            label="Payroll"
            icon={
              <Wallet03 className="size-5" />
            }
            open={payrollOpen}
            onToggle={() =>
              setPayrollOpen(
                (current) => !current,
              )
            }
          >
            {hasPermission('payroll.holiday.view') && (
              <SidebarSubLink
                to="/payroll/holidays"
                label="Holidays"
              />
            )}

            {hasPermission('payroll.overtime.view') && (
              <SidebarSubLink
                to="/payroll/overtime-settings"
                label="Overtime Settings"
              />
            )}

            {hasPermission('payroll.period.view') && (
              <SidebarSubLink
                to="/payroll/periods"
                label="Pay Periods"
              />
            )}

            {hasPermission(
              'payroll.timekeeping.view',
            ) && (
              <>
                <SidebarSubLink
                  to="/payroll/time-attendance"
                  label="Time & Attendance"
                />
                <SidebarSubLink
                  to="/payroll/timesheets"
                  label="Timesheets"
                />
              </>
            )}

            {hasPermission('payroll.run.view') && (
              <SidebarSubLink
                to="/payroll/runs"
                label="Payroll Runs"
              />
            )}
          </SidebarGroup>)}


          {(hasPermission(
            'billing.invoice.view',
          ) ||
            hasPermission(
              'billing.invoice.generate',
            ) ||
            hasPermission(
              'billing.payment.view',
            ) ||
            hasPermission(
              'billing.settings.view',
            )) && (
            <SidebarGroup
              label="Billing"
              icon={
                <Wallet03 className="size-5" />
              }
              open={billingOpen}
              onToggle={() =>
                setBillingOpen(
                  (current) => !current,
                )
              }
            >
              {hasPermission(
                'billing.invoice.view',
              ) && (
                <SidebarSubLink
                  to="/billing/invoices"
                  label="Invoices"
                />
              )}

              {hasPermission(
                'billing.invoice.generate',
              ) && (
                <SidebarSubLink
                  to="/billing/invoices/generate"
                  label="Generate Invoices"
                />
              )}

              {hasPermission(
                'billing.payment.view',
              ) && (
                <SidebarSubLink
                  to="/billing/accounts-receivable"
                  label="Accounts Receivable"
                />
              )}

              {hasPermission(
                'billing.settings.view',
              ) && (
                <SidebarSubLink
                  to="/billing/settings"
                  label="Billing Settings"
                />
              )}
            </SidebarGroup>
          )}

          {hasPermission('compliance.credential.view') && (
            <SidebarLink
              to="/compliance"
              label="Compliance"
              icon={<User01 className="size-5" />}
            />
          )}

          {(hasPermission('hr.dashboard.view') || hasPermission('training.view')) && (
            <SidebarGroup label="HR" icon={<User01 className="size-5" />} open={hrOpen} onToggle={() => setHrOpen((current) => !current)}>
              {hasPermission('hr.dashboard.view') && <SidebarSubLink to="/hr" label="HR Dashboard" />}
              {hasPermission('training.view') && <SidebarSubLink to="/training" label="Training" />}
            </SidebarGroup>
          )}

          {(hasPermission('reports.operations.view') || hasPermission('reports.labor.view') || hasPermission('reports.billing.view') || hasPermission('reports.hr.view')) && (
            <SidebarGroup label="Reports" icon={<Wallet03 className="size-5" />} open={reportsOpen} onToggle={() => setReportsOpen((current) => !current)}>
              {hasPermission('reports.operations.view') && <SidebarSubLink to="/reports/operations" label="Operations" />}
              {hasPermission('reports.labor.view') && <SidebarSubLink to="/reports/labor" label="Labor & Payroll" />}
              {hasPermission('reports.billing.view') && <SidebarSubLink to="/reports/billing" label="Billing & Financial" />}
              {hasPermission('reports.hr.view') && <SidebarSubLink to="/reports/hr" label="Compliance & HR" />}
            </SidebarGroup>
          )}

          {hasPermission('analytics.profitability.view') && (
            <SidebarLink
              to="/analytics/profitability"
              label="Profitability"
              icon={<Wallet03 className="size-5" />}
            />
          )}

          <SidebarGroup
            label="Company Settings"
            icon={
              <Settings04 className="size-5" />
            }
            open={companySettingsOpen}
            onToggle={() =>
              setCompanySettingsOpen(
                (current) => !current,
              )
            }
          >
            <SidebarSubItem
              label="General"
            />
            {hasPermission(
              'audit.view',
            ) && (
                <SidebarSubLink
                  to="/audit-log"
                  label="Audit Log"
                />
              )}
            {hasPermission(
              'branch.view',
            ) && (
                <SidebarSubLink
                  to="/branches"
                  label="Branches"
                />
              )}
            {hasPermission(
              'additionalitem.view',
            ) && (
                <SidebarSubLink
                  to="/additional-items"
                  label="Additional Items"
                />
              )}
            {hasPermission(
              'schedule.settings.view',
            ) && (
                <SidebarSubLink
                  to="/schedule/settings"
                  label="Schedule Settings"
                />
              )}
            {hasPermission('compliance.credential.view') && (
              <>
                <SidebarSubLink to="/compliance/credential-types" label="Credential Types" />
                <SidebarSubLink to="/compliance/requirements" label="Compliance Requirements" />
              </>
            )}
            {hasPermission(
              'role.view',
            ) && (
                <SidebarSubLink
                  to="/roles"
                  label="Roles"
                />
              )}
          </SidebarGroup>
        </nav>
      </div>

      <div className="border-t border-gray-200 p-4">
        <div className="rounded-lg p-3">
          <div className="mb-3 flex items-center gap-3">
            <div className="flex size-9 shrink-0 items-center justify-center rounded-full bg-gray-100 text-sm font-medium text-gray-700">
              {getInitials(
                user?.firstName,
                user?.lastName,
              )}
            </div>

            <div className="min-w-0 flex-1">
              <div className="truncate text-sm font-medium text-gray-900">
                {user?.firstName}{' '}
                {user?.lastName}
              </div>

              <div className="truncate text-xs text-gray-500">
                {user?.email}
              </div>
            </div>
          </div>

          <button
            type="button"
            onClick={() =>
              void handleLogout()
            }
            className="flex w-full items-center gap-2 rounded-md px-3 py-2 text-sm font-medium text-gray-600 transition hover:bg-gray-50 hover:text-gray-900"
          >
            <LogOut01 className="size-4" />

            Log out
          </button>
        </div>
      </div>
    </aside>
  )
}

type SidebarLinkProps = {
  to: string
  label: string
  icon: React.ReactNode
}

function SidebarLink({
  to,
  label,
  icon,
}: SidebarLinkProps) {
  return (
    <NavLink
      to={to}
      end={to === '/'}
      className={({ isActive }) =>
        [
          'flex items-center gap-3 rounded-md px-3 py-2.5 text-sm font-medium transition',
          isActive
            ? 'bg-gray-100 text-gray-900'
            : 'text-gray-600 hover:bg-gray-50 hover:text-gray-900',
        ].join(' ')
      }
    >
      <span className="text-gray-500">
        {icon}
      </span>

      {label}
    </NavLink>
  )
}

type SidebarGroupProps = {
  label: string
  icon: React.ReactNode
  open: boolean
  onToggle: () => void
  children: React.ReactNode
}

function SidebarGroup({
  label,
  icon,
  open,
  onToggle,
  children,
}: SidebarGroupProps) {
  return (
    <div>
      <button
        type="button"
        onClick={onToggle}
        aria-expanded={open}
        className="flex w-full items-center gap-3 rounded-md px-3 py-2.5 text-sm font-medium text-gray-600 transition hover:bg-gray-50 hover:text-gray-900"
      >
        <span className="text-gray-500">
          {icon}
        </span>

        <span className="flex-1 text-left">
          {label}
        </span>

        <ChevronDown
          className={[
            'size-4 text-gray-400 transition-transform',
            open
              ? 'rotate-180'
              : '',
          ].join(' ')}
        />
      </button>

      {open && (
        <div className="ml-5 mt-1 space-y-1 border-l border-gray-200 pl-4">
          {children}
        </div>
      )}
    </div>
  )
}

function SidebarSubItem({
  label,
}: {
  label: string
}) {
  return (
    <button
      type="button"
      className="flex w-full items-center rounded-md px-3 py-2 text-left text-sm font-medium text-gray-500 transition hover:bg-gray-50 hover:text-gray-900"
    >
      {label}
    </button>
  )
}

function getInitials(
  firstName?: string,
  lastName?: string,
) {
  const first =
    firstName
      ?.charAt(0)
      .toUpperCase() ?? ''

  const last =
    lastName
      ?.charAt(0)
      .toUpperCase() ?? ''

  return first + last || 'U'
}

type SidebarSubLinkProps = {
  to: string
  label: string
}

function SidebarSubLink({
  to,
  label,
}: SidebarSubLinkProps) {
  return (
    <NavLink
      to={to}
      className={({ isActive }) =>
        [
          'flex w-full items-center rounded-md px-3 py-2 text-sm font-medium transition',
          isActive
            ? 'bg-gray-100 text-gray-900'
            : 'text-gray-500 hover:bg-gray-50 hover:text-gray-900',
        ].join(' ')
      }
    >
      {label}
    </NavLink>
  )
}