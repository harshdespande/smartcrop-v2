import { Route, Routes } from 'react-router-dom'
import Layout from './components/Layout.jsx'
import RequireAuth from './auth/RequireAuth.jsx'
import HomePage from './pages/HomePage.jsx'
import LoginPage from './pages/LoginPage.jsx'
import RegisterPage from './pages/RegisterPage.jsx'
import FarmFormPage from './pages/FarmFormPage.jsx'
import ResultsPage from './pages/ResultsPage.jsx'
import AdminLayout from './components/AdminLayout.jsx'
import AdminOverviewPage from './pages/admin/AdminOverviewPage.jsx'
import AdminUsersPage from './pages/admin/AdminUsersPage.jsx'
import AdminCropsPage from './pages/admin/AdminCropsPage.jsx'
import AdminCropEditPage from './pages/admin/AdminCropEditPage.jsx'
import AdminPricesPage from './pages/admin/AdminPricesPage.jsx'
import AdminKnowledgePage from './pages/admin/AdminKnowledgePage.jsx'
import AdminChatLogPage from './pages/admin/AdminChatLogPage.jsx'
import ChatPage from './pages/ChatPage.jsx'
import PlanPage from './pages/PlanPage.jsx'
import AdminReportsPage from './pages/admin/AdminReportsPage.jsx'
import NotFoundPage from './pages/NotFoundPage.jsx'

export default function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={<HomePage />} />
        <Route path="login" element={<LoginPage />} />
        <Route path="register" element={<RegisterPage />} />
        <Route path="farm" element={<RequireAuth><FarmFormPage /></RequireAuth>} />
        <Route path="results" element={<RequireAuth><ResultsPage /></RequireAuth>} />
        <Route path="chat" element={<RequireAuth><ChatPage /></RequireAuth>} />
        <Route path="plan/:crop" element={<RequireAuth><PlanPage /></RequireAuth>} />
        <Route path="admin" element={<RequireAuth role="ADMIN"><AdminLayout /></RequireAuth>}>
          <Route index element={<AdminOverviewPage />} />
          <Route path="users" element={<AdminUsersPage />} />
          <Route path="crops" element={<AdminCropsPage />} />
          <Route path="crops/new" element={<AdminCropEditPage />} />
          <Route path="crops/:id" element={<AdminCropEditPage />} />
          <Route path="prices" element={<AdminPricesPage />} />
          <Route path="knowledge" element={<AdminKnowledgePage />} />
          <Route path="chats" element={<AdminChatLogPage />} />
          <Route path="reports" element={<AdminReportsPage />} />
        </Route>
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  )
}
