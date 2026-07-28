import { Routes, Route, Navigate } from 'react-router-dom';
import ProtectedRoute from '@/routes/ProtectedRoute';
import AppLayout from '@/app/AppLayout';
import LoginPage from '@/pages/LoginPage';
import DashboardPage from '@/pages/DashboardPage';
import ClearancePage from '@/pages/ClearancePage';
import DepartmentDashboardPage from '@/pages/DepartmentDashboardPage';
import FinanceDashboardPage from '@/pages/FinanceDashboardPage';
import RegistrarDashboardPage from '@/pages/RegistrarDashboardPage';
import StudentImportPage from '@/pages/StudentImportPage';
import FinanceImportPage from '@/pages/FinanceImportPage';
import UserManagementPage from '@/pages/UserManagementPage';
import AuditDashboardPage from '@/pages/AuditDashboardPage';
import UserProfilePage from '@/pages/UserProfilePage';
import NotificationsPage from '@/pages/NotificationsPage';
import AdministrationDashboardPage from '@/pages/AdministrationDashboardPage';
import RoleManagementPage from '@/pages/RoleManagementPage';
import PermissionManagementPage from '@/pages/PermissionManagementPage';
import SchoolManagementPage from '@/pages/SchoolManagementPage';
import DepartmentManagementPage from '@/pages/DepartmentManagementPage';
import ProgrammeManagementPage from '@/pages/ProgrammeManagementPage';
import ReportsPage from '@/pages/ReportsPage';
import PlaceholderPage from '@/pages/PlaceholderPage';

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />

      <Route element={<ProtectedRoute />}>
        <Route element={<AppLayout />}>
          <Route path="/dashboard" element={<DashboardPage />} />
          <Route path="/clearance" element={<ClearancePage />} />

          <Route element={<ProtectedRoute allowedRoles={['DEPARTMENT_OFFICER', 'ADMINISTRATOR']} />}>
            <Route path="/department" element={<DepartmentDashboardPage />} />
          </Route>

          <Route element={<ProtectedRoute allowedRoles={['FINANCE_OFFICER', 'ADMINISTRATOR']} />}>
            <Route path="/finance" element={<FinanceDashboardPage />} />
            <Route path="/imports/finance" element={<FinanceImportPage />} />
          </Route>

          <Route element={<ProtectedRoute allowedRoles={['REGISTRAR', 'ADMINISTRATOR']} />}>
            <Route path="/registrar" element={<RegistrarDashboardPage />} />
            <Route path="/imports/students" element={<StudentImportPage />} />
          </Route>

          <Route element={<ProtectedRoute allowedRoles={['ADMINISTRATOR']} />}>
            <Route path="/administration" element={<AdministrationDashboardPage />} />
            <Route path="/administration/users" element={<UserManagementPage />} />
            <Route path="/administration/roles" element={<RoleManagementPage />} />
            <Route path="/administration/permissions" element={<PermissionManagementPage />} />
            <Route path="/administration/schools" element={<SchoolManagementPage />} />
            <Route path="/administration/departments" element={<DepartmentManagementPage />} />
            <Route path="/administration/programmes" element={<ProgrammeManagementPage />} />
            <Route path="/administration/workflow" element={<PlaceholderPage title="Workflow Configuration" />} />
          </Route>

          <Route element={<ProtectedRoute allowedRoles={['INTERNAL_AUDITOR', 'ADMINISTRATOR']} />}>
            <Route path="/audit" element={<AuditDashboardPage />} />
          </Route>

          <Route path="/reports" element={<ReportsPage />} />
          <Route path="/notifications" element={<NotificationsPage />} />
          <Route path="/settings" element={<UserProfilePage />} />
        </Route>
      </Route>

      <Route path="*" element={<Navigate to="/dashboard" replace />} />
    </Routes>
  );
}