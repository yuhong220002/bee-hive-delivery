import { Suspense, lazy } from 'react'
import { Navigate, Outlet, Route, Routes, useLocation } from 'react-router-dom'
import DashboardShell from '@/components/layout/DashboardShell'
import { isAuthenticated } from '@/lib/auth'

// Lazy route components — split per-route, loaded on demand
const LoginPage = lazy(() => import('@/views/LoginPage'))
const ForgotPasswordPage = lazy(() => import('@/views/ForgotPasswordPage'))
const UserAgreementPage = lazy(() => import('@/views/UserAgreementPage'))
const PrivacyPolicyPage = lazy(() => import('@/views/PrivacyPolicyPage'))
const ComingSoonPage = lazy(() => import('@/views/ComingSoonPage'))
const ErrorPage = lazy(() => import('@/views/ErrorPage'))
const OverviewView = lazy(() => import('@/views/OverviewView'))
const StatsView = lazy(() => import('@/views/StatsView'))
const AiSettingsView = lazy(() => import('@/views/modules/AiSettingsView'))
const AnalyticsView = lazy(() => import('@/views/modules/AnalyticsView'))
const InternalAiConfigView = lazy(() => import('@/views/modules/InternalAiConfigView'))
const InternalApiManagementView = lazy(() => import('@/views/modules/InternalApiManagementView'))
const InternalJuziAgentBindingView = lazy(() => import('@/views/modules/InternalJuziAgentBindingView'))
const InternalModelSyncView = lazy(() => import('@/views/modules/InternalModelSyncView'))
const MessageManagementView = lazy(() => import('@/views/modules/MessageManagementView'))
const PermissionsView = lazy(() => import('@/views/modules/PermissionsView'))
const ProfileView = lazy(() => import('@/views/modules/ProfileView'))
const TagManagementView = lazy(() => import('@/views/modules/TagManagementView'))
const UserManagementView = lazy(() => import('@/views/modules/UserManagementView'))
const UserOutreachView = lazy(() => import('@/views/modules/UserOutreachView'))
const UsageStatsView = lazy(() => import('@/views/modules/UsageStatsView'))
const OrderManagementView = lazy(() => import('@/views/modules/OrderManagementView'))

function PageLoader() {
  return (
    <div className="flex h-full items-center justify-center">
      <div className="h-8 w-8 animate-spin rounded-full border-2 border-primary border-t-transparent" />
    </div>
  )
}

function ProtectedShellRoute() {
  return <DashboardShell />
}

function ProtectedRoute() {
  const location = useLocation()

  if (!isAuthenticated()) {
    const from = `${location.pathname}${location.search}${location.hash}`
    return <Navigate to="/login" replace state={{ from }} />
  }

  return <Outlet />
}

function AppRoutes() {
  return (
    <Routes>
      <Route path="/login" element={<Suspense fallback={<PageLoader />}><LoginPage /></Suspense>} />
      <Route path="/forgot-password" element={<Suspense fallback={<PageLoader />}><ForgotPasswordPage /></Suspense>} />
      <Route path="/user-agreement" element={<Suspense fallback={<PageLoader />}><UserAgreementPage /></Suspense>} />
      <Route path="/privacy-policy" element={<Suspense fallback={<PageLoader />}><PrivacyPolicyPage /></Suspense>} />
      <Route path="/404" element={<Suspense fallback={<PageLoader />}><ErrorPage type="404" /></Suspense>} />
      <Route path="/403" element={<Suspense fallback={<PageLoader />}><ErrorPage type="403" /></Suspense>} />
      <Route path="/500" element={<Suspense fallback={<PageLoader />}><ErrorPage type="500" /></Suspense>} />
      <Route path="/maintenance" element={<Suspense fallback={<PageLoader />}><ErrorPage type="maintenance" /></Suspense>} />
      <Route element={<ProtectedRoute />}>
        <Route path="/coming-soon" element={<Suspense fallback={<PageLoader />}><ComingSoonPage /></Suspense>} />
        <Route element={<ProtectedShellRoute />}>
          <Route index element={<Suspense fallback={<PageLoader />}><OverviewView /></Suspense>} />
          <Route path="stats" element={<Suspense fallback={<PageLoader />}><StatsView /></Suspense>} />
          <Route path="messages" element={<Suspense fallback={<PageLoader />}><MessageManagementView /></Suspense>} />
          <Route path="ai-settings" element={<Suspense fallback={<PageLoader />}><AiSettingsView /></Suspense>} />
          <Route path="ai-settings/knowledge" element={<Suspense fallback={<PageLoader />}><AiSettingsView /></Suspense>} />
          <Route path="ai-settings/products" element={<Suspense fallback={<PageLoader />}><AiSettingsView /></Suspense>} />
          <Route path="ai-settings/handover" element={<Suspense fallback={<PageLoader />}><AiSettingsView /></Suspense>} />
          <Route path="ai-settings/rules" element={<Suspense fallback={<PageLoader />}><AiSettingsView /></Suspense>} />
          <Route path="users" element={<Suspense fallback={<PageLoader />}><UserManagementView /></Suspense>} />
          <Route path="tags" element={<Suspense fallback={<PageLoader />}><TagManagementView /></Suspense>} />
          <Route path="orders" element={<Suspense fallback={<PageLoader />}><OrderManagementView /></Suspense>} />
          <Route path="analytics" element={<Suspense fallback={<PageLoader />}><AnalyticsView /></Suspense>} />
          <Route path="outreach" element={<Suspense fallback={<PageLoader />}><UserOutreachView /></Suspense>} />
          <Route path="internal/model-sync" element={<Suspense fallback={<PageLoader />}><InternalModelSyncView /></Suspense>} />
          <Route path="internal/juzi-agent-bindings" element={<Suspense fallback={<PageLoader />}><InternalJuziAgentBindingView /></Suspense>} />
          <Route path="internal/ai-config" element={<Suspense fallback={<PageLoader />}><InternalAiConfigView /></Suspense>} />
          <Route path="internal/api-management" element={<Suspense fallback={<PageLoader />}><InternalApiManagementView /></Suspense>} />
          <Route path="profile" element={<Suspense fallback={<PageLoader />}><ProfileView /></Suspense>} />
          <Route path="usage-stats" element={<Suspense fallback={<PageLoader />}><UsageStatsView /></Suspense>} />
          <Route path="permissions" element={<Suspense fallback={<PageLoader />}><PermissionsView /></Suspense>} />
        </Route>
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}

export default AppRoutes
