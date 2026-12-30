
import { useState } from 'react'
import { Link, NavLink, useNavigate } from 'react-router-dom'

import {
  Coffee,
  Home,
  Menu,
  ShoppingCart,
  ClipboardList,
  User,
  LogOut,
  History,
  Bell,
  X,
  CheckCheck,
  Trash2,
} from 'lucide-react'

import { useAuth } from '../../context/AuthContext'
import { useCart } from '../../context/CartContext'
import type { AppNotification } from '../../services/notificationService'

interface CustomerNavbarProps {
  notifications: AppNotification[]
  onClearNotifications: () => void
}

function CustomerNavbar({
  notifications,
  onClearNotifications,
}: CustomerNavbarProps) {
  const { user, logout } = useAuth()
  const { cartCount } = useCart()
  const navigate = useNavigate()

  const [notificationOpen, setNotificationOpen] = useState(false)
  const [readNotifications, setReadNotifications] = useState<number[]>([])

  const unreadCount = notifications.filter(
    (_, index) => !readNotifications.includes(index)
  ).length

  const handleLogout = () => {
    logout()
    navigate('/login', { replace: true })
  }

  const handleMarkAllRead = () => {
    setReadNotifications(notifications.map((_, index) => index))
  }

  const handleClearNotifications = () => {
    onClearNotifications()
    setReadNotifications([])
  }

  const links = [
    { name: 'Home', path: '/customer/home', icon: Home },
    { name: 'Menu', path: '/customer/menu', icon: Menu },
    { name: 'My Orders', path: '/customer/orders', icon: ClipboardList },
    { name: 'History', path: '/customer/history', icon: History },
    { name: 'Profile', path: '/customer/profile', icon: User },
  ]

  return (
    <header className="sticky top-0 z-50 border-b border-slate-200 bg-white shadow-sm">
      <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-4 px-5 py-4">

        <Link
          to="/customer/home"
          className="flex items-center gap-3"
        >
          <div className="rounded-xl bg-amber-800 p-2.5">
            <Coffee size={24} className="text-white" />
          </div>

          <div>
            <h1 className="text-xl font-bold text-slate-900">
              BrewOps AI
            </h1>
            <p className="text-xs text-slate-500">
              Customer Portal
            </p>
          </div>
        </Link>

        <nav className="flex flex-wrap items-center gap-2">
          {links.map((link) => {
            const Icon = link.icon

            return (
              <NavLink
                key={link.path}
                to={link.path}
                className={({ isActive }) =>
                  `flex items-center gap-2 rounded-lg px-3 py-2 text-sm font-medium transition ${
                    isActive
                      ? 'bg-amber-100 text-amber-900'
                      : 'text-slate-600 hover:bg-slate-100'
                  }`
                }
              >
                <Icon size={17} />
                <span className="hidden lg:inline">{link.name}</span>
              </NavLink>
            )
          })}

          <NavLink
            to="/customer/cart"
            aria-label={`Shopping cart with ${cartCount} items`}
            className={({ isActive }) =>
              `relative flex items-center gap-2 rounded-lg px-3 py-2 text-sm font-medium ${
                isActive
                  ? 'bg-amber-100 text-amber-900'
                  : 'text-slate-600 hover:bg-slate-100'
              }`
            }
          >
            <ShoppingCart size={19} />
            <span className="hidden lg:inline">Cart</span>

            {cartCount > 0 && (
              <span className="absolute -right-1 -top-1 flex h-5 min-w-5 items-center justify-center rounded-full bg-red-600 px-1 text-xs font-bold text-white">
                {cartCount}
              </span>
            )}
          </NavLink>
        </nav>

        <div className="flex items-center gap-4">

          {/* Customer Notification Center */}
          <div className="relative">

            <button
              type="button"
              onClick={() => setNotificationOpen((previous) => !previous)}
              aria-label={`Notifications, ${unreadCount} unread`}
              aria-expanded={notificationOpen}
              className="relative rounded-lg p-2 text-slate-600 transition hover:bg-amber-50 hover:text-amber-800"
            >
              <Bell size={21} />

              {unreadCount > 0 && (
                <span className="absolute -right-1 -top-1 flex h-5 min-w-5 items-center justify-center rounded-full bg-red-600 px-1 text-[10px] font-bold text-white">
                  {unreadCount > 99 ? '99+' : unreadCount}
                </span>
              )}
            </button>

            {notificationOpen && (
              <div className="absolute right-0 top-full z-50 mt-4 w-80 overflow-hidden rounded-xl border border-slate-200 bg-white shadow-xl sm:w-96">

                <div className="flex items-center justify-between border-b border-slate-100 px-4 py-4">
                  <div>
                    <h3 className="font-semibold text-slate-800">
                      Notifications
                    </h3>
                    <p className="text-xs text-slate-500">
                      {unreadCount} unread notifications
                    </p>
                  </div>

                  <button
                    type="button"
                    onClick={() => setNotificationOpen(false)}
                    aria-label="Close notifications"
                    className="rounded-lg p-1 text-slate-400 hover:bg-slate-100"
                  >
                    <X size={18} />
                  </button>
                </div>

                {notifications.length > 0 && (
                  <div className="flex items-center justify-between border-b border-slate-100 px-4 py-2">

                    <button
                      type="button"
                      onClick={handleMarkAllRead}
                      className="flex items-center gap-1.5 text-xs font-medium text-amber-700 hover:text-amber-900"
                    >
                      <CheckCheck size={15} />
                      Mark all as read
                    </button>

                    <button
                      type="button"
                      onClick={handleClearNotifications}
                      className="flex items-center gap-1.5 text-xs font-medium text-red-600 hover:text-red-800"
                    >
                      <Trash2 size={14} />
                      Clear all
                    </button>

                  </div>
                )}

                <div className="max-h-96 overflow-y-auto">

                  {notifications.length === 0 ? (
                    <div className="px-5 py-10 text-center">
                      <Bell
                        size={30}
                        className="mx-auto mb-3 text-slate-300"
                      />
                      <p className="text-sm font-medium text-slate-600">
                        No notifications yet
                      </p>
                      <p className="mt-1 text-xs text-slate-400">
                        Your order updates will appear here.
                      </p>
                    </div>
                  ) : (
                    notifications.map((item, index) => {
                      const isRead = readNotifications.includes(index)

                      return (
                        <div
                          key={`${item.timestamp}-${index}`}
                          onClick={() => {
                            setReadNotifications((previous) =>
                              previous.includes(index)
                                ? previous
                                : [...previous, index]
                            )
                          }}
                          className={`flex cursor-pointer gap-3 border-b border-slate-100 px-4 py-4 transition hover:bg-slate-50 ${
                            isRead ? 'bg-white' : 'bg-amber-50/50'
                          }`}
                        >
                          <div className="mt-1 rounded-full bg-amber-100 p-2 text-amber-700">
                            <Bell size={16} />
                          </div>

                          <div className="min-w-0 flex-1">
                            <div className="flex items-start justify-between gap-2">
                              <p className="text-sm font-semibold text-slate-800">
                                {item.title}
                              </p>

                              {!isRead && (
                                <span className="mt-1 h-2 w-2 shrink-0 rounded-full bg-amber-600" />
                              )}
                            </div>

                            <p className="mt-1 text-xs leading-5 text-slate-600">
                              {item.message}
                            </p>

                            <p className="mt-2 text-[11px] text-slate-400">
                              {item.timestamp
                                ? new Date(item.timestamp).toLocaleString()
                                : 'Just now'}
                            </p>
                          </div>
                        </div>
                      )
                    })
                  )}

                </div>

                <div className="border-t border-slate-100 bg-slate-50 px-4 py-3 text-center">
                  <p className="text-xs text-slate-500">
                    Showing recent notifications
                  </p>
                </div>

              </div>
            )}

          </div>

          <div className="hidden h-8 border-l border-slate-200 sm:block" />

          <div className="hidden text-right sm:block">
            <p className="text-sm font-semibold text-slate-800">
              {user?.name || 'Customer'}
            </p>
            <p className="text-xs text-slate-500">
              Customer
            </p>
          </div>

          <button
            onClick={handleLogout}
            className="flex items-center gap-2 rounded-lg border border-slate-200 px-3 py-2 text-sm font-medium text-red-600 hover:bg-red-50"
          >
            <LogOut size={17} />
            <span className="hidden sm:inline">Logout</span>
          </button>

        </div>
      </div>
    </header>
  )
}

export default CustomerNavbar
