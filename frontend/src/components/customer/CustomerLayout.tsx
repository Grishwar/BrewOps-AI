
import { useEffect, useState } from 'react'
import { Outlet } from 'react-router-dom'
import { Bell, X } from 'lucide-react'

import CustomerNavbar from './CustomerNavbar'
import { useAuth } from '../../context/AuthContext'
import {
  connectNotificationSocket,
  disconnectNotificationSocket,
  type AppNotification,
} from '../../services/notificationService'

function CustomerLayout() {
  const { isAuthenticated, token } = useAuth()

  const [notifications, setNotifications] = useState<AppNotification[]>([])
  const [notification, setNotification] =
    useState<AppNotification | null>(null)

  useEffect(() => {
    if (!isAuthenticated || !token) {
      return
    }

    let isMounted = true

    const client = connectNotificationSocket(
      (incomingNotification) => {
        if (isMounted) {
          setNotifications((previous) =>
            [incomingNotification, ...previous].slice(0, 50)
          )

          setNotification(incomingNotification)
        }
      },
      (error) => {
        console.error('Customer notification connection failed:', error)
      }
    )

    return () => {
      isMounted = false
      void disconnectNotificationSocket(client)
    }
  }, [isAuthenticated, token])

  const clearNotifications = () => {
    setNotifications([])
  }

  return (
    <div className="flex min-h-screen flex-col bg-slate-50">

      <CustomerNavbar
        notifications={notifications}
        onClearNotifications={clearNotifications}
      />

      <main className="mx-auto w-full max-w-7xl flex-1 px-5 py-8">
        <Outlet />
      </main>

      <footer className="border-t border-slate-200 bg-white px-5 py-6 text-center">
        <p className="text-sm text-slate-500">
          © 2026 BrewOps AI. All rights reserved.
        </p>
        <p className="mt-1 text-xs text-slate-400">
          Coffeehouse Intelligence Platform
        </p>
      </footer>

      {/* Real-time Order Notification Toast */}
      {notification && (
        <div className="fixed right-6 top-6 z-[60] w-full max-w-sm rounded-xl border border-amber-200 bg-white p-4 shadow-xl">
          <div className="flex items-start gap-3">

            <div className="rounded-full bg-amber-100 p-2 text-amber-700">
              <Bell size={20} />
            </div>

            <div className="min-w-0 flex-1">
              <h3 className="font-semibold text-slate-900">
                {notification.title}
              </h3>

              <p className="mt-1 text-sm text-slate-600">
                {notification.message}
              </p>

              <p className="mt-2 text-xs text-slate-400">
                {notification.type}
              </p>
            </div>

            <button
              type="button"
              onClick={() => setNotification(null)}
              className="rounded-lg p-1 text-slate-400 transition hover:bg-slate-100 hover:text-slate-700"
              aria-label="Dismiss notification"
            >
              <X size={18} />
            </button>

          </div>
        </div>
      )}

    </div>
  )
}

export default CustomerLayout
