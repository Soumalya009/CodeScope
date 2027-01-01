import { Suspense } from 'react'
import Loader from '../../components/Loader'
import Logo from '../../components/Logo'
import { FolderGit2, History, LayoutDashboard, LogOut, ShieldCheck, UserRound } from 'lucide-react'
import { NavLink, Outlet } from 'react-router'
import { useAuth } from '../auth/AuthContext'

const links = [
  { to: '/', label: 'Dashboard', Icon: LayoutDashboard },
  { to: '/repositories', label: 'Repositories', Icon: FolderGit2 },
  { to: '/history', label: 'Analysis History', Icon: History },
  { to: '/profile', label: 'Profile', Icon: UserRound },
]

const adminLinks = [{ to: '/admin', label: 'Admin', Icon: ShieldCheck }]

export default function AppLayout() {
  const { user, logout } = useAuth()

  return (
    <div className="min-h-screen md:flex">
      <aside className="border-b border-slate-800 bg-slate-900 p-4 md:w-60 md:shrink-0 md:border-r md:border-b-0">
        <Logo />
        <nav className="mt-4 flex gap-1 overflow-x-auto md:flex-col">
          {[...links, ...(user?.role === 'ADMIN' ? adminLinks : [])].map(({ to, label, Icon }) => (
            <NavLink key={to} to={to} end={to === '/'}
              className={({ isActive }) => `flex items-center gap-2 rounded-md px-3 py-2 text-sm whitespace-nowrap ${
                isActive ? 'bg-slate-800 text-cyan-400' : 'text-slate-300 hover:bg-slate-800'}`}>
              <Icon size={16} aria-hidden /> {label}
            </NavLink>
          ))}
        </nav>
        <p className="mt-6 truncate text-sm text-slate-400">{user?.displayName}</p>
        <button onClick={() => logout().then(() => window.location.assign('/'))} className="mt-2 flex items-center gap-2 text-sm text-slate-300">
          <LogOut size={16} aria-hidden /> Log out
        </button>
      </aside>
      <div className="min-w-0 flex-1">
        <Suspense fallback={<Loader />}><Outlet /></Suspense>
      </div>
    </div>
  )
}
