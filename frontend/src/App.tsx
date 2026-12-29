import { Navigate, Route, Routes } from 'react-router'
import { AuthProvider } from './features/auth/AuthContext'
import AuthPage from './features/auth/AuthPage'
import DashboardPage from './features/dashboard/DashboardPage'
import AnalysisPage from './features/analysis/AnalysisPage'
import HistoryPage from './features/analysis/HistoryPage'
import RequireAuth from './features/auth/RequireAuth'
import RepositoryPage from './features/github/RepositoryPage'
import GithubCallbackPage from './features/github/GithubCallbackPage'

export default function App() {
  return (
    <AuthProvider>
      <Routes>
        <Route path="/" element={<DashboardPage />} />
        <Route path="/login" element={<AuthPage key="login" mode="login" />} />
        <Route path="/register" element={<AuthPage key="register" mode="register" />} />
        <Route path="/github/callback" element={<GithubCallbackPage />} />
        <Route path="/repositories/:id" element={<RepositoryPage />} />
        <Route path="/history" element={<RequireAuth><HistoryPage /></RequireAuth>} />
        <Route path="/analysis/:id" element={<RequireAuth><AnalysisPage /></RequireAuth>} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </AuthProvider>
  )
}



