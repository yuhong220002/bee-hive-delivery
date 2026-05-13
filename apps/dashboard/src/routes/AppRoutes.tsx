import { Navigate, Route, Routes } from 'react-router-dom'
import DashboardShell from '@/components/layout/DashboardShell'
import OverviewView from '@/views/OverviewView'
import AiSettingsView from '@/views/modules/AiSettingsView'
import AnalyticsView from '@/views/modules/AnalyticsView'
import MessageManagementView from '@/views/modules/MessageManagementView'
import PermissionsView from '@/views/modules/PermissionsView'
import ProfileView from '@/views/modules/ProfileView'
import TagManagementView from '@/views/modules/TagManagementView'
import UserManagementView from '@/views/modules/UserManagementView'
import UserOutreachView from '@/views/modules/UserOutreachView'
import LoginPage from '@/views/LoginPage'
import ForgotPasswordPage from '@/views/ForgotPasswordPage'
import { ErrorPage } from '@/views/ErrorPage'
import { ComingSoonPage } from '@/views/ComingSoonPage'

function AppRoutes() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/forgot-password" element={<ForgotPasswordPage />} />
      <Route path="/404" element={<ErrorPage type="404" />} />
      <Route path="/403" element={<ErrorPage type="403" />} />
      <Route path="/500" element={<ErrorPage type="500" />} />
      <Route path="/maintenance" element={<ErrorPage type="maintenance" />} />
      <Route path="/coming-soon" element={<ComingSoonPage />} />
      <Route element={<DashboardShell />}>
        <Route index element={<OverviewView />} />
        <Route path="messages" element={<MessageManagementView />} />
        <Route path="ai-settings" element={<AiSettingsView />} />
        <Route path="users" element={<UserManagementView />} />
        <Route path="tags" element={<TagManagementView />} />
        <Route path="analytics" element={<AnalyticsView />} />
        <Route path="outreach" element={<UserOutreachView />} />
        <Route path="profile" element={<ProfileView />} />
        <Route path="permissions" element={<PermissionsView />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}

export default AppRoutes
