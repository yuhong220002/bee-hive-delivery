import { Navigate, Route, Routes } from 'react-router-dom'
import DashboardShell from '@/components/layout/DashboardShell'
import OverviewView from '@/views/OverviewView'
import Page1View from '@/views/modules/Page1View'
import Page2View from '@/views/modules/Page2View'
import Page3View from '@/views/modules/Page3View'
import SettingsView from '@/views/modules/SettingsView'
import { ComingSoonPage } from '@/views/ComingSoonPage'

function AppRoutes() {
  return (
    <Routes>
      <Route element={<DashboardShell />}>
        <Route index element={<OverviewView />} />
        <Route path="page1" element={<Page1View />} />
        <Route path="page2" element={<Page2View />} />
        <Route path="page3" element={<Page3View />} />
        <Route path="settings" element={<SettingsView />} />
      </Route>
      <Route path="coming-soon" element={<ComingSoonPage />} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}

export default AppRoutes
