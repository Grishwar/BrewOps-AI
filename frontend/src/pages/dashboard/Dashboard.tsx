
import { useEffect, useState } from 'react'
import axios from 'axios'
import {
  Coffee,
  ShoppingBag,
  IndianRupee,
  TrendingUp,
  Package,
  Users,
  ArrowUpRight,
  ArrowDownRight,
} from 'lucide-react'
import { useAuth } from '../../context/AuthContext'
import AIForecast from '../../components/dashboard/AIForecast'

interface Order {
  id: number
  branchId: number
  branchName: string
  totalAmount: number
  status: string
  createdAt: string
}

interface OrdersResponse {
  content?: Order[]
}

interface DashboardSummary {
  totalBranches: number
  activeBranches: number
  totalOrders: number
  completedOrders: number
  pendingOrders: number
  totalRevenue: number
  activeStaff: number
  availableProducts: number
  growthRate: number | null
}

interface MonthlyRevenue {
  year: number
  month: number
  revenue: number
}

interface BranchPerformance {
  branchId: number
  branchName: string
  totalOrders: number
  completedOrders: number
  totalRevenue: number
}

interface BranchAssignment {
  id: number
  branchId: number
  branchName: string
  active: boolean
}

interface Stat {
  title: string
  value: string
  change: string
  positive: boolean
  icon: typeof IndianRupee
}

const API_URL = (
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081'
).replace(/\/+$/, '')

function Dashboard() {
  const { token, user } = useAuth()

  const [orders, setOrders] = useState<Order[]>([])
  const [summary, setSummary] = useState<DashboardSummary | null>(null)
  const [monthlyRevenue, setMonthlyRevenue] = useState<MonthlyRevenue[]>([])
  const [branchPerformance, setBranchPerformance] =
    useState<BranchPerformance[]>([])
  const [lowStockCount, setLowStockCount] = useState(0)
  const [branchName, setBranchName] = useState('')

  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const role = user?.role

  useEffect(() => {
    const fetchDashboardData = async () => {
      if (!token || !user) {
        setError('Authentication token or user not found.')
        setLoading(false)
        return
      }

      setLoading(true)
      setError('')

      const config = {
        headers: {
          Authorization: `Bearer ${token}`,
        },
      }

      try {
        if (role === 'SUPER_ADMIN' || role === 'BUSINESS_ANALYST') {
          const [
            summaryResponse,
            revenueResponse,
            lowStockResponse,
            ordersResponse,
            branchResponse,
          ] = await Promise.all([
            axios.get<DashboardSummary>(
              `${API_URL}/api/dashboard/summary`,
              config
            ),
            axios.get<MonthlyRevenue[]>(
              `${API_URL}/api/dashboard/monthly-revenue`,
              config
            ),
            axios.get(
              `${API_URL}/api/dashboard/low-stock`,
              config
            ),
            axios.get<OrdersResponse>(
              `${API_URL}/api/orders?page=0&size=4`,
              config
            ),
            axios.get<BranchPerformance[]>(
              `${API_URL}/api/dashboard/branches`,
              config
            ),
          ])

          setSummary(summaryResponse.data)
          setMonthlyRevenue(revenueResponse.data ?? [])
          setLowStockCount(lowStockResponse.data?.length ?? 0)
          setOrders(ordersResponse.data?.content ?? [])
          setBranchPerformance(branchResponse.data ?? [])
          setBranchName('')
        } else if (
          role === 'BRANCH_MANAGER' ||
          role === 'STAFF'
        ) {
          const assignmentResponse = await axios.get<BranchAssignment[]>(
            `${API_URL}/api/branch-staff/my-assignments`,
            config
          )

          const assignments = (assignmentResponse.data ?? []).filter(
            (assignment) => assignment.active
          )

          if (assignments.length === 0) {
            throw new Error(
              'No active branch assignment was found for this account.'
            )
          }

          // Use the first active branch assignment.
          const assignment = assignments[0]
          const branchId = assignment.branchId

          setBranchName(assignment.branchName)

          const [
            summaryResponse,
            monthlyRevenueResponse,
            ordersResponse,
          ] = await Promise.all([
            axios.get<DashboardSummary>(
              `${API_URL}/api/dashboard/branch/${branchId}/summary`,
              config
            ),
            axios.get<MonthlyRevenue[]>(
              `${API_URL}/api/dashboard/monthly-revenue/branch/${branchId}`,
              config
            ),
            axios.get<Order[] | OrdersResponse>(
              `${API_URL}/api/orders/branch/${branchId}`,
              config
            ),
          ])

          setSummary(summaryResponse.data)
          setMonthlyRevenue(monthlyRevenueResponse.data ?? [])
          setBranchPerformance([
            {
              branchId,
              branchName: assignment.branchName,
              totalOrders: summaryResponse.data.totalOrders,
              completedOrders: summaryResponse.data.completedOrders,
              totalRevenue: summaryResponse.data.totalRevenue,
            },
          ])

          const orderData = ordersResponse.data
          setOrders(
            Array.isArray(orderData)
              ? orderData.slice(0, 4)
              : orderData.content?.slice(0, 4) ?? []
          )

          // Low-stock endpoint currently supports BRANCH_MANAGER,
          // but not STAFF.
          if (role === 'BRANCH_MANAGER') {
            try {
              const lowStockResponse = await axios.get(
                `${API_URL}/api/dashboard/low-stock`,
                config
              )
              setLowStockCount(lowStockResponse.data?.length ?? 0)
            } catch {
              setLowStockCount(0)
            }
          } else {
            setLowStockCount(0)
          }
        } else {
          throw new Error(
            'Your account role does not have dashboard access.'
          )
        }
      } catch (err) {
        console.error('Dashboard loading error:', err)

        if (axios.isAxiosError(err)) {
          setError(
            err.response?.data?.message ||
            `Unable to load dashboard data. HTTP ${
              err.response?.status ?? 'error'
            }.`
          )
        } else if (err instanceof Error) {
          setError(err.message)
        } else {
          setError('Something went wrong while loading dashboard data.')
        }
      } finally {
        setLoading(false)
      }
    }

    fetchDashboardData()
  }, [token, user, role])

  const formatCurrency = (amount: number) =>
    new Intl.NumberFormat('en-IN', {
      style: 'currency',
      currency: 'INR',
      maximumFractionDigits: 0,
    }).format(amount)

  const formatNumber = (value: number) =>
    new Intl.NumberFormat('en-IN').format(value)

  const stats: Stat[] = [
    {
      title: 'Total Revenue',
      value: summary ? formatCurrency(summary.totalRevenue) : '—',
      change: role === 'BRANCH_MANAGER' || role === 'STAFF'
        ? 'Assigned branch revenue'
        : 'Overall revenue',
      positive: true,
      icon: IndianRupee,
    },
    {
      title: 'Total Orders',
      value: summary ? formatNumber(summary.totalOrders) : '—',
      change: 'Recorded orders',
      positive: true,
      icon: ShoppingBag,
    },
    {
      title: 'Active Branches',
      value: summary ? formatNumber(summary.activeBranches) : '—',
      change: summary
        ? `${summary.totalBranches} total branches`
        : 'Loading...',
      positive: true,
      icon: Coffee,
    },
    {
      title: 'Low Stock Items',
      value: formatNumber(lowStockCount),
      change: 'Needs attention',
      positive: false,
      icon: Package,
    },
  ]

  const getStatusStyle = (status: string) => {
    switch (status.toUpperCase()) {
      case 'COMPLETED':
        return 'bg-emerald-50 text-emerald-700'
      case 'READY':
        return 'bg-blue-50 text-blue-700'
      case 'CANCELLED':
        return 'bg-red-50 text-red-700'
      case 'PREPARING':
        return 'bg-amber-50 text-amber-700'
      default:
        return 'bg-slate-100 text-slate-700'
    }
  }

  const monthNames = [
    'Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun',
    'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec',
  ]

  const chartData = Array.from({ length: 12 }, (_, index) => {
    const month = index + 1
    const entry = monthlyRevenue.find(
      (item) => item.month === month
    )

    return {
      month: monthNames[index],
      revenue: entry ? Number(entry.revenue) : 0,
    }
  })

  const maxRevenue = Math.max(
    ...chartData.map((item) => item.revenue),
    1
  )

  const maxBranchRevenue = Math.max(
    ...branchPerformance.map(
      (branch) => Number(branch.totalRevenue)
    ),
    1
  )

  const growthRate = summary?.growthRate

  const isBranchUser =
    role === 'BRANCH_MANAGER' || role === 'STAFF'

  return (
    <div className="space-y-8">

      {/* Heading */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">
            Dashboard Overview
          </h1>
          <p className="mt-1 text-sm text-slate-500">
            {isBranchUser && branchName
              ? `Branch performance - ${branchName}`
              : "Welcome back! Here's what's happening with your coffeehouse."}
          </p>
        </div>

        <span className="rounded-lg border border-slate-200 bg-white px-4 py-2 text-sm text-slate-600">
          {new Date().toLocaleDateString('en-IN', {
            month: 'long',
            year: 'numeric',
          })}
        </span>
      </div>

      {/* Error Message */}
      {error && (
        <div className="rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-700">
          {error}
        </div>
      )}

      {/* Statistics */}
      <div className="grid grid-cols-1 gap-5 sm:grid-cols-2 xl:grid-cols-4">
        {stats.map((stat) => {
          const Icon = stat.icon

          return (
            <div
              key={stat.title}
              className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm"
            >
              <div className="flex items-center justify-between">
                <p className="text-sm font-medium text-slate-500">
                  {stat.title}
                </p>
                <div className="rounded-lg bg-amber-50 p-2">
                  <Icon size={21} className="text-amber-800" />
                </div>
              </div>

              <h2 className="mt-4 text-2xl font-bold text-slate-900">
                {loading ? '...' : stat.value}
              </h2>

              <div className="mt-2 flex items-center gap-1 text-xs text-slate-500">
                {stat.positive
                  ? <ArrowUpRight size={15} />
                  : <ArrowDownRight size={15} />
                }
                {stat.change}
              </div>
            </div>
          )
        })}
      </div>

      {/* AI Sales Forecast */}
      <div>
        <AIForecast />
      </div>

      {/* Main Dashboard Sections */}
      <div className="grid grid-cols-1 gap-6 xl:grid-cols-3">

        {/* Revenue Overview */}
        <div className="rounded-xl border border-slate-200 bg-white p-6 xl:col-span-2">
          <div className="flex items-center justify-between">
            <div>
              <h2 className="font-semibold text-slate-900">
                Revenue Overview
              </h2>
              <p className="mt-1 text-sm text-slate-500">
                Monthly business performance
              </p>
            </div>
            <TrendingUp className="text-emerald-600" size={22} />
          </div>

          {loading ? (
            <div className="mt-8 flex h-52 items-center justify-center text-sm text-slate-500">
              Loading revenue data...
            </div>
          ) : monthlyRevenue.length === 0 ? (
            <div className="mt-8 flex h-52 items-center justify-center text-sm text-slate-500">
              No completed-order revenue data available for this year.
            </div>
          ) : (
            <div className="mt-8 flex h-52 items-end justify-around gap-4">
              {chartData.map((item) => (
                <div
                  key={item.month}
                  className="group flex h-full flex-1 flex-col items-center justify-end gap-2"
                >
                  <div
                    title={`${item.month}: ${formatCurrency(item.revenue)}`}
                    className="w-full max-w-10 rounded-t-md bg-amber-700 transition hover:bg-amber-500"
                    style={{
                      height: `${item.revenue > 0
                        ? Math.max((item.revenue / maxRevenue) * 100, 3)
                        : 0}%`,
                    }}
                  />
                  <span className="text-xs text-slate-400">
                    {item.month}
                  </span>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Business Summary */}
        <div className="rounded-xl border border-slate-200 bg-white p-6">
          <h2 className="font-semibold text-slate-900">
            Business Summary
          </h2>

          <div className="mt-6 space-y-6">

            {/* Active Staff */}
            <div className="flex items-center gap-4">
              <div className="rounded-lg bg-blue-50 p-3">
                <Users className="text-blue-600" size={22} />
              </div>
              <div>
                <p className="text-sm text-slate-500">
                  Active Staff
                </p>
                <p className="text-xl font-bold text-slate-900">
                  {loading
                    ? '...'
                    : summary
                      ? formatNumber(summary.activeStaff)
                      : '—'}
                </p>
              </div>
            </div>

            {/* Products Available */}
            <div className="flex items-center gap-4">
              <div className="rounded-lg bg-amber-50 p-3">
                <Coffee className="text-amber-700" size={22} />
              </div>
              <div>
                <p className="text-sm text-slate-500">
                  Products Available
                </p>
                <p className="text-xl font-bold text-slate-900">
                  {loading
                    ? '...'
                    : summary
                      ? formatNumber(summary.availableProducts)
                      : '—'}
                </p>
              </div>
            </div>

            {/* Growth Rate */}
            <div className="flex items-center gap-4">
              <div
                className={`rounded-lg p-3 ${
                  growthRate == null
                    ? 'bg-slate-50'
                    : growthRate >= 0
                      ? 'bg-emerald-50'
                      : 'bg-red-50'
                }`}
              >
                {growthRate != null && growthRate < 0 ? (
                  <ArrowDownRight
                    className="text-red-600"
                    size={22}
                  />
                ) : (
                  <ArrowUpRight
                    className="text-emerald-600"
                    size={22}
                  />
                )}
              </div>

              <div>
                <p className="text-sm text-slate-500">
                  Growth Rate
                </p>

                <p
                  className={`text-xl font-bold ${
                    growthRate == null
                      ? 'text-slate-900'
                      : growthRate >= 0
                        ? 'text-emerald-600'
                        : 'text-red-600'
                  }`}
                >
                  {loading
                    ? '...'
                    : growthRate == null
                      ? 'N/A'
                      : `${growthRate.toFixed(2)}%`}
                </p>

                <p className="text-xs text-slate-400">
                  Compared with previous month
                </p>
              </div>
            </div>

          </div>
        </div>
      </div>

      {/* Branch-wise Performance */}
      <div className="rounded-xl border border-slate-200 bg-white p-6">
        <div className="mb-6 flex items-center justify-between">
          <div>
            <h2 className="font-semibold text-slate-900">
              {isBranchUser
                ? 'Your Branch Performance'
                : 'Branch-wise Performance'}
            </h2>
            <p className="mt-1 text-sm text-slate-500">
              Revenue and order performance
            </p>
          </div>
          <TrendingUp className="text-emerald-600" size={22} />
        </div>

        {loading ? (
          <div className="flex h-32 items-center justify-center text-sm text-slate-500">
            Loading branch performance...
          </div>
        ) : branchPerformance.length === 0 ? (
          <div className="flex h-32 items-center justify-center text-sm text-slate-500">
            Branch performance is not available for this account.
          </div>
        ) : (
          <div className="space-y-7">
            {branchPerformance.map((branch) => {
              const revenue = Number(branch.totalRevenue)
              const percentage =
                (revenue / maxBranchRevenue) * 100

              return (
                <div key={branch.branchId}>
                  <div className="mb-2 flex flex-wrap items-center justify-between gap-2">
                    <div>
                      <h3 className="font-semibold text-slate-800">
                        {branch.branchName}
                      </h3>
                      <p className="text-xs text-slate-400">
                        Branch ID: {branch.branchId}
                      </p>
                    </div>

                    <span className="text-lg font-bold text-amber-800">
                      {formatCurrency(revenue)}
                    </span>
                  </div>

                  <div
                    className="h-3 w-full overflow-hidden rounded-full bg-slate-100"
                    role="progressbar"
                    aria-valuenow={percentage}
                    aria-valuemin={0}
                    aria-valuemax={100}
                    aria-label={`${branch.branchName} revenue comparison`}
                  >
                    <div
                      className="h-full rounded-full bg-amber-700 transition-all duration-500"
                      style={{
                        width: `${percentage}%`,
                      }}
                    />
                  </div>

                  <div className="mt-3 grid grid-cols-2 gap-4 sm:grid-cols-3">
                    <div>
                      <p className="text-xs text-slate-500">
                        Total Orders
                      </p>
                      <p className="mt-1 font-semibold text-slate-800">
                        {formatNumber(branch.totalOrders)}
                      </p>
                    </div>

                    <div>
                      <p className="text-xs text-slate-500">
                        Completed Orders
                      </p>
                      <p className="mt-1 font-semibold text-emerald-700">
                        {formatNumber(branch.completedOrders)}
                      </p>
                    </div>

                    <div>
                      <p className="text-xs text-slate-500">
                        Completion Rate
                      </p>
                      <p className="mt-1 font-semibold text-slate-800">
                        {branch.totalOrders > 0
                          ? `${(
                              (branch.completedOrders /
                                branch.totalOrders) *
                              100
                            ).toFixed(1)}%`
                          : '0%'}
                      </p>
                    </div>
                  </div>
                </div>
              )
            })}
          </div>
        )}
      </div>

      {/* Recent Orders */}
      <div className="overflow-hidden rounded-xl border border-slate-200 bg-white">
        <div className="flex items-center justify-between border-b border-slate-100 p-6">
          <div>
            <h2 className="font-semibold text-slate-900">
              Recent Orders
            </h2>
            <p className="mt-1 text-sm text-slate-500">
              {isBranchUser
                ? 'Latest transactions in your assigned branch'
                : 'Latest transactions across branches'}
            </p>
          </div>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="bg-slate-50 text-slate-500">
              <tr>
                <th className="px-6 py-4">Order ID</th>
                <th className="px-6 py-4">Branch</th>
                <th className="px-6 py-4">Amount</th>
                <th className="px-6 py-4">Status</th>
              </tr>
            </thead>

            <tbody>
              {loading ? (
                <tr>
                  <td colSpan={4} className="px-6 py-8 text-center text-slate-500">
                    Loading recent orders...
                  </td>
                </tr>
              ) : error ? (
                <tr>
                  <td colSpan={4} className="px-6 py-8 text-center text-red-600">
                    Unable to load recent orders.
                  </td>
                </tr>
              ) : orders.length === 0 ? (
                <tr>
                  <td colSpan={4} className="px-6 py-8 text-center text-slate-500">
                    No orders found.
                  </td>
                </tr>
              ) : (
                orders.map((order) => (
                  <tr key={order.id} className="border-t border-slate-100">
                    <td className="px-6 py-4 font-medium text-slate-800">
                      #ORD-{order.id}
                    </td>
                    <td className="px-6 py-4 text-slate-600">
                      {order.branchName || branchName || '—'}
                    </td>
                    <td className="px-6 py-4 font-medium text-slate-800">
                      {formatCurrency(order.totalAmount)}
                    </td>
                    <td className="px-6 py-4">
                      <span
                        className={`rounded-full px-3 py-1 text-xs font-medium ${getStatusStyle(order.status)}`}
                      >
                        {order.status}
                      </span>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

    </div>
  )
}

export default Dashboard
