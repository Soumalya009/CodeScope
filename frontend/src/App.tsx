import { Navigate, Route, Routes } from 'react-router'
import AnalysisPage from './features/analysis/AnalysisPage'
import HistoryPage from './features/analysis/HistoryPage'
import { AuthProvider } from './features/auth/AuthContext'
import AuthPage from './features/auth/AuthPage'
import RequireAuth from './features/auth/RequireAuth'
import DashboardPage from './features/dashboard/DashboardPage'
import GithubCallbackPage from './features/github/GithubCallbackPage'
import RepositoriesPage from './features/github/RepositoriesPage'
import RepositoryPage from './features/github/RepositoryPage'
import AppLayout from './features/layout/AppLayout'
import AdminPage from './features/admin/AdminPage'
import ProfilePage from './features/profile/ProfilePage'

export default function App() {
  return (
    <AuthProvider>
      <Routes>
        <Route path="/login" element={<AuthPage key="login" mode="login" />} />
        <Route path="/register" element={<AuthPage key="register" mode="register" />} />
        <Route path="/github/callback" element={<GithubCallbackPage />} />
        <Route element={<RequireAuth><AppLayout /></RequireAuth>}>
          <Route path="/" element={<DashboardPage />} />
          <Route path="/repositories" element={<RepositoriesPage />} />
          <Route path="/repositories/:id" element={<RepositoryPage />} />
          <Route path="/profile" element={<ProfilePage />} />
          <Route path="/admin" element={<AdminPage />} />
          <Route path="/history" element={<HistoryPage />} />
          <Route path="/analysis/:id" element={<AnalysisPage />} />
        </Route>
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </AuthProvider>
  )
}

