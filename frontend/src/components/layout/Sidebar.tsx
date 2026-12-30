
import { NavLink, useNavigate } from 'react-router-dom'

import {
  LayoutDashboard,
  Building2,
  Coffee,
  Package,
  ClipboardList,
  BarChart3,
  Users,
  Settings,
  LogOut,
  Sparkles,
  ChartNoAxesCombined,
  ChefHat,
} from 'lucide-react'

import { useAuth } from '../../context/AuthContext'

interface NavigationItem {
  name: string
  path: string
  icon: typeof LayoutDashboard
  roles: string[]
}

const navigation: NavigationItem[] = [
  {
    name: 'Dashboard',
    path: '/dashboard',
    icon: LayoutDashboard,
    roles: [
      'SUPER_ADMIN',
      'BRANCH_MANAGER',
      'STAFF',
      'BUSINESS_ANALYST',
    ],
  },
  {
    name: 'Branches',
    path: '/branches',
    icon: Building2,
    roles: ['SUPER_ADMIN'],
  },
  {
    name: 'Products',
    path: '/products',
    icon: Coffee,
    roles: ['SUPER_ADMIN'],
  },
  {
    name: 'Recipe Management',
    path: '/recipes',
    icon: ChefHat,
    roles: ['SUPER_ADMIN'],
  },
  {
    name: 'Inventory',
    path: '/inventory',
    icon: Package,
    roles: [
      'SUPER_ADMIN',
      'BRANCH_MANAGER',
    ],
  },
  {
    name: 'Orders',
    path: '/orders',
    icon: ClipboardList,
    roles: [
      'SUPER_ADMIN',
      'BRANCH_MANAGER',
      'STAFF',
    ],
  },
  {
    name: 'Reports',
    path: '/reports',
    icon: BarChart3,
    roles: [
      'SUPER_ADMIN',
      'BRANCH_MANAGER',
      'BUSINESS_ANALYST',
    ],
  },
  {
    name: 'Sales Intelligence',
    path: '/sales-intelligence',
    icon: ChartNoAxesCombined,
    roles: [
      'SUPER_ADMIN',
      'BRANCH_MANAGER',
      'BUSINESS_ANALYST',
    ],
  },
  {
    name: 'Users',
    path: '/users',
    icon: Users,
    roles: ['SUPER_ADMIN'],
  },
  {
    name: 'Settings',
    path: '/settings',
    icon: Settings,
    roles: ['SUPER_ADMIN'],
  },
]

function Sidebar() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  const filteredNavigation = navigation.filter((item) =>
    item.roles.includes(user?.role ?? '')
  )

  const handleLogout = () => {
    logout()
    navigate('/login', { replace: true })
  }

  return (
    <aside className="flex min-h-screen w-64 flex-col border-r border-slate-800 bg-slate-950 text-white">

      {/* Brand */}
      <div className="flex items-center gap-3 border-b border-slate-800 px-6 py-6">
        <div className="rounded-lg bg-amber-600 p-2">
          <Coffee size={24} />
        </div>

        <div>
          <h1 className="text-lg font-bold">
            BrewOps AI
          </h1>

          <p className="text-xs text-slate-400">
            Operations Platform
          </p>
        </div>
      </div>

      {/* Navigation */}
      <nav className="flex-1 space-y-2 px-4 py-6">

        <p className="mb-4 px-3 text-xs font-semibold uppercase tracking-wider text-slate-500">
          Main Menu
        </p>

        {filteredNavigation.map((item) => {
          const Icon = item.icon

          return (
            <NavLink
              key={item.path}
              to={item.path}
              className={({ isActive }) =>
                `flex items-center gap-3 rounded-lg px-3 py-3 text-sm transition ${
                  isActive
                    ? 'bg-amber-700 text-white'
                    : 'text-slate-400 hover:bg-slate-800 hover:text-white'
                }`
              }
            >
              <Icon size={19} />
              <span>{item.name}</span>
            </NavLink>
          )
        })}

        {/* AI Insights */}
        <div className="mt-8 rounded-xl border border-amber-800/40 bg-amber-900/20 p-4">
          <Sparkles
            size={20}
            className="mb-2 text-amber-400"
          />

          <p className="text-sm font-semibold">
            AI Insights
          </p>

          <p className="mt-1 text-xs text-slate-400">
            Smarter coffeehouse operations.
          </p>
        </div>

      </nav>

      {/* Logged-in User */}
      <div className="border-t border-slate-800 px-4 py-3">
        <p className="truncate text-sm font-semibold text-white">
          {user?.name ?? 'User'}
        </p>

        <p className="text-xs text-slate-400">
          {user?.role?.replace(/_/g, ' ') ?? 'Unknown Role'}
        </p>

        <p className="truncate text-xs text-slate-500">
          {user?.email}
        </p>
      </div>

      {/* Logout */}
      <div className="border-t border-slate-800 p-4">
        <button
          onClick={handleLogout}
          className="flex w-full items-center gap-3 rounded-lg px-3 py-3 text-sm text-slate-400 transition hover:bg-red-950 hover:text-red-400"
        >
          <LogOut size={19} />
          Sign Out
        </button>
      </div>

    </aside>
  )
}

export default Sidebar
