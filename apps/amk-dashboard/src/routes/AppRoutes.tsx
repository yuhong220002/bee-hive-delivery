import { Navigate, Route, Routes } from 'react-router-dom'
import DashboardShell from '@/components/layout/DashboardShell'
import OverviewView from '@/views/OverviewView'
import AiSettingsView from '@/views/modules/AiSettingsView'
import AnalyticsView from '@/views/modules/AnalyticsView'
import CampaignManagementView from '@/views/modules/CampaignManagementView'
import MessageManagementView from '@/views/modules/MessageManagementView'
import OperatorAnalysisView from '@/views/modules/OperatorAnalysisView'
import OperatorSummaryView from '@/views/modules/OperatorSummaryView'
import PermissionsView from '@/views/modules/PermissionsView'
import AccountInfoView from '@/views/modules/AccountInfoView'
import SettingsView from '@/views/modules/SettingsView'
import StrategyActivitiesView from '@/views/modules/StrategyActivitiesView'
import StrategyAnalysisView from '@/views/modules/StrategyAnalysisView'
import TagManagementView from '@/views/modules/TagManagementView'
import UserManagementView from '@/views/modules/UserManagementView'

function AppRoutes() {
  return (
    <Routes>
      <Route element={<DashboardShell />}>
        <Route index element={<OverviewView />} />
        <Route path="messages" element={<MessageManagementView />} />
        <Route path="ai-settings" element={<AiSettingsView />} />
        <Route path="users" element={<UserManagementView />} />
        <Route path="tags" element={<TagManagementView />} />
        <Route path="analytics" element={<AnalyticsView />} />
        <Route path="campaigns" element={<CampaignManagementView />} />
        <Route path="strategy/activities" element={<StrategyActivitiesView />} />
        <Route path="strategy/analysis" element={<StrategyAnalysisView />} />
        <Route path="operator/summary" element={<OperatorSummaryView />} />
        <Route path="operator/analysis" element={<OperatorAnalysisView />} />
        <Route path="account" element={<AccountInfoView />} />
        <Route path="permissions" element={<PermissionsView />} />
        <Route path="settings" element={<SettingsView />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}

export default AppRoutes
