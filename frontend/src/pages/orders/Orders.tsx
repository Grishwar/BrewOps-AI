
import { useCallback, useEffect, useMemo, useState } from 'react'
import {
  Search,
  RefreshCw,
  ShoppingBag,
  AlertCircle,
  CheckCircle,
  ArrowRight,
  X,
} from 'lucide-react'

interface OrderItem {
  productId: number
  productName: string
  quantity: number
  unitPrice: number
  subtotal: number
}

interface Order {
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

interface BranchAssignment {
  id: number
  branchId: number
  branchName: string
  userId: number
  userName: string
  userEmail: string
  role: string
  assignedAt: string
  active: boolean
}

interface StoredUser {
  role?: string | { name?: string }
}

const API_URL = 'http://localhost:8081/api'

const nextStatuses: Record<string, string[]> = {
  PENDING: ['CONFIRMED', 'CANCELLED'],
  CONFIRMED: ['PREPARING', 'CANCELLED'],
  PREPARING: ['READY'],
  READY: ['COMPLETED'],
  COMPLETED: [],
  CANCELLED: [],
}

function Orders() {
  const [orders, setOrders] = useState<Order[]>([])
  const [selectedOrder, setSelectedOrder] = useState<Order | null>(null)
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [selectedStatuses, setSelectedStatuses] =
    useState<Record<number, string>>({})
  const [loading, setLoading] = useState(true)
  const [updatingId, setUpdatingId] = useState<number | null>(null)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [branchName, setBranchName] = useState('')

  // Read the logged-in user's role
  const getCurrentRole = (): string => {
    const storedUser = localStorage.getItem('brewops_user')

    if (!storedUser) {
      throw new Error('User session not found. Please login again.')
    }

    const user: StoredUser = JSON.parse(storedUser)

    const role =
      typeof user.role === 'string'
        ? user.role
        : user.role?.name

    if (!role) {
      throw new Error('Unable to identify your user role.')
    }

    return role.toUpperCase()
  }

  // Fetch orders according to the logged-in user's role
  const fetchOrders = useCallback(async () => {
    try {
      setLoading(true)
      setError('')
      setSuccess('')

      const token = localStorage.getItem('brewops_token')

      if (!token) {
        throw new Error('Token not found. Please login again.')
      }

      const headers = {
        Authorization: `Bearer ${token}`,
        'Content-Type': 'application/json',
      }

      const role = getCurrentRole()

      // SUPER_ADMIN and BUSINESS_ANALYST can view global orders
      if (role === 'SUPER_ADMIN' || role === 'BUSINESS_ANALYST') {
        const response = await fetch(`${API_URL}/orders`, {
          headers,
        })

        if (!response.ok) {
          throw new Error(
            `Unable to fetch orders (${response.status})`
          )
        }

        const data = await response.json()

        setOrders(
          Array.isArray(data) ? data : data.content || []
        )
        setBranchName('')
        return
      }

      // BRANCH_MANAGER and STAFF retrieve their own assignments
      if (role === 'BRANCH_MANAGER' || role === 'STAFF') {
        const assignmentResponse = await fetch(
          `${API_URL}/branch-staff/my-assignments`,
          { headers }
        )

        if (!assignmentResponse.ok) {
          throw new Error(
            `Unable to fetch branch assignments (${assignmentResponse.status})`
          )
        }

        const assignments: BranchAssignment[] =
          await assignmentResponse.json()

        const activeAssignments = assignments.filter(
          assignment => assignment.active
        )

        if (activeAssignments.length === 0) {
          setOrders([])
          setBranchName('')
          throw new Error(
            'No active branch assignment found for your account.'
          )
        }

        // Retrieve orders for every assigned branch
        const branchOrderResults = await Promise.all(
          activeAssignments.map(async assignment => {
            const response = await fetch(
              `${API_URL}/orders/branch/${assignment.branchId}`,
              { headers }
            )

            if (!response.ok) {
              throw new Error(
                `Unable to fetch orders for ${assignment.branchName} (${response.status})`
              )
            }

            const data = await response.json()

            return {
              branchName: assignment.branchName,
              orders: Array.isArray(data) ? data : [],
            }
          })
        )

        const allOrders = branchOrderResults.flatMap(
          result => result.orders
        )

        // Avoid duplicate orders if assignments overlap
        const uniqueOrders = Array.from(
          new Map(allOrders.map(order => [order.id, order])).values()
        )

        setOrders(uniqueOrders)

        setBranchName(
          activeAssignments.length === 1
            ? activeAssignments[0].branchName
            : `${activeAssignments.length} Assigned Branches`
        )

        return
      }

      throw new Error(
        'You do not have permission to access Order Management.'
      )
    } catch (err) {
      setOrders([])
      setBranchName('')
      setError(
        err instanceof Error
          ? err.message
          : 'Failed to fetch orders.'
      )
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    fetchOrders()
  }, [fetchOrders])

  // Update order status
  const updateOrderStatus = async (order: Order) => {
    const newStatus = selectedStatuses[order.id]

    if (!newStatus) {
      setError('Please select a new status.')
      return
    }

    if (newStatus === 'CANCELLED') {
      const confirmed = window.confirm(
        `Are you sure you want to cancel Order #${order.id}?`
      )

      if (!confirmed) return
    }

    try {
      setUpdatingId(order.id)
      setError('')
      setSuccess('')

      const token = localStorage.getItem('brewops_token')

      if (!token) {
        throw new Error('Token not found. Please login again.')
      }

      const response = await fetch(
        `${API_URL}/orders/${order.id}/status`,
        {
          method: 'PUT',
          headers: {
            Authorization: `Bearer ${token}`,
            'Content-Type': 'application/json',
          },
          body: JSON.stringify({
            status: newStatus,
          }),
        }
      )

      if (!response.ok) {
        const message = await response.text()
        throw new Error(
          message || `Status update failed (${response.status})`
        )
      }

      setSuccess(
        `Order #${order.id} successfully updated to ${newStatus}.`
      )

      setSelectedStatuses(previous => {
        const updated = { ...previous }
        delete updated[order.id]
        return updated
      })

      await fetchOrders()
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Failed to update order status.'
      )
    } finally {
      setUpdatingId(null)
    }
  }

  // Search and status filtering
  const filteredOrders = useMemo(() => {
    return orders.filter(order => {
      const searchValue = search.toLowerCase()

      const matchesSearch =
        String(order.id).includes(searchValue) ||
        order.customerName?.toLowerCase().includes(searchValue) ||
        order.branchName?.toLowerCase().includes(searchValue)

      const matchesStatus =
        statusFilter === 'ALL' ||
        order.status?.toUpperCase() === statusFilter

      return matchesSearch && matchesStatus
    })
  }, [orders, search, statusFilter])

  const formatCurrency = (amount: number) =>
    new Intl.NumberFormat('en-IN', {
      style: 'currency',
      currency: 'INR',
      minimumFractionDigits: 2,
    }).format(amount)

  const getStatusStyle = (status: string) => {
    switch (status?.toUpperCase()) {
      case 'COMPLETED':
        return 'bg-emerald-50 text-emerald-700'
      case 'READY':
        return 'bg-blue-50 text-blue-700'
      case 'PREPARING':
        return 'bg-indigo-50 text-indigo-700'
      case 'CONFIRMED':
        return 'bg-purple-50 text-purple-700'
      case 'PENDING':
        return 'bg-amber-50 text-amber-700'
      case 'CANCELLED':
        return 'bg-red-50 text-red-700'
      default:
        return 'bg-slate-100 text-slate-700'
    }
  }

  // Business Analyst is strictly read-only
  const canUpdateOrders = (() => {
    try {
      const role = getCurrentRole()
      return (
        role === 'SUPER_ADMIN' ||
        role === 'BRANCH_MANAGER' ||
        role === 'STAFF'
      )
    } catch {
      return false
    }
  })()

  return (
    <div className="space-y-6">

      {/* Header */}
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">
            Order Management
          </h1>

          <p className="mt-1 text-sm text-slate-500">
            Track and manage customer orders.
          </p>

          {branchName && (
            <p className="mt-1 text-sm font-medium text-amber-800">
              {branchName}
            </p>
          )}
        </div>

        <button
          onClick={fetchOrders}
          disabled={loading}
          className="flex items-center justify-center gap-2 rounded-lg border bg-white px-4 py-2.5 text-sm font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-50"
        >
          <RefreshCw
            size={17}
            className={loading ? 'animate-spin' : ''}
          />
          Refresh Orders
        </button>
      </div>

      {/* Summary Cards */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <div className="rounded-xl border bg-white p-5">
          <p className="text-sm text-slate-500">Total Orders</p>
          <h2 className="mt-2 text-2xl font-bold">
            {orders.length}
          </h2>
        </div>

        <div className="rounded-xl border bg-white p-5">
          <p className="text-sm text-slate-500">Pending</p>
          <h2 className="mt-2 text-2xl font-bold text-amber-600">
            {orders.filter(o => o.status === 'PENDING').length}
          </h2>
        </div>

        <div className="rounded-xl border bg-white p-5">
          <p className="text-sm text-slate-500">Ready</p>
          <h2 className="mt-2 text-2xl font-bold text-blue-600">
            {orders.filter(o => o.status === 'READY').length}
          </h2>
        </div>

        <div className="rounded-xl border bg-white p-5">
          <p className="text-sm text-slate-500">Completed</p>
          <h2 className="mt-2 text-2xl font-bold text-emerald-600">
            {orders.filter(o => o.status === 'COMPLETED').length}
          </h2>
        </div>
      </div>

      {/* Notifications */}
      {success && (
        <div className="flex items-center gap-2 rounded-lg border border-emerald-200 bg-emerald-50 p-4 text-sm text-emerald-700">
          <CheckCircle size={18} />
          {success}
        </div>
      )}

      {error && (
        <div className="flex items-center gap-2 rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-700">
          <AlertCircle size={18} />
          {error}
        </div>
      )}

      {/* Search and Filter */}
      <div className="flex flex-col gap-3 sm:flex-row">
        <div className="flex max-w-sm flex-1 items-center gap-3 rounded-lg border bg-white px-4 py-3">
          <Search size={18} className="text-slate-400" />

          <input
            value={search}
            onChange={e => setSearch(e.target.value)}
            placeholder="Search order ID, customer, branch..."
            className="w-full text-sm outline-none"
          />
        </div>

        <select
          value={statusFilter}
          onChange={e => setStatusFilter(e.target.value)}
          className="rounded-lg border bg-white px-4 py-3 text-sm outline-none"
        >
          <option value="ALL">All Statuses</option>
          <option value="PENDING">Pending</option>
          <option value="CONFIRMED">Confirmed</option>
          <option value="PREPARING">Preparing</option>
          <option value="READY">Ready</option>
          <option value="COMPLETED">Completed</option>
          <option value="CANCELLED">Cancelled</option>
        </select>
      </div>

      {/* Orders Table */}
      <div className="overflow-x-auto rounded-xl border bg-white">
        <table className="w-full min-w-[1100px] text-left text-sm">
          <thead className="bg-slate-50 text-slate-500">
            <tr>
              <th className="p-4">Order ID</th>
              <th className="p-4">Customer</th>
              <th className="p-4">Branch</th>
              <th className="p-4">Items</th>
              <th className="p-4">Amount</th>
              <th className="p-4">Status</th>
              {canUpdateOrders && (
                <th className="p-4">Update Status</th>
              )}
              <th className="p-4">Date</th>
            </tr>
          </thead>

          <tbody>
            {loading ? (
              <tr>
                <td
                  colSpan={canUpdateOrders ? 8 : 7}
                  className="p-10 text-center text-slate-500"
                >
                  Loading orders...
                </td>
              </tr>
            ) : filteredOrders.length === 0 ? (
              <tr>
                <td
                  colSpan={canUpdateOrders ? 8 : 7}
                  className="p-10 text-center"
                >
                  <ShoppingBag
                    className="mx-auto mb-3 text-slate-400"
                    size={30}
                  />
                  <p className="font-medium text-slate-700">
                    No orders found
                  </p>
                </td>
              </tr>
            ) : (
              filteredOrders.map(order => {
                const availableStatuses =
                  nextStatuses[order.status?.toUpperCase()] || []

                return (
                  <tr
                    key={order.id}
                    className="border-t border-slate-100 hover:bg-slate-50"
                  >
                    {/* Clickable Order ID */}
                    <td className="p-4 font-semibold">
                      <button
                        type="button"
                        onClick={() => setSelectedOrder(order)}
                        className="text-amber-800 hover:text-amber-950 hover:underline"
                      >
                        #{order.id}
                      </button>
                    </td>

                    <td className="p-4">
                      <p className="font-medium">
                        {order.customerName}
                      </p>
                      <p className="text-xs text-slate-400">
                        Customer ID: {order.customerId}
                      </p>
                    </td>

                    <td className="p-4">
                      {order.branchName}
                    </td>

                    <td className="p-4">
                      {order.items?.length || 0} item(s)
                    </td>

                    <td className="p-4 font-semibold">
                      {formatCurrency(order.totalAmount)}
                    </td>

                    <td className="p-4">
                      <span
                        className={`rounded-full px-3 py-1 text-xs font-medium ${getStatusStyle(order.status)}`}
                      >
                        {order.status}
                      </span>
                    </td>

                    {canUpdateOrders && (
                      <td className="p-4">
                        {availableStatuses.length > 0 ? (
                          <div className="flex items-center gap-2">
                            <select
                              value={selectedStatuses[order.id] || ''}
                              onChange={e =>
                                setSelectedStatuses(previous => ({
                                  ...previous,
                                  [order.id]: e.target.value,
                                }))
                              }
                              className="max-w-[130px] rounded-lg border bg-white px-2 py-2 text-xs"
                            >
                              <option value="">
                                Select status
                              </option>

                              {availableStatuses.map(status => (
                                <option
                                  key={status}
                                  value={status}
                                >
                                  {status}
                                </option>
                              ))}
                            </select>

                            <button
                              onClick={() => updateOrderStatus(order)}
                              disabled={
                                !selectedStatuses[order.id] ||
                                updatingId === order.id
                              }
                              className="flex items-center gap-1 rounded-lg bg-amber-800 px-3 py-2 text-xs font-medium text-white hover:bg-amber-900 disabled:cursor-not-allowed disabled:opacity-40"
                            >
                              {updatingId === order.id
                                ? 'Updating...'
                                : 'Update'}

                              <ArrowRight size={13} />
                            </button>
                          </div>
                        ) : (
                          <span className="text-xs text-slate-400">
                            No further actions
                          </span>
                        )}
                      </td>
                    )}

                    <td className="p-4 text-xs text-slate-500">
                      {new Date(order.createdAt).toLocaleString('en-IN')}
                    </td>
                  </tr>
                )
              })
            )}
          </tbody>
        </table>
      </div>

      <p className="text-xs text-slate-400">
        Showing {filteredOrders.length} of {orders.length} orders.
      </p>

      {/* Order Details Modal */}
      {selectedOrder && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4"
          onClick={() => setSelectedOrder(null)}
        >
          <div
            role="dialog"
            aria-modal="true"
            aria-labelledby="order-details-title"
            className="w-full max-w-2xl max-h-[90vh] overflow-y-auto rounded-xl bg-white shadow-xl"
            onClick={e => e.stopPropagation()}
          >
            {/* Modal Header */}
            <div className="flex items-center justify-between border-b p-5">
              <div>
                <h2
                  id="order-details-title"
                  className="text-xl font-bold text-slate-900"
                >
                  Order #{selectedOrder.id}
                </h2>
                <p className="mt-1 text-sm text-slate-500">
                  Order details and purchased items
                </p>
              </div>

              <button
                type="button"
                onClick={() => setSelectedOrder(null)}
                className="rounded-lg p-2 text-slate-500 hover:bg-slate-100"
                aria-label="Close order details"
              >
                <X size={20} />
              </button>
            </div>

            {/* Order Information */}
            <div className="space-y-5 p-5">
              <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                <div>
                  <p className="text-xs text-slate-500">Customer</p>
                  <p className="mt-1 font-medium">
                    {selectedOrder.customerName}
                  </p>
                </div>

                <div>
                  <p className="text-xs text-slate-500">Customer ID</p>
                  <p className="mt-1 font-medium">
                    {selectedOrder.customerId}
                  </p>
                </div>

                <div>
                  <p className="text-xs text-slate-500">Branch</p>
                  <p className="mt-1 font-medium">
                    {selectedOrder.branchName}
                  </p>
                </div>

                <div>
                  <p className="text-xs text-slate-500">Order Status</p>
                  <span
                    className={`mt-1 inline-block rounded-full px-3 py-1 text-xs font-medium ${getStatusStyle(selectedOrder.status)}`}
                  >
                    {selectedOrder.status}
                  </span>
                </div>

                <div>
                  <p className="text-xs text-slate-500">Order Date</p>
                  <p className="mt-1 font-medium">
                    {new Date(selectedOrder.createdAt).toLocaleString('en-IN')}
                  </p>
                </div>
              </div>

              {/* Ordered Items */}
              <div>
                <h3 className="mb-3 font-semibold text-slate-900">
                  Ordered Items
                </h3>

                <div className="overflow-x-auto rounded-lg border">
                  <table className="w-full text-left text-sm">
                    <thead className="bg-slate-50 text-slate-500">
                      <tr>
                        <th className="p-3">Product</th>
                        <th className="p-3">Qty</th>
                        <th className="p-3">Unit Price</th>
                        <th className="p-3">Subtotal</th>
                      </tr>
                    </thead>

                    <tbody>
                      {selectedOrder.items?.map((item, index) => (
                        <tr
                          key={`${item.productId}-${index}`}
                          className="border-t"
                        >
                          <td className="p-3 font-medium">
                            {item.productName}
                          </td>
                          <td className="p-3">
                            {item.quantity}
                          </td>
                          <td className="p-3">
                            {formatCurrency(item.unitPrice)}
                          </td>
                          <td className="p-3 font-medium">
                            {formatCurrency(item.subtotal)}
                          </td>
                        </tr>
                      ))}

                      {(!selectedOrder.items ||
                        selectedOrder.items.length === 0) && (
                        <tr>
                          <td
                            colSpan={4}
                            className="p-5 text-center text-slate-500"
                          >
                            No item details available.
                          </td>
                        </tr>
                      )}
                    </tbody>
                  </table>
                </div>
              </div>

              {/* Total Amount */}
              <div className="flex justify-end border-t pt-4">
                <div className="text-right">
                  <p className="text-sm text-slate-500">
                    Total Amount
                  </p>
                  <p className="text-xl font-bold text-amber-800">
                    {formatCurrency(selectedOrder.totalAmount)}
                  </p>
                </div>
              </div>
            </div>

            {/* Modal Footer */}
            <div className="flex justify-end border-t p-4">
              <button
                type="button"
                onClick={() => setSelectedOrder(null)}
                className="rounded-lg bg-slate-900 px-5 py-2 text-sm font-medium text-white hover:bg-slate-700"
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}

export default Orders
