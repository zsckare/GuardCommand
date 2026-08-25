import {
  createBrowserRouter,
} from 'react-router-dom'

import { PermissionRoute } from '../auth/components/PermissionRoute'
import { ProtectedRoute } from '../auth/components/ProtectedRoute'
import { LoginPage } from '../auth/pages/LoginPage'
import { CompaniesPage } from '../companies/pages/CompaniesPage'
import { AppLayout } from '../layout/AppLayout'
import { ForbiddenPage } from './ForbiddenPage'
import { HomePage } from './HomePage'
import { CreateCompanyPage } from '../companies/pages/CreateCompanyPage'
import { CompanyDetailPage } from '../companies/pages/CompanyDetailPage'

import { EmployeesPage } from '../employees/pages/EmployeesPage'
import { CreateEmployeePage } from '../employees/pages/CreateEmployeePage'
import { RolesPage } from '../roles/pages/RolesPage'
import { CreateRolePage } from '../roles/pages/CreateRolePage'
import { RoleDetailPage } from '../roles/pages/RoleDetailPage'
import { EmployeeDetailPage } from '../employees/pages/EmployeeDetailPage'
import { EditEmployeePage } from '../employees/pages/EditEmployeePage'
import { ClientsPage } from '../clients/pages/ClientsPage'
import { CreateClientPage } from '../clients/pages/CreateClientPage'
import { ClientDetailPage } from '../clients/pages/ClientDetailPage'
import { EditClientPage } from '@/clients/pages/EditClientPage'


export const router =
  createBrowserRouter([
    {
      path: '/login',
      element: <LoginPage />,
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
              path: '/',
              element: <HomePage />,
            },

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
                {
                  path: '/employees/:employeeId/edit',
                  element: <EditEmployeePage />,
                },
              ],
            },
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
            {
              element: (
                <PermissionRoute
                  permission="client.create"
                />
              ),
              children: [
                {
                  path: '/clients',
                  element: <ClientsPage />,
                },
                {
                  path: '/clients/new',
                  element: <CreateClientPage />,
                },
                {
                  path: '/clients/:clientId',
                  element: <ClientDetailPage />,
                },
                {
                  path: '/clients/:clientId/edit',
                  element: <EditClientPage />,
                },
              ],
            },
          ],
        },
      ],
    },
  ])