import ProductDemandForecast from '../../components/dashboard/ProductDemandForecast'
import { useEffect, useState } from 'react'
import axios from 'axios'
import {
  Activity,
  BarChart3,
  CalendarDays,
  Clock3,
  Coffee,
  IndianRupee,
  Loader2,
  Package,
  ShoppingBag,
  TrendingUp,
} from 'lucide-react'

import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
  LineChart,
  Line,
} from 'recharts'

import SalesAnomalyDetection from '../../components/dashboard/SalesAnomalyDetection'
import ProductIngredientDemand from '../../components/dashboard/ProductIngredientDemand'

const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081'

interface DailySales {
  date: string
  completedOrders: number
  revenue: number
}

interface ProductSales {
  productId: number
  productName: string
  quantitySold: number
  revenue: number
}

interface HourlySales {
  hour: number
  completedOrders: number
  revenue: number
}

interface BranchAssignment {
  branchId: number
  branchName: string
}

const getToday = () => {
  const date = new Date()
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')

  return `${year}-${month}-${day}`
}

const getMonthStart = () => {
  const date = new Date()

  return `${date.getFullYear()}-${String(
    date.getMonth() + 1
  ).padStart(2, '0')}-01`
}

const formatCurrency = (value: number) =>
  new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 2,
  }).format(value)

const formatHour = (hour: number) => {
  const suffix = hour >= 12 ? 'PM' : 'AM'
  const displayHour = hour % 12 || 12

  return `${displayHour}:00 ${suffix}`
}

function SalesIntelligence() {
  const [dailySales, setDailySales] = useState<DailySales[]>([])
  const [productSales, setProductSales] = useState<ProductSales[]>([])
  const [hourlySales, setHourlySales] = useState<HourlySales[]>([])

  const [startDate, setStartDate] = useState(getMonthStart())
  const [endDate, setEndDate] = useState(getToday())

  const [branchName, setBranchName] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)

  const token = localStorage.getItem('brewops_token')
  const storedUser = localStorage.getItem('brewops_user')

  let userRole = ''

  try {
    userRole = storedUser
      ? JSON.parse(storedUser).role ?? ''
      : ''
  } catch {
    userRole = ''
  }

  const isGlobalUser =
    userRole === 'SUPER_ADMIN' ||
    userRole === 'BUSINESS_ANALYST'

  const isBranchManager = userRole === 'BRANCH_MANAGER'

  useEffect(() => {
    const loadSalesIntelligence = async () => {
      try {
        setLoading(true)
        setError('')

        if (!token) {
          throw new Error('Authentication required. Please log in again.')
        }

        if (!startDate || !endDate || endDate < startDate) {
          throw new Error('Please select a valid date range.')
        }

        const api = axios.create({
          baseURL: API_BASE_URL,
          headers: {
            Authorization: `Bearer ${token}`,
            'Content-Type': 'application/json',
          },
        })

        let dailyUrl = ''
        let productUrl = ''
        let hourlyUrl = ''

        if (isGlobalUser) {
          dailyUrl = '/api/sales-intelligence/daily'
          productUrl = '/api/sales-intelligence/products'
          hourlyUrl = '/api/sales-intelligence/hourly'

          setBranchName('')
        } else if (isBranchManager) {
          const assignmentResponse = await api.get(
            '/api/branch-staff/my-assignments'
          )

          const assignments: BranchAssignment[] =
            assignmentResponse.data

          if (!Array.isArray(assignments) || assignments.length === 0) {
            throw new Error('No active branch assignment found.')
          }

          const assignment = assignments[0]
          const assignedBranchId = Number(assignment.branchId)

          if (!assignedBranchId) {
            throw new Error('Invalid branch assignment.')
          }

          setBranchName(assignment.branchName)

          dailyUrl =
            `/api/sales-intelligence/branch/${assignedBranchId}/daily`

          productUrl =
            `/api/sales-intelligence/branch/${assignedBranchId}/products`

          hourlyUrl =
            `/api/sales-intelligence/branch/${assignedBranchId}/hourly`
        } else {
          throw new Error(
            'You do not have permission to view Sales Intelligence.'
          )
        }

        const params = {
          startDate,
          endDate,
        }

        const [dailyResponse, productResponse, hourlyResponse] =
          await Promise.all([
            api.get(dailyUrl, { params }),
            api.get(productUrl, { params }),
            api.get(hourlyUrl, { params }),
          ])

        setDailySales(
          Array.isArray(dailyResponse.data)
            ? dailyResponse.data.map((item: DailySales) => ({
                ...item,
                completedOrders: Number(item.completedOrders ?? 0),
                revenue: Number(item.revenue ?? 0),
              }))
            : []
        )

        setProductSales(
          Array.isArray(productResponse.data)
            ? productResponse.data.map((item: ProductSales) => ({
                ...item,
                quantitySold: Number(item.quantitySold ?? 0),
                revenue: Number(item.revenue ?? 0),
              }))
            : []
        )

        setHourlySales(
          Array.isArray(hourlyResponse.data)
            ? hourlyResponse.data.map((item: HourlySales) => ({
                ...item,
                hour: Number(item.hour ?? 0),
                completedOrders: Number(item.completedOrders ?? 0),
                revenue: Number(item.revenue ?? 0),
              }))
            : []
        )
      } catch (err) {
        console.error('Sales Intelligence loading error:', err)

        if (axios.isAxiosError(err) && err.response?.status === 401) {
          setError('Your session has expired. Please log in again.')
        } else if (
          axios.isAxiosError(err) &&
          err.response?.status === 403
        ) {
          setError('You do not have permission to access this data.')
        } else if (err instanceof Error) {
          setError(err.message)
        } else {
          setError('Unable to load Sales Intelligence data.')
        }

        setDailySales([])
        setProductSales([])
        setHourlySales([])
      } finally {
        setLoading(false)
      }
    }

    loadSalesIntelligence()
  }, [
    token,
    userRole,
    isGlobalUser,
    isBranchManager,
    startDate,
    endDate,
    refreshKey,
  ])

  const totalRevenue = dailySales.reduce(
    (total, item) => total + item.revenue,
    0
  )

  const totalOrders = dailySales.reduce(
    (total, item) => total + item.completedOrders,
    0
  )

  const totalProductsSold = productSales.reduce(
    (total, item) => total + item.quantitySold,
    0
  )

  const hasDailyData = dailySales.length > 0
  const hasProductData = productSales.length > 0
  const hasHourlyData = hourlySales.length > 0

  if (loading) {
    return (
      <div className="flex min-h-64 items-center justify-center gap-3 text-slate-500">
        <Loader2 className="animate-spin" size={22} />
        Loading Sales Intelligence...
      </div>
    )
  }

  return (
    <div className="space-y-6">

      {/* Header */}
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">
            Sales Intelligence
          </h1>

          <p className="mt-1 text-sm text-slate-500">
            Analyze actual completed sales and business performance.
          </p>

          {branchName && (
            <p className="mt-2 text-sm font-medium text-amber-700">
              Branch: {branchName}
            </p>
          )}
        </div>

        <div className="flex items-center gap-2 rounded-lg border border-emerald-200 bg-emerald-50 px-3 py-2 text-xs font-medium text-emerald-700">
          <Activity size={15} />
          Live PostgreSQL Sales Data
        </div>
      </div>

      {/* Error */}
      {error && (
        <div className="rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-700">
          {error}
        </div>
      )}

      {/* Date Filter */}
      <div className="rounded-xl border bg-white p-5">
        <div className="mb-4 flex items-center gap-2">
          <CalendarDays size={19} className="text-amber-700" />

          <h2 className="font-semibold text-slate-800">
            Analytics Date Range
          </h2>
        </div>

        <div className="grid gap-4 md:grid-cols-3">
          <div>
            <label className="mb-2 block text-sm font-medium text-slate-600">
              Start Date
            </label>

            <input
              type="date"
              value={startDate}
              max={endDate}
              onChange={(event) => setStartDate(event.target.value)}
              className="w-full rounded-lg border border-slate-300 p-3 text-sm outline-none focus:border-amber-600"
            />
          </div>

          <div>
            <label className="mb-2 block text-sm font-medium text-slate-600">
              End Date
            </label>

            <input
              type="date"
              value={endDate}
              min={startDate}
              max={getToday()}
              onChange={(event) => setEndDate(event.target.value)}
              className="w-full rounded-lg border border-slate-300 p-3 text-sm outline-none focus:border-amber-600"
            />
          </div>

          <div className="flex items-end">
            <button
              onClick={() => setRefreshKey((value) => value + 1)}
              disabled={!startDate || !endDate || endDate < startDate}
              className="w-full rounded-lg bg-amber-700 px-5 py-3 text-sm font-semibold text-white transition hover:bg-amber-800 disabled:opacity-50"
            >
              Refresh Analytics
            </button>
          </div>
        </div>
      </div>

            {/* AI Sales Anomaly Detection */}
      <SalesAnomalyDetection />

      {/* AI Product Demand Forecast */}
      <ProductDemandForecast />

      {/* AI Product Demand and Ingredient Planning */}
      <ProductIngredientDemand />

      {/* KPI Cards */}
      <div className="grid gap-5 sm:grid-cols-2 xl:grid-cols-4">

        <div className="rounded-xl border bg-white p-5">
          <div className="flex items-center justify-between">
            <IndianRupee className="text-amber-700" size={23} />
            <TrendingUp className="text-emerald-500" size={19} />
          </div>

          <p className="mt-4 text-sm text-slate-500">
            Total Revenue
          </p>

          <h2 className="mt-1 text-2xl font-bold text-slate-900">
            {formatCurrency(totalRevenue)}
          </h2>
        </div>

        <div className="rounded-xl border bg-white p-5">
          <ShoppingBag className="text-blue-600" size={23} />

          <p className="mt-4 text-sm text-slate-500">
            Completed Orders
          </p>

          <h2 className="mt-1 text-2xl font-bold text-slate-900">
            {totalOrders.toLocaleString('en-IN')}
          </h2>
        </div>

        <div className="rounded-xl border bg-white p-5">
          <Coffee className="text-orange-600" size={23} />

          <p className="mt-4 text-sm text-slate-500">
            Products Sold
          </p>

          <h2 className="mt-1 text-2xl font-bold text-slate-900">
            {totalProductsSold.toLocaleString('en-IN')}
          </h2>
        </div>

        <div className="rounded-xl border bg-white p-5">
          <Clock3 className="text-purple-600" size={23} />

          <p className="mt-4 text-sm text-slate-500">
            Recorded Sales Days
          </p>

          <h2 className="mt-1 text-2xl font-bold text-slate-900">
            {dailySales.length}
          </h2>
        </div>

      </div>

      {/* Daily Revenue Chart */}
      <div className="rounded-xl border bg-white p-6">
        <div className="mb-6 flex items-center gap-3">
          <BarChart3 className="text-amber-700" size={22} />

          <div>
            <h2 className="font-semibold text-slate-900">
              Daily Sales Performance
            </h2>

            <p className="text-sm text-slate-500">
              Revenue and completed orders by recorded sales date.
            </p>
          </div>
        </div>

        {hasDailyData ? (
          <div className="h-80">
            <ResponsiveContainer width="100%" height="100%">
              <LineChart data={dailySales}>
                <CartesianGrid
                  strokeDasharray="3 3"
                  vertical={false}
                />

                <XAxis
                  dataKey="date"
                  tick={{ fontSize: 12 }}
                />

                <YAxis
                  yAxisId="revenue"
                  tickFormatter={(value) =>
                    `â‚¹${Number(value).toLocaleString('en-IN')}`
                  }
                />

                <YAxis
                  yAxisId="orders"
                  orientation="right"
                  allowDecimals={false}
                />

                <Tooltip
                  formatter={(value, name) => [
                    name === 'Revenue'
                      ? formatCurrency(Number(value))
                      : Number(value),
                    name,
                  ]}
                />

                <Line
                  yAxisId="revenue"
                  type="monotone"
                  dataKey="revenue"
                  name="Revenue"
                  stroke="#92400e"
                  strokeWidth={3}
                  activeDot={{ r: 6 }}
                />

                <Line
                  yAxisId="orders"
                  type="monotone"
                  dataKey="completedOrders"
                  name="Completed Orders"
                  stroke="#2563eb"
                  strokeWidth={2}
                />
              </LineChart>
            </ResponsiveContainer>
          </div>
        ) : (
          <EmptyState message="No completed sales found for this date range." />
        )}
      </div>

      {/* Product and Hourly Charts */}
      <div className="grid gap-6 xl:grid-cols-2">

        {/* Product Sales */}
        <div className="rounded-xl border bg-white p-6">
          <div className="mb-6 flex items-center gap-3">
            <Package className="text-amber-700" size={22} />

            <div>
              <h2 className="font-semibold text-slate-900">
                Product-wise Sales
              </h2>

              <p className="text-sm text-slate-500">
                Quantity sold by product.
              </p>
            </div>
          </div>

          {hasProductData ? (
            <div className="h-80">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart
                  data={productSales}
                  layout="vertical"
                  margin={{ left: 10, right: 20 }}
                >
                  <CartesianGrid
                    strokeDasharray="3 3"
                    horizontal={false}
                  />

                  <XAxis type="number" allowDecimals={false} />

                  <YAxis
                    type="category"
                    dataKey="productName"
                    width={110}
                    tick={{ fontSize: 12 }}
                  />

                  <Tooltip
                    formatter={(value) => [
                      Number(value),
                      'Quantity Sold',
                    ]}
                  />

                  <Bar
                    dataKey="quantitySold"
                    name="Quantity Sold"
                    fill="#d97706"
                    radius={[0, 6, 6, 0]}
                  />
                </BarChart>
              </ResponsiveContainer>
            </div>
          ) : (
            <EmptyState message="No product sales found for this date range." />
          )}
        </div>

        {/* Hourly Sales */}
        <div className="rounded-xl border bg-white p-6">
          <div className="mb-6 flex items-center gap-3">
            <Clock3 className="text-blue-700" size={22} />

            <div>
              <h2 className="font-semibold text-slate-900">
                Hourly Sales Distribution
              </h2>

              <p className="text-sm text-slate-500">
                Revenue by recorded order hour.
              </p>
            </div>
          </div>

          {hasHourlyData ? (
            <div className="h-80">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={hourlySales}>
                  <CartesianGrid
                    strokeDasharray="3 3"
                    vertical={false}
                  />

                  <XAxis
                    dataKey="hour"
                    tickFormatter={formatHour}
                    tick={{ fontSize: 11 }}
                  />

                  <YAxis
                    tickFormatter={(value) =>
                      `â‚¹${Number(value).toLocaleString('en-IN')}`
                    }
                  />

                  <Tooltip
                    labelFormatter={(value) =>
                      formatHour(Number(value))
                    }
                    formatter={(value) => [
                      formatCurrency(Number(value)),
                      'Revenue',
                    ]}
                  />

                  <Bar
                    dataKey="revenue"
                    name="Revenue"
                    fill="#2563eb"
                    radius={[6, 6, 0, 0]}
                  />
                </BarChart>
              </ResponsiveContainer>
            </div>
          ) : (
            <EmptyState message="No hourly sales found for this date range." />
          )}
        </div>

      </div>

      {/* Daily Sales Table */}
      <div className="rounded-xl border bg-white p-6">
        <h2 className="mb-5 font-semibold text-slate-900">
          Daily Sales Details
        </h2>

        {hasDailyData ? (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead>
                <tr className="border-b bg-slate-50 text-slate-600">
                  <th className="px-4 py-3 font-semibold">
                    Date
                  </th>

                  <th className="px-4 py-3 font-semibold">
                    Completed Orders
                  </th>

                  <th className="px-4 py-3 text-right font-semibold">
                    Revenue
                  </th>
                </tr>
              </thead>

              <tbody>
                {dailySales.map((item) => (
                  <tr
                    key={item.date}
                    className="border-b last:border-0 hover:bg-slate-50"
                  >
                    <td className="px-4 py-3 text-slate-700">
                      {item.date}
                    </td>

                    <td className="px-4 py-3 text-slate-700">
                      {item.completedOrders}
                    </td>

                    <td className="px-4 py-3 text-right font-semibold text-slate-900">
                      {formatCurrency(item.revenue)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <EmptyState message="No daily sales records available." />
        )}
      </div>

      <p className="text-xs text-slate-400">
        Analytics are calculated from completed orders recorded in PostgreSQL.
        Only dates and hours containing completed sales are displayed.
      </p>

    </div>
  )
}

function EmptyState({ message }: { message: string }) {
  return (
    <div className="flex min-h-64 flex-col items-center justify-center rounded-lg border border-dashed border-slate-300 bg-slate-50 px-6 text-center">
      <BarChart3 size={34} className="mb-3 text-slate-400" />

      <p className="text-sm text-slate-500">
        {message}
      </p>
    </div>
  )
}

export default SalesIntelligence
