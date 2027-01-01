import ForgotPasswordPage from './features/auth/ForgotPasswordPage'
import ResetPasswordPage from './features/auth/ResetPasswordPage'
import { lazy } from 'react'
import { Navigate, Route, Routes } from 'react-router'
const AnalysisPage = lazy(() => import('./features/analysis/AnalysisPage'))
import HistoryPage from './features/analysis/HistoryPage'
import { AuthProvider } from './features/auth/AuthContext'
import AuthPage from './features/auth/AuthPage'
import RequireAuth from './features/auth/RequireAuth'
const DashboardPage = lazy(() => import('./features/dashboard/DashboardPage'))
import GithubCallbackPage from './features/github/GithubCallbackPage'
import RepositoriesPage from './features/github/RepositoriesPage'
const RepositoryPage = lazy(() => import('./features/github/RepositoryPage'))
import AppLayout from './features/layout/AppLayout'
const AdminPage = lazy(() => import('./features/admin/AdminPage'))
import ProfilePage from './features/profile/ProfilePage'

export default function App() {
  return (
    <AuthProvider>
      <Routes>
        <Route path="/login" element={<AuthPage key="login" mode="login" />} />
        <Route path="/register" element={<AuthPage key="register" mode="register" />} />
        <Route path="/forgot-password" element={<ForgotPasswordPage />} />
        <Route path="/reset-password" element={<ResetPasswordPage />} />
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
