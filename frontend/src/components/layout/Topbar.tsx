
import { useState } from 'react'
import { useNavigate } from 'react-router-dom'

import {
  Bell,
  Search,
  UserCircle,
  ChevronDown,
  LogOut,
  User,
  CheckCheck,
  Trash2,
  X,
} from 'lucide-react'

import { useAuth } from '../../context/AuthContext'
import type { AppNotification } from '../../services/notificationService'

interface TopbarProps {
  notifications: AppNotification[]
  onClearNotifications: () => void
}

function Topbar({
  notifications,
  onClearNotifications,
}: TopbarProps) {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  const [profileOpen, setProfileOpen] = useState(false)
  const [notificationOpen, setNotificationOpen] = useState(false)
  const [readNotifications, setReadNotifications] = useState<number[]>([])

  const unreadCount = notifications.filter(
    (_, index) => !readNotifications.includes(index)
  ).length

  const handleLogout = () => {
    logout()
    setProfileOpen(false)
    setNotificationOpen(false)
    navigate('/login', { replace: true })
  }

  const handleMarkAllRead = () => {
    setReadNotifications(notifications.map((_, index) => index))
  }

  const handleClearNotifications = () => {
    onClearNotifications()
    setReadNotifications([])
  }

  const formattedRole = user?.role
    ?.replace(/_/g, ' ')
    .toLowerCase()
    .replace(/\b\w/g, (char) => char.toUpperCase())

  return (
    <header className="flex h-20 items-center justify-between border-b border-slate-200 bg-white px-8">

      {/* Search */}
      <div className="flex w-96 items-center gap-3 rounded-lg border border-slate-200 bg-slate-50 px-4 py-2.5">
        <Search size={18} className="text-slate-400" />

        <input
          type="text"
          placeholder="Search anything..."
          className="w-full bg-transparent text-sm outline-none"
        />
      </div>

      {/* Right Section */}
      <div className="flex items-center gap-6">

        {/* Notification Center */}
        <div className="relative">

          <button
            type="button"
            onClick={() => {
              setNotificationOpen((previous) => !previous)
              setProfileOpen(false)
            }}
            aria-label={`Notifications, ${unreadCount} unread`}
            aria-expanded={notificationOpen}
            className="relative text-slate-500 transition hover:text-amber-700"
          >
            <Bell size={22} />

            {unreadCount > 0 && (
              <span className="absolute -right-2 -top-2 flex h-5 min-w-5 items-center justify-center rounded-full bg-red-500 px-1 text-[10px] font-bold text-white">
                {unreadCount > 99 ? '99+' : unreadCount}
              </span>
            )}
          </button>

          {notificationOpen && (
            <div className="absolute right-0 top-full z-50 mt-4 w-96 overflow-hidden rounded-xl border border-slate-200 bg-white shadow-xl">

              {/* Header */}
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

              {/* Actions */}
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

              {/* Notification List */}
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
                      New order updates will appear here.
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

              {/* Footer */}
              <div className="border-t border-slate-100 bg-slate-50 px-4 py-3 text-center">
                <p className="text-xs text-slate-500">
                  Showing recent notifications
                </p>
              </div>

            </div>
          )}

        </div>

        <div className="h-8 border-l border-slate-200" />

        {/* Profile Dropdown */}
        <div className="relative">

          <button
            type="button"
            onClick={() => {
              setProfileOpen((previous) => !previous)
              setNotificationOpen(false)
            }}
            aria-expanded={profileOpen}
            aria-haspopup="true"
            className="flex items-center gap-3 rounded-lg px-2 py-1 transition hover:bg-slate-50"
          >

            <UserCircle size={36} className="text-amber-700" />

            <div className="text-left">
              <p className="text-sm font-semibold text-slate-800">
                {user?.name ?? 'User'}
              </p>

              <p className="text-xs text-slate-500">
                {formattedRole ?? 'Unknown Role'}
              </p>
            </div>

            <ChevronDown
              size={16}
              className={`text-slate-400 transition-transform ${
                profileOpen ? 'rotate-180' : ''
              }`}
            />

          </button>

          {profileOpen && (
            <div className="absolute right-0 top-full z-50 mt-3 w-64 overflow-hidden rounded-xl border border-slate-200 bg-white shadow-xl">

              <div className="border-b border-slate-100 px-4 py-4">

                <div className="flex items-center gap-3">

                  <UserCircle
                    size={40}
                    className="shrink-0 text-amber-700"
                  />

                  <div className="min-w-0">
                    <p className="truncate text-sm font-semibold text-slate-800">
                      {user?.name}
                    </p>

                    <p className="truncate text-xs text-slate-500">
                      {user?.email}
                    </p>
                  </div>

                </div>

                <p className="mt-3 inline-block rounded-full bg-amber-50 px-3 py-1 text-xs font-medium text-amber-800">
                  {formattedRole}
                </p>

              </div>

              <div className="p-2">

                <button
                  type="button"
                  onClick={() => setProfileOpen(false)}
                  className="flex w-full items-center gap-3 rounded-lg px-3 py-2.5 text-sm text-slate-600 transition hover:bg-slate-100"
                >
                  <User size={17} />
                  Account Information
                </button>

                <button
                  type="button"
                  onClick={handleLogout}
                  className="flex w-full items-center gap-3 rounded-lg px-3 py-2.5 text-sm text-red-600 transition hover:bg-red-50"
                >
                  <LogOut size={17} />
                  Sign Out
                </button>

              </div>

            </div>
          )}

        </div>

      </div>

    </header>
  )
}

export default Topbar
