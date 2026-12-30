
import { useEffect, useState } from 'react'
import axios from 'axios'
import jsPDF from 'jspdf'

import {
  BarChart3,
  TrendingUp,
  IndianRupee,
  ShoppingBag,
  CalendarDays,
  Search,
  Loader2,
  TrendingDown,
  Download,
  FileText,
} from 'lucide-react'

import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
} from 'recharts'

const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081'

interface DashboardSummary {
  totalRevenue: number
  totalOrders: number
  growthRate: number | null
}

interface MonthlyRevenue {
  year?: number
  month?: number | string
  revenue?: number
  totalRevenue?: number
}

interface RevenueReport {
  startDate: string
  endDate: string
  totalRevenue: number
}

interface BranchAssignment {
  branchId: number
  branchName: string
}

const MONTHS = [
  'Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun',
  'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec',
]

const formatCurrency = (value: number) =>
  new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 2,
  }).format(value)

const getToday = () => {
  const date = new Date()
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')

  return `${year}-${month}-${day}`
}

function Reports() {
  const [summary, setSummary] = useState<DashboardSummary>({
    totalRevenue: 0,
    totalOrders: 0,
    growthRate: null,
  })

  const [monthlyData, setMonthlyData] = useState<
    { month: string; revenue: number }[]
  >([])

  const [branchName, setBranchName] = useState('')
  const [branchId, setBranchId] = useState<number | null>(null)

  const [startDate, setStartDate] = useState(
    `${new Date().getFullYear()}-${String(
      new Date().getMonth() + 1
    ).padStart(2, '0')}-01`
  )

  const [endDate, setEndDate] = useState(getToday())

  const [report, setReport] = useState<RevenueReport | null>(null)
  const [loading, setLoading] = useState(true)
  const [reportLoading, setReportLoading] = useState(false)
  const [error, setError] = useState('')
  const [reportError, setReportError] = useState('')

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

  const api = axios.create({
    baseURL: API_BASE_URL,
    headers: {
      Authorization: `Bearer ${token}`,
      'Content-Type': 'application/json',
    },
  })

  // Load summary and monthly revenue based on the logged-in user's role.
  useEffect(() => {
    const loadReports = async () => {
      try {
        setLoading(true)
        setError('')

        let summaryResponse
        let monthlyResponse

        if (isGlobalUser) {
          const responses = await Promise.all([
            api.get('/api/dashboard/summary'),
            api.get('/api/dashboard/monthly-revenue'),
          ])

          summaryResponse = responses[0]
          monthlyResponse = responses[1]
        } else if (isBranchManager) {
          const assignmentResponse = await api.get(
            '/api/branch-staff/my-assignments'
          )

          const assignments: BranchAssignment[] =
            assignmentResponse.data

          if (!Array.isArray(assignments) || assignments.length === 0) {
            throw new Error('No active branch assignment found.')
          }

          const activeAssignment = assignments[0]
          const assignedBranchId = Number(activeAssignment.branchId)

          if (!assignedBranchId) {
            throw new Error('Branch assignment is invalid.')
          }

          setBranchId(assignedBranchId)
          setBranchName(activeAssignment.branchName)

          const responses = await Promise.all([
            api.get(
              `/api/dashboard/branch/${assignedBranchId}/summary`
            ),
            api.get(
              `/api/dashboard/monthly-revenue/branch/${assignedBranchId}`
            ),
          ])

          summaryResponse = responses[0]
          monthlyResponse = responses[1]
        } else {
          throw new Error('You do not have permission to view reports.')
        }

        const summaryData = summaryResponse.data

        setSummary({
          totalRevenue: Number(summaryData.totalRevenue ?? 0),
          totalOrders: Number(summaryData.totalOrders ?? 0),
          growthRate:
            summaryData.growthRate === null ||
            summaryData.growthRate === undefined
              ? null
              : Number(summaryData.growthRate),
        })

        const rawMonthlyData = monthlyResponse.data

        const rows: MonthlyRevenue[] = Array.isArray(rawMonthlyData)
          ? rawMonthlyData
          : Array.isArray(rawMonthlyData?.data)
            ? rawMonthlyData.data
            : []

        const revenueByMonth = new Map<string, number>()

        rows.forEach((item) => {
          const monthValue = item.month

          const monthNumber =
            typeof monthValue === 'number'
              ? monthValue
              : typeof monthValue === 'string'
                ? MONTHS.findIndex(
                    (month) =>
                      month.toLowerCase() === monthValue.toLowerCase()
                  ) + 1
                : 0

          if (monthNumber >= 1 && monthNumber <= 12) {
            const monthLabel = MONTHS[monthNumber - 1]

            const revenue = Number(
              item.revenue ?? item.totalRevenue ?? 0
            )

            revenueByMonth.set(
              monthLabel,
              (revenueByMonth.get(monthLabel) ?? 0) + revenue
            )
          }
        })

        setMonthlyData(
          MONTHS.map((month) => ({
            month,
            revenue: revenueByMonth.get(month) ?? 0,
          }))
        )
      } catch (err) {
        console.error('Reports loading error:', err)

        setError(
          'Unable to load report data. Please check your access and connection.'
        )
      } finally {
        setLoading(false)
      }
    }

    loadReports()
  }, [])

  // Generate date-range revenue report.
  const generateReport = async () => {
    if (!startDate || !endDate) {
      setReportError('Please select both dates.')
      return
    }

    if (endDate < startDate) {
      setReportError('End date cannot be before start date.')
      return
    }

    try {
      setReportLoading(true)
      setReportError('')
      setReport(null)

      let response

      if (isGlobalUser) {
        response = await api.get('/api/dashboard/revenue', {
          params: {
            startDate,
            endDate,
          },
        })
      } else if (isBranchManager && branchId !== null) {
        response = await api.get(
          `/api/branch-reports/${branchId}/revenue`,
          {
            params: {
              startDate,
              endDate,
            },
          }
        )
      } else {
        throw new Error('No authorized branch is available.')
      }

      setReport({
        startDate: response.data.startDate,
        endDate: response.data.endDate,
        totalRevenue: Number(response.data.totalRevenue ?? 0),
      })
    } catch (err) {
      console.error('Date range report error:', err)

      setReportError(
        'Unable to generate report. Please try again.'
      )
    } finally {
      setReportLoading(false)
    }
  }

  // Download the generated report as CSV.
  const downloadReport = () => {
    if (!report) return

    const csvRows = [
      ['BrewOps AI - Revenue Report'],
      ['Start Date', report.startDate],
      ['End Date', report.endDate],
      ['Total Revenue (INR)', report.totalRevenue.toFixed(2)],
      [],
      ['Report Description', 'Total completed-order revenue'],
    ]

    const csvContent =
      '\uFEFF' +
      csvRows
        .map((row) =>
          row
            .map((value) => {
              const text = String(value ?? '')
              return `"${text.replace(/"/g, '""')}"`
            })
            .join(',')
        )
        .join('\r\n')

    const blob = new Blob([csvContent], {
      type: 'text/csv;charset=utf-8;',
    })

    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')

    link.href = url
    link.download =
      `BrewOps-Revenue-Report-${report.startDate}-to-${report.endDate}.csv`

    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)

    URL.revokeObjectURL(url)
  }

  // Download the generated report as PDF.
  const downloadPDF = () => {
    if (!report) return

    const doc = new jsPDF()

    doc.setFont('helvetica', 'bold')
    doc.setFontSize(22)
    doc.setTextColor(146, 64, 14)
    doc.text('BrewOps AI', 20, 25)

    doc.setFontSize(11)
    doc.setTextColor(100, 100, 100)
    doc.text('Coffeehouse Operations Platform', 20, 33)

    doc.setDrawColor(220, 220, 220)
    doc.line(20, 40, 190, 40)

    doc.setFont('helvetica', 'bold')
    doc.setFontSize(17)
    doc.setTextColor(30, 41, 59)
    doc.text('Revenue Report', 20, 55)

    doc.setFont('helvetica', 'normal')
    doc.setFontSize(11)
    doc.setTextColor(70, 70, 70)

    doc.text(`Start Date: ${report.startDate}`, 20, 70)
    doc.text(`End Date: ${report.endDate}`, 20, 80)

    doc.setFillColor(255, 251, 235)
    doc.setDrawColor(245, 158, 11)
    doc.roundedRect(20, 95, 170, 40, 3, 3, 'FD')

    doc.setFont('helvetica', 'normal')
    doc.setFontSize(11)
    doc.setTextColor(120, 80, 20)
    doc.text('Total Completed-Order Revenue', 28, 109)

    doc.setFont('helvetica', 'bold')
    doc.setFontSize(21)
    doc.setTextColor(30, 41, 59)

    doc.text(
      `INR ${report.totalRevenue.toLocaleString('en-IN', {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2,
      })}`,
      28,
      125
    )

    doc.setFont('helvetica', 'normal')
    doc.setFontSize(11)
    doc.setTextColor(80, 80, 80)
    doc.text('Report Description', 20, 155)

    doc.setFontSize(10)
    doc.text(
      'This report shows completed-order revenue for the selected date range.',
      20,
      164,
      { maxWidth: 170 }
    )

    doc.setDrawColor(220, 220, 220)
    doc.line(20, 275, 190, 275)

    doc.setFontSize(9)
    doc.setTextColor(130, 130, 130)
    doc.text('Generated by BrewOps AI', 20, 283)

    doc.text(
      `Generated on: ${getToday()}`,
      190,
      283,
      { align: 'right' }
    )

    doc.save(
      `BrewOps-Revenue-Report-${report.startDate}-to-${report.endDate}.pdf`
    )
  }

  const growth = summary.growthRate
  const growthIsNegative = growth !== null && growth < 0

  const hasMonthlyRevenue = monthlyData.some(
    (item) => item.revenue > 0
  )

  if (loading) {
    return (
      <div className="flex min-h-64 items-center justify-center gap-3 text-slate-500">
        <Loader2 className="animate-spin" />
        Loading reports...
      </div>
    )
  }

  return (
    <div className="space-y-6">

      {/* Page Header */}
      <div>
        <h1 className="text-2xl font-bold text-slate-900">
          Reports & Analytics
        </h1>

        <p className="mt-1 text-sm text-slate-500">
          Understand your business performance.
        </p>
      </div>

      {error && (
        <div className="rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-700">
          {error}
        </div>
      )}

      {/* KPI Cards */}
      <div className="grid gap-5 md:grid-cols-3">

        <div className="rounded-xl border bg-white p-5">
          <IndianRupee className="text-amber-700" />

          <p className="mt-3 text-sm text-slate-500">
            Total Revenue
          </p>

          <h2 className="text-2xl font-bold">
            {formatCurrency(summary.totalRevenue)}
          </h2>
        </div>

        <div className="rounded-xl border bg-white p-5">
          <ShoppingBag className="text-blue-600" />

          <p className="mt-3 text-sm text-slate-500">
            Total Orders
          </p>

          <h2 className="text-2xl font-bold">
            {summary.totalOrders.toLocaleString('en-IN')}
          </h2>
        </div>

        <div className="rounded-xl border bg-white p-5">
          {growthIsNegative ? (
            <TrendingDown className="text-red-600" />
          ) : (
            <TrendingUp className="text-emerald-600" />
          )}

          <p className="mt-3 text-sm text-slate-500">
            Revenue Growth
          </p>

          <h2
            className={`text-2xl font-bold ${
              growthIsNegative
                ? 'text-red-600'
                : 'text-emerald-600'
            }`}
          >
            {growth === null
              ? 'N/A'
              : `${growth > 0 ? '+' : ''}${growth.toFixed(2)}%`}
          </h2>

          <p className="mt-1 text-xs text-slate-400">
            Compared with previous month
          </p>
        </div>

      </div>

      {/* Date Range Revenue Report */}
      <div className="rounded-xl border bg-white p-6">

        <div className="mb-5 flex items-center gap-3">
          <CalendarDays className="text-amber-700" />

          <div>
            <h2 className="font-semibold text-slate-900">
              Date Range Revenue Report
            </h2>

            <p className="text-sm text-slate-500">
              Generate revenue reports for a selected period.
            </p>
          </div>
        </div>

        <div className="grid gap-4 md:grid-cols-3">

          <div>
            <label className="mb-2 block text-sm font-medium text-slate-600">
              Start Date
            </label>

            <input
              type="date"
              value={startDate}
              max={endDate || getToday()}
              onChange={(e) => setStartDate(e.target.value)}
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
              onChange={(e) => setEndDate(e.target.value)}
              className="w-full rounded-lg border border-slate-300 p-3 text-sm outline-none focus:border-amber-600"
            />
          </div>

          <div className="flex items-end">
            <button
              onClick={generateReport}
              disabled={reportLoading}
              className="flex w-full items-center justify-center gap-2 rounded-lg bg-amber-700 px-5 py-3 text-sm font-semibold text-white transition hover:bg-amber-800 disabled:cursor-not-allowed disabled:opacity-60"
            >
              {reportLoading ? (
                <Loader2 size={18} className="animate-spin" />
              ) : (
                <Search size={18} />
              )}

              {reportLoading ? 'Generating...' : 'Generate Report'}
            </button>
          </div>

        </div>

        {reportError && (
          <p className="mt-4 text-sm text-red-600">
            {reportError}
          </p>
        )}

        {report && (
          <div className="mt-6 rounded-xl border border-amber-200 bg-amber-50 p-5">

            <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">

              <div>
                <p className="text-sm font-medium text-amber-800">
                  Revenue Report Generated
                </p>

                <p className="mt-2 text-sm text-slate-600">
                  Period: {report.startDate} to {report.endDate}
                </p>

                <h3 className="mt-2 text-3xl font-bold text-slate-900">
                  {formatCurrency(report.totalRevenue)}
                </h3>

                <p className="mt-1 text-sm text-slate-500">
                  Total completed-order revenue for the selected period.
                </p>
              </div>

              <div className="flex flex-wrap gap-3">

                <button
                  type="button"
                  onClick={downloadReport}
                  className="flex items-center justify-center gap-2 rounded-lg bg-emerald-600 px-5 py-3 text-sm font-semibold text-white transition hover:bg-emerald-700"
                >
                  <Download size={18} />
                  Download CSV
                </button>

                <button
                  type="button"
                  onClick={downloadPDF}
                  className="flex items-center justify-center gap-2 rounded-lg bg-red-600 px-5 py-3 text-sm font-semibold text-white transition hover:bg-red-700"
                >
                  <FileText size={18} />
                  Download PDF
                </button>

              </div>

            </div>

          </div>
        )}

      </div>

      {/* Monthly Revenue Chart */}
      <div className="rounded-xl border bg-white p-6">

        <div className="mb-6 flex items-center gap-3">
          <BarChart3 className="text-amber-700" />

          <div>
            <h2 className="font-semibold text-slate-900">
              Revenue Performance
            </h2>

            <p className="text-sm text-slate-500">
              {isBranchManager && branchName
                ? `Monthly revenue - ${branchName}`
                : 'Monthly revenue across all branches.'}
            </p>
          </div>
        </div>

        {hasMonthlyRevenue ? (
          <div className="h-80">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={monthlyData}>
                <CartesianGrid
                  strokeDasharray="3 3"
                  vertical={false}
                />

                <XAxis dataKey="month" />

                <YAxis
                  tickFormatter={(value) =>
                    `₹${Number(value).toLocaleString('en-IN')}`
                  }
                />

                <Tooltip
                  formatter={(value) => [
                    formatCurrency(Number(value)),
                    'Revenue',
                  ]}
                />

                <Bar
                  dataKey="revenue"
                  fill="#92400e"
                  radius={[6, 6, 0, 0]}
                />
              </BarChart>
            </ResponsiveContainer>
          </div>
        ) : (
          <div className="flex min-h-64 flex-col items-center justify-center rounded-lg border border-dashed border-slate-300 bg-slate-50 px-6 text-center">
            <BarChart3 size={36} className="mb-3 text-slate-400" />

            <h3 className="font-semibold text-slate-700">
              No completed-order revenue available yet
            </h3>

            <p className="mt-2 max-w-md text-sm text-slate-500">
              Monthly revenue will appear here when this
              {isBranchManager ? ' branch' : ' business'} has completed orders.
            </p>
          </div>
        )}

      </div>

    </div>
  )
}

export default Reports
