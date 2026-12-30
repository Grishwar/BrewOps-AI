
import { useEffect, useState } from 'react'
import {
  RefreshCw,
  ClipboardList,
  Coffee,
  CheckCircle2,
  XCircle,
} from 'lucide-react'
import { useAuth } from '../../context/AuthContext'

const API_URL = (
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081'
).replace(/\/+$/, '')

interface OrderItem {
  productId: number
  productName: string
  quantity: number
  unitPrice: number
  subtotal: number
}

interface CustomerOrder {
  id: number
  branchId: number
  branchName: string
  customerId: number
  customerName: string
  totalAmount: number
  status: string
  items: OrderItem[]
  createdAt: string
}

function OrderHistory() {
  const { token } = useAuth()

  const [orders, setOrders] = useState<CustomerOrder[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const fetchHistory = async () => {
    if (!token) {
      setError('Please log in to view your order history.')
      setLoading(false)
      return
    }

    try {
      setLoading(true)
      setError('')

      const response = await fetch(`${API_URL}/api/orders/my`, {
        headers: {
          Authorization: `Bearer ${token}`,
        },
      })

      if (!response.ok) {
        throw new Error(
          response.status === 401 || response.status === 403
            ? 'Your session may have expired. Please sign in again.'
            : 'Unable to fetch your order history.'
        )
      }

      const data = await response.json()
      setOrders(Array.isArray(data) ? data : [])
    } catch (err) {
      setError(
        err instanceof Error ? err.message : 'Something went wrong.'
      )
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    fetchHistory()
  }, [token])

  const historyOrders = orders.filter((order) =>
    ['COMPLETED', 'CANCELLED'].includes(order.status?.toUpperCase())
  )

  const completedOrders = historyOrders.filter(
    (order) => order.status.toUpperCase() === 'COMPLETED'
  )

  const cancelledOrders = historyOrders.filter(
    (order) => order.status.toUpperCase() === 'CANCELLED'
  )

  return (
    <section className="space-y-7">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-3xl font-bold text-slate-900">
            Order History
          </h1>
          <p className="mt-2 text-slate-500">
            View your completed and cancelled purchases.
          </p>
        </div>

        <button
          onClick={fetchHistory}
          disabled={loading}
          className="flex items-center justify-center gap-2 rounded-lg border border-slate-200 bg-white px-4 py-2 text-sm font-medium hover:bg-slate-50 disabled:opacity-50"
        >
          <RefreshCw
            size={16}
            className={loading ? 'animate-spin' : ''}
          />
          Refresh History
        </button>
      </div>

      {/* History Summary */}
      <div className="grid gap-4 sm:grid-cols-2">
        <div className="flex items-center gap-4 rounded-xl border border-slate-200 bg-white p-5">
          <div className="rounded-lg bg-green-50 p-3">
            <CheckCircle2 size={24} className="text-green-700" />
          </div>
          <div>
            <p className="text-sm text-slate-500">Completed Orders</p>
            <p className="text-2xl font-bold text-green-700">
              {completedOrders.length}
            </p>
          </div>
        </div>

        <div className="flex items-center gap-4 rounded-xl border border-slate-200 bg-white p-5">
          <div className="rounded-lg bg-red-50 p-3">
            <XCircle size={24} className="text-red-600" />
          </div>
          <div>
            <p className="text-sm text-slate-500">Cancelled Orders</p>
            <p className="text-2xl font-bold text-red-600">
              {cancelledOrders.length}
            </p>
          </div>
        </div>
      </div>

      {/* Loading */}
      {loading && (
        <div className="rounded-xl bg-white p-12 text-center">
          <RefreshCw
            size={30}
            className="mx-auto animate-spin text-amber-800"
          />
          <p className="mt-4 text-sm text-slate-500">
            Loading your order history...
          </p>
        </div>
      )}

      {/* Error */}
      {!loading && error && (
        <div className="rounded-xl border border-red-200 bg-red-50 p-6 text-center text-red-700">
          <p>{error}</p>
          <button
            onClick={fetchHistory}
            className="mt-4 rounded-lg bg-red-700 px-5 py-2 text-white"
          >
            Try Again
          </button>
        </div>
      )}

      {/* Empty History */}
      {!loading && !error && historyOrders.length === 0 && (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-12 text-center">
          <ClipboardList
            size={48}
            className="mx-auto text-amber-800"
          />

          <h2 className="mt-4 text-xl font-semibold text-slate-900">
            No Order History Yet
          </h2>

          <p className="mt-2 text-sm text-slate-500">
            Your completed and cancelled orders will appear here.
          </p>
        </div>
      )}

      {/* History Orders */}
      {!loading && !error && historyOrders.length > 0 && (
        <div className="space-y-5">
          {historyOrders.map((order) => {
            const isCompleted =
              order.status.toUpperCase() === 'COMPLETED'

            return (
              <article
                key={order.id}
                className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm"
              >
                <div className="flex flex-col justify-between gap-4 border-b border-slate-100 p-5 sm:flex-row sm:items-center">
                  <div>
                    <p className="text-xs text-slate-400">
                      ORDER ID
                    </p>

                    <h2 className="mt-1 text-lg font-bold text-slate-900">
                      #{order.id}
                    </h2>

                    <p className="mt-1 text-sm text-slate-500">
                      {order.branchName}
                    </p>

                    <p className="mt-1 text-xs text-slate-400">
                      {new Date(order.createdAt).toLocaleString()}
                    </p>
                  </div>

                  <div className="flex flex-col items-start gap-2 sm:items-end">
                    <span
                      className={`rounded-full px-4 py-2 text-xs font-bold ${
                        isCompleted
                          ? 'bg-green-100 text-green-800'
                          : 'bg-red-100 text-red-800'
                      }`}
                    >
                      {order.status}
                    </span>

                    <span className="text-lg font-bold text-amber-800">
                      ₹{Number(order.totalAmount).toFixed(2)}
                    </span>
                  </div>
                </div>

                <div className="space-y-4 p-5">
                  {order.items?.map((item, index) => (
                    <div
                      key={`${order.id}-${item.productId}-${index}`}
                      className="flex items-center justify-between gap-4"
                    >
                      <div className="flex items-center gap-3">
                        <div className="rounded-lg bg-amber-50 p-3">
                          <Coffee
                            size={20}
                            className="text-amber-800"
                          />
                        </div>

                        <div>
                          <p className="font-semibold text-slate-800">
                            {item.productName}
                          </p>
                          <p className="text-xs text-slate-500">
                            Quantity: {item.quantity}
                          </p>
                        </div>
                      </div>

                      <p className="font-semibold text-slate-800">
                        ₹{Number(item.subtotal).toFixed(2)}
                      </p>
                    </div>
                  ))}
                </div>

                <div
                  className={`flex items-center gap-2 px-5 py-3 text-sm font-medium ${
                    isCompleted
                      ? 'bg-green-50 text-green-800'
                      : 'bg-red-50 text-red-800'
                  }`}
                >
                  {isCompleted ? (
                    <CheckCircle2 size={18} />
                  ) : (
                    <XCircle size={18} />
                  )}

                  {isCompleted
                    ? 'Order completed successfully.'
                    : 'This order was cancelled.'}
                </div>
              </article>
            )
          })}
        </div>
      )}
    </section>
  )
}

export default OrderHistory
