import Loader from '../../components/Loader'
import type { ReactNode } from 'react'
import { Navigate, useLocation } from 'react-router'
import LandingPage from '../landing/LandingPage'
import { useAuth } from './AuthContext'

export default function RequireAuth({ children }: { children: ReactNode }) {
  const { user, loading } = useAuth()
  const { pathname } = useLocation()
  if (loading) return <Loader />
  if (user) return children
  return pathname === '/' ? <LandingPage /> : <Navigate to="/login" replace />
}
