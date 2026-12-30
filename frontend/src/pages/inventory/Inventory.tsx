import { useEffect, useMemo, useState } from 'react'
import axios from 'axios'
import {
  Package,
  AlertTriangle,
  Plus,
  ArrowDownUp,
  Search,
  RefreshCw,
  X,
  Minus,
  History,
} from 'lucide-react'
import InventoryOptimization from '../../components/inventory/InventoryOptimization'

const API_URL =
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081'

interface InventoryItem {
  id: number
  branchId: number
  branchName: string
  ingredientId: number
  ingredientName: string
  unit: string
  availableQuantity: number
  minimumStockLevel: number
  lowStock: boolean
  createdAt?: string
  updatedAt?: string
}

interface InventoryTransaction {
  id: number
  branchId: number
  branchName: string
  ingredientId: number
  ingredientName: string
  transactionType: string
  quantity: number
  previousQuantity: number
  newQuantity: number
  reason: string | null
  createdAt: string
}

function Inventory() {
  const [inventory, setInventory] = useState<InventoryItem[]>([])
  const [lowStockItems, setLowStockItems] = useState<InventoryItem[]>([])
  const [transactions, setTransactions] = useState<InventoryTransaction[]>([])

  const [loading, setLoading] = useState(true)
  const [transactionsLoading, setTransactionsLoading] = useState(true)
  const [error, setError] = useState('')
  const [transactionError, setTransactionError] = useState('')
  const [search, setSearch] = useState('')
  const [branchFilter, setBranchFilter] = useState('ALL')

  const [showStockModal, setShowStockModal] = useState(false)
  const [stockAction, setStockAction] = useState<'IN' | 'OUT'>('IN')
  const [selectedItem, setSelectedItem] = useState<InventoryItem | null>(null)
  const [stockQuantity, setStockQuantity] = useState('')
  const [saving, setSaving] = useState(false)
  const [successMessage, setSuccessMessage] = useState('')
  const [userRole, setUserRole] = useState('')

  const token = localStorage.getItem('brewops_token')

  const canUpdateStock =
    userRole === 'SUPER_ADMIN' || userRole === 'BRANCH_MANAGER'

  const config = {
    headers: {
      Authorization: `Bearer ${token}`,
      'Content-Type': 'application/json',
    },
  }

  const fetchInventory = async () => {
    try {
      setLoading(true)
      setError('')

      const [inventoryResponse, lowStockResponse] = await Promise.all([
        axios.get<InventoryItem[]>(`${API_URL}/api/inventory`, config),
        axios.get<InventoryItem[]>(
          `${API_URL}/api/inventory/low-stock`,
          config
        ),
      ])

      setInventory(inventoryResponse.data ?? [])
      setLowStockItems(lowStockResponse.data ?? [])
    } catch (err) {
      console.error('Unable to load inventory:', err)

      if (axios.isAxiosError(err)) {
        setError(
          err.response?.data?.message ||
            'Unable to load inventory. Check your login and backend connection.'
        )
      } else {
        setError('Unable to load inventory.')
      }
    } finally {
      setLoading(false)
    }
  }

  const fetchTransactions = async () => {
    try {
      setTransactionsLoading(true)
      setTransactionError('')

      const response = await axios.get<InventoryTransaction[]>(
        `${API_URL}/api/inventory-transactions`,
        config
      )

      setTransactions(response.data ?? [])
    } catch (err) {
      console.error('Unable to load inventory transactions:', err)

      setTransactions([])

      if (axios.isAxiosError(err)) {
        setTransactionError(
          err.response?.data?.message ||
            'Unable to load transaction history.'
        )
      } else {
        setTransactionError('Unable to load transaction history.')
      }
    } finally {
      setTransactionsLoading(false)
    }
  }

  const refreshAll = async () => {
    await Promise.all([fetchInventory(), fetchTransactions()])
  }

  useEffect(() => {
    try {
      const storedUser = localStorage.getItem('brewops_user')

      if (storedUser) {
        const parsedUser = JSON.parse(storedUser)

        setUserRole(
          String(parsedUser.role?.name || parsedUser.role || '').replace(
            'ROLE_',
            ''
          )
        )
      }
    } catch {
      setUserRole('')
    }

    refreshAll()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const branches = useMemo(
    () =>
      Array.from(
        new Map(
          inventory.map((item) => [
            item.branchId,
            { id: item.branchId, name: item.branchName },
          ])
        ).values()
      ),
    [inventory]
  )

  const filteredInventory = useMemo(() => {
    return inventory.filter((item) => {
      const matchesSearch =
        item.ingredientName.toLowerCase().includes(search.toLowerCase()) ||
        item.branchName.toLowerCase().includes(search.toLowerCase())

      const matchesBranch =
        branchFilter === 'ALL' ||
        String(item.branchId) === branchFilter

      return matchesSearch && matchesBranch
    })
  }, [inventory, search, branchFilter])

  const filteredTransactions = useMemo(() => {
    return transactions
      .filter((transaction) => {
        const matchesSearch =
          transaction.ingredientName
            .toLowerCase()
            .includes(search.toLowerCase()) ||
          transaction.branchName
            .toLowerCase()
            .includes(search.toLowerCase()) ||
          (transaction.reason || '')
            .toLowerCase()
            .includes(search.toLowerCase()) ||
          transaction.transactionType
            .toLowerCase()
            .includes(search.toLowerCase())

        const matchesBranch =
          branchFilter === 'ALL' ||
          String(transaction.branchId) === branchFilter

        return matchesSearch && matchesBranch
      })
      .sort(
        (a, b) =>
          new Date(b.createdAt).getTime() -
          new Date(a.createdAt).getTime()
      )
  }, [transactions, search, branchFilter])

  const openStockModal = (
    item: InventoryItem,
    action: 'IN' | 'OUT'
  ) => {
    setSelectedItem(item)
    setStockAction(action)
    setStockQuantity('')
    setError('')
    setSuccessMessage('')
    setShowStockModal(true)
  }

  const updateStock = async () => {
    if (!selectedItem) return

    const quantity = Number(stockQuantity)

    if (!Number.isFinite(quantity) || quantity <= 0) {
      setError('Enter a valid quantity greater than zero.')
      return
    }

    try {
      setSaving(true)
      setError('')

      const endpoint =
        stockAction === 'IN'
          ? '/api/inventory/stock-in'
          : '/api/inventory/stock-out'

      await axios.post(
        `${API_URL}${endpoint}`,
        {
          branchId: selectedItem.branchId,
          ingredientId: selectedItem.ingredientId,
          quantity,
        },
        config
      )

      setShowStockModal(false)
      setStockQuantity('')
      setSelectedItem(null)

      setSuccessMessage(
        stockAction === 'IN'
          ? 'Stock added successfully.'
          : 'Stock deducted successfully.'
      )

      await refreshAll()
    } catch (err) {
      console.error('Stock update failed:', err)

      if (axios.isAxiosError(err)) {
        setError(
          err.response?.data?.message ||
            err.response?.data?.error ||
            'Stock update failed. Check your permissions and available stock.'
        )
      } else {
        setError('Unable to update stock.')
      }
    } finally {
      setSaving(false)
    }
  }

  const totalItems = inventory.length
  const lowStockCount = lowStockItems.length
  const trackedBranches = branches.length

  const formatQuantity = (quantity: number) =>
    Number(quantity).toLocaleString('en-IN', {
      maximumFractionDigits: 2,
    })

  const formatDate = (date: string) => {
    if (!date) return '—'

    const parsedDate = new Date(date)

    if (Number.isNaN(parsedDate.getTime())) return '—'

    return parsedDate.toLocaleString('en-IN', {
      day: '2-digit',
      month: 'short',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
    })
  }

  const getTransactionLabel = (type: string) => {
    const normalized = type.toUpperCase()

    if (normalized.includes('ORDER_DEDUCTION')) return 'Order Deduction'
    if (normalized.includes('STOCK_IN')) return 'Stock In'
    if (normalized.includes('STOCK_OUT')) return 'Stock Out'
    if (normalized.includes('ADJUSTMENT')) return 'Adjustment'

    return normalized.replaceAll('_', ' ')
  }

  const getTransactionStyle = (type: string) => {
    const normalized = type.toUpperCase()

    if (
      normalized.includes('STOCK_IN') ||
      normalized.includes('STOCK_ADDITION')
    ) {
      return 'bg-emerald-50 text-emerald-700'
    }

    if (
      normalized.includes('STOCK_OUT') ||
      normalized.includes('ORDER_DEDUCTION')
    ) {
      return 'bg-amber-50 text-amber-700'
    }

    return 'bg-slate-100 text-slate-700'
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">
            Inventory Management
          </h1>
          <p className="mt-1 text-sm text-slate-500">
            Monitor branch stock, ingredient availability and low-stock alerts.
          </p>
        </div>

        <button
          onClick={refreshAll}
          disabled={loading || transactionsLoading}
          className="flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-sm font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-50"
        >
          <RefreshCw size={17} />
          Refresh
        </button>
      </div>

      {successMessage && (
        <div className="flex items-center justify-between rounded-lg border border-emerald-200 bg-emerald-50 p-3 text-sm text-emerald-700">
          {successMessage}
          <button onClick={() => setSuccessMessage('')}>
            <X size={17} />
          </button>
        </div>
      )}

      {error && (
        <div className="flex items-center justify-between rounded-lg border border-red-200 bg-red-50 p-3 text-sm text-red-700">
          {error}
          <button onClick={() => setError('')}>
            <X size={17} />
          </button>
        </div>
      )}

      <div className="grid gap-5 md:grid-cols-3">
        <div className="rounded-xl border bg-white p-5">
          <Package className="text-amber-700" />
          <p className="mt-3 text-sm text-slate-500">
            Total Inventory Records
          </p>
          <h2 className="mt-1 text-2xl font-bold">
            {loading ? '—' : totalItems}
          </h2>
        </div>

        <div className="rounded-xl border bg-white p-5">
          <AlertTriangle className="text-red-600" />
          <p className="mt-3 text-sm text-slate-500">Low Stock Items</p>
          <h2 className="mt-1 text-2xl font-bold">
            {loading ? '—' : lowStockCount}
          </h2>
        </div>

        <div className="rounded-xl border bg-white p-5">
          <ArrowDownUp className="text-emerald-600" />
          <p className="mt-3 text-sm text-slate-500">Branches Tracked</p>
          <h2 className="mt-1 text-2xl font-bold">
            {loading ? '—' : trackedBranches}
          </h2>
        </div>
      </div>

      <div className="rounded-xl border bg-white p-5">
        <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
          <div>
            <h2 className="font-semibold text-slate-900">
              Inventory Overview
            </h2>
            <p className="mt-1 text-sm text-slate-500">
              Live ingredient stock across accessible branches.
            </p>
          </div>

          <div className="flex flex-wrap gap-3">
            <div className="relative">
              <Search
                size={17}
                className="absolute left-3 top-1/2 -translate-y-1/2 text-slate-400"
              />
              <input
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Search ingredient or branch"
                className="w-64 rounded-lg border border-slate-200 py-2 pl-9 pr-3 text-sm outline-none focus:border-amber-700"
              />
            </div>

            <select
              value={branchFilter}
              onChange={(e) => setBranchFilter(e.target.value)}
              className="rounded-lg border border-slate-200 px-3 py-2 text-sm outline-none focus:border-amber-700"
            >
              <option value="ALL">All Branches</option>
              {branches.map((branch) => (
                <option key={branch.id} value={String(branch.id)}>
                  {branch.name}
                </option>
              ))}
            </select>
          </div>
        </div>

        {loading ? (
          <div className="flex items-center justify-center gap-2 py-12 text-sm text-slate-500">
            <RefreshCw size={18} className="animate-spin" />
            Loading inventory...
          </div>
        ) : filteredInventory.length === 0 ? (
          <div className="py-12 text-center text-sm text-slate-500">
            No inventory records found.
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="bg-slate-50 text-slate-500">
                <tr>
                  <th className="p-4">Ingredient</th>
                  <th className="p-4">Branch</th>
                  <th className="p-4">Available</th>
                  <th className="p-4">Minimum Level</th>
                  <th className="p-4">Status</th>
                  {canUpdateStock && <th className="p-4">Actions</th>}
                </tr>
              </thead>

              <tbody>
                {filteredInventory.map((item) => (
                  <tr key={item.id} className="border-t border-slate-100">
                    <td className="p-4 font-medium text-slate-900">
                      {item.ingredientName}
                    </td>

                    <td className="p-4 text-slate-600">
                      {item.branchName}
                    </td>

                    <td className="p-4 font-semibold text-slate-800">
                      {formatQuantity(item.availableQuantity)} {item.unit}
                    </td>

                    <td className="p-4 text-slate-600">
                      {formatQuantity(item.minimumStockLevel)} {item.unit}
                    </td>

                    <td className="p-4">
                      <span
                        className={`rounded-full px-3 py-1 text-xs font-medium ${
                          item.lowStock
                            ? 'bg-red-50 text-red-700'
                            : 'bg-emerald-50 text-emerald-700'
                        }`}
                      >
                        {item.lowStock ? 'Low Stock' : 'In Stock'}
                      </span>
                    </td>

                    {canUpdateStock && (
                      <td className="p-4">
                        <div className="flex gap-2">
                          <button
                            onClick={() => openStockModal(item, 'IN')}
                            title="Add stock"
                            className="rounded-lg bg-emerald-50 p-2 text-emerald-700 hover:bg-emerald-100"
                          >
                            <Plus size={17} />
                          </button>

                          <button
                            onClick={() => openStockModal(item, 'OUT')}
                            title="Deduct stock"
                            className="rounded-lg bg-amber-50 p-2 text-amber-700 hover:bg-amber-100"
                          >
                            <Minus size={17} />
                          </button>
                        </div>
                      </td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      <div className="rounded-xl border bg-white p-5">
        <div className="mb-4 flex items-center gap-2">
          <AlertTriangle className="text-red-600" size={20} />
          <h2 className="font-semibold text-slate-900">
            Low Stock Alerts
          </h2>
        </div>

        {loading ? (
          <p className="text-sm text-slate-500">Checking stock levels...</p>
        ) : lowStockItems.length === 0 ? (
          <p className="text-sm text-emerald-700">
            All inventory items are above their minimum stock levels.
          </p>
        ) : (
          <div className="space-y-3">
            {lowStockItems.map((item) => (
              <div
                key={item.id}
                className="flex flex-wrap items-center justify-between gap-3 rounded-lg border border-red-100 bg-red-50/50 p-3"
              >
                <div>
                  <p className="font-medium text-slate-900">
                    {item.ingredientName}
                  </p>
                  <p className="text-xs text-slate-500">
                    {item.branchName}
                  </p>
                </div>

                <div className="text-right">
                  <p className="font-semibold text-red-700">
                    {formatQuantity(item.availableQuantity)} {item.unit}
                  </p>
                  <p className="text-xs text-slate-500">
                    Minimum: {formatQuantity(item.minimumStockLevel)}{' '}
                    {item.unit}
                  </p>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      {(userRole === 'SUPER_ADMIN' ||
        userRole === 'BUSINESS_ANALYST') && <InventoryOptimization />}

      {/* Inventory Transaction History */}
      <div className="rounded-xl border bg-white p-5">
        <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-2">
            <History className="text-amber-700" size={21} />
            <div>
              <h2 className="font-semibold text-slate-900">
                Inventory Transaction History
              </h2>
              <p className="mt-1 text-sm text-slate-500">
                Track stock additions, deductions and order consumption.
              </p>
            </div>
          </div>

          <span className="rounded-full bg-slate-100 px-3 py-1 text-xs font-medium text-slate-600">
            {transactions.length} Transactions
          </span>
        </div>

        {transactionError && (
          <div className="mb-4 rounded-lg border border-red-200 bg-red-50 p-3 text-sm text-red-700">
            {transactionError}
          </div>
        )}

        {transactionsLoading ? (
          <div className="flex items-center justify-center gap-2 py-10 text-sm text-slate-500">
            <RefreshCw size={18} className="animate-spin" />
            Loading transaction history...
          </div>
        ) : filteredTransactions.length === 0 ? (
          <div className="py-10 text-center">
            <History className="mx-auto mb-2 text-slate-300" size={30} />
            <p className="text-sm text-slate-500">
              No transactions found for the selected filters.
            </p>
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="bg-slate-50 text-slate-500">
                <tr>
                  <th className="whitespace-nowrap p-4">Date & Time</th>
                  <th className="p-4">Ingredient</th>
                  <th className="p-4">Branch</th>
                  <th className="p-4">Transaction</th>
                  <th className="p-4">Quantity</th>
                  <th className="p-4">Previous Stock</th>
                  <th className="p-4">New Stock</th>
                  <th className="p-4">Reason</th>
                </tr>
              </thead>

              <tbody>
                {filteredTransactions.map((transaction) => (
                  <tr
                    key={transaction.id}
                    className="border-t border-slate-100"
                  >
                    <td className="whitespace-nowrap p-4 text-slate-600">
                      {formatDate(transaction.createdAt)}
                    </td>

                    <td className="p-4 font-medium text-slate-900">
                      {transaction.ingredientName}
                    </td>

                    <td className="p-4 text-slate-600">
                      {transaction.branchName}
                    </td>

                    <td className="p-4">
                      <span
                        className={`whitespace-nowrap rounded-full px-3 py-1 text-xs font-medium ${getTransactionStyle(
                          transaction.transactionType
                        )}`}
                      >
                        {getTransactionLabel(transaction.transactionType)}
                      </span>
                    </td>

                    <td className="whitespace-nowrap p-4 font-semibold text-slate-800">
                      {formatQuantity(transaction.quantity)}
                    </td>

                    <td className="whitespace-nowrap p-4 text-slate-600">
                      {formatQuantity(transaction.previousQuantity)}
                    </td>

                    <td className="whitespace-nowrap p-4 font-medium text-slate-800">
                      {formatQuantity(transaction.newQuantity)}
                    </td>

                    <td className="max-w-48 p-4 text-slate-600">
                      {transaction.reason || '—'}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        <p className="mt-3 text-xs text-slate-400">
          Showing newest transactions first. Search and branch filters above
          apply to this history as well.
        </p>
      </div>

      {showStockModal && selectedItem && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4">
          <div className="w-full max-w-md rounded-xl bg-white p-6 shadow-xl">
            <div className="mb-5 flex items-center justify-between">
              <div>
                <h2 className="text-lg font-bold text-slate-900">
                  {stockAction === 'IN' ? 'Add Stock' : 'Deduct Stock'}
                </h2>
                <p className="mt-1 text-sm text-slate-500">
                  {selectedItem.ingredientName} · {selectedItem.branchName}
                </p>
              </div>

              <button
                onClick={() => setShowStockModal(false)}
                className="rounded-lg p-2 text-slate-500 hover:bg-slate-100"
              >
                <X size={19} />
              </button>
            </div>

            <div className="mb-4 rounded-lg bg-slate-50 p-3 text-sm">
              Current stock:{' '}
              <strong>
                {formatQuantity(selectedItem.availableQuantity)}{' '}
                {selectedItem.unit}
              </strong>
            </div>

            <label className="mb-2 block text-sm font-medium text-slate-700">
              Quantity ({selectedItem.unit})
            </label>

            <input
              type="number"
              min="0.01"
              step="0.01"
              value={stockQuantity}
              onChange={(e) => setStockQuantity(e.target.value)}
              placeholder="Enter quantity"
              className="w-full rounded-lg border border-slate-200 px-3 py-2.5 outline-none focus:border-amber-700"
            />

            <div className="mt-6 flex justify-end gap-3">
              <button
                onClick={() => setShowStockModal(false)}
                disabled={saving}
                className="rounded-lg border border-slate-200 px-4 py-2 text-sm text-slate-700 hover:bg-slate-50"
              >
                Cancel
              </button>

              <button
                onClick={updateStock}
                disabled={saving}
                className="rounded-lg bg-amber-800 px-4 py-2 text-sm font-medium text-white hover:bg-amber-900 disabled:opacity-50"
              >
                {saving
                  ? 'Saving...'
                  : stockAction === 'IN'
                    ? 'Confirm Stock-In'
                    : 'Confirm Stock-Out'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}

export default Inventory