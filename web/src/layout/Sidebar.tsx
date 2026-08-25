import {
  Building07,
  HomeLine,
  LogOut01,
  Settings04,
  User01,
} from '@untitledui/icons'
import { NavLink } from 'react-router-dom'
import { useAuth } from '../auth/hooks/useAuth'

export function Sidebar() {
  const {
    user,
    logout,
    hasPermission,
  } = useAuth()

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
            icon={<HomeLine className="size-5" />}
          />

          {hasPermission(
            'platform.company.view',
          ) && (
              <SidebarLink
                to="/companies"
                label="Companies"
                icon={<Building07 className="size-5" />}
              />
            )}
          {hasPermission(
            'employee.view',
          ) && (
              <SidebarLink
                to="/employees"
                label="Employees"
                icon={<User01 className="size-5" />}
              />
            )}
          {hasPermission('client.view') && (
            <SidebarLink
              to="/clients"
              label="Clients"
              icon={<Building07 className="size-5" />}
            />
          )}
          {hasPermission('role.view') && (
            <SidebarLink
              to="/roles"
              label="Roles"
              icon={<Settings04 className="size-5" />}
            />
          )}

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
            onClick={() => void handleLogout()}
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

function getInitials(
  firstName?: string,
  lastName?: string,
) {
  const first =
    firstName?.charAt(0).toUpperCase() ?? ''

  const last =
    lastName?.charAt(0).toUpperCase() ?? ''

  return first + last || 'U'
}