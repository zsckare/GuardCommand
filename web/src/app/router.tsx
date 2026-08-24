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
          ],
        },
      ],
    },
  ])