import { Outlet } from 'react-router-dom'
import { TenantSwitcher } from './TenantSwitcher'
import { Sidebar } from './Sidebar' 
import { NotificationBell } from '@/notifications/components/NotificationBell'

export function AppLayout() {
  return (
    <div className="min-h-screen bg-white lg:flex">
      <Sidebar />

      <div className="min-w-0 flex-1 bg-gray-50">
        <div className="sticky top-0 z-40 flex h-16 items-center justify-end border-b border-gray-200 bg-white/95 px-4 backdrop-blur sm:px-6 lg:px-8">
          <TenantSwitcher />
          <NotificationBell />
        </div>
        <main className="mx-auto w-full max-w-[1600px] px-4 py-6 sm:px-6 lg:px-8">
          <Outlet />
        </main>
      </div>
    </div>
  )
}