
import { useEffect, useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { CheckCircle, Coffee, MapPin, ShoppingBag } from 'lucide-react'
import { useAuth } from '../../context/AuthContext'
import { useCart } from '../../context/CartContext'

const API_URL = (
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081'
).replace(/\/+$/, '')

interface Branch {
  id: number
  branchName: string
  branchCode: string
  address: string
  city: string
  state: string
  postalCode: string
  active: boolean
}

interface OrderResponse {
  id: number
  branchId: number
  branchName: string
  customerId: number
  customerName: string
  totalAmount: number
  status: string
  items: {
    productId: number
    productName: string
    quantity: number
    unitPrice: number
    subtotal: number
  }[]
  createdAt: string
}

function Checkout() {
  const navigate = useNavigate()
  const { token } = useAuth()
  const { items, subtotal, clearCart } = useCart()

  const [branches, setBranches] = useState<Branch[]>([])
  const [branchId, setBranchId] = useState('')
  const [loadingBranches, setLoadingBranches] = useState(true)
  const [placingOrder, setPlacingOrder] = useState(false)
  const [error, setError] = useState('')
  const [successOrder, setSuccessOrder] = useState<OrderResponse | null>(null)

  useEffect(() => {
    const fetchBranches = async () => {
      try {
        const response = await fetch(`${API_URL}/api/branches/active`, {
          headers: {
            Authorization: `Bearer ${token}`,
          },
        })

        if (!response.ok) {
          throw new Error(
            response.status === 403
              ? 'Your account cannot access active branches. Check backend permissions.'
              : 'Unable to load branches.'
          )
        }

        const data: Branch[] = await response.json()
        const activeBranches = Array.isArray(data)
          ? data.filter((branch) => branch.active)
          : []

        setBranches(activeBranches)

        if (activeBranches.length > 0) {
          setBranchId(String(activeBranches[0].id))
        }
      } catch (err) {
        setError(
          err instanceof Error ? err.message : 'Unable to load branches.'
        )
      } finally {
        setLoadingBranches(false)
      }
    }

    if (token) {
      fetchBranches()
    } else {
      setError('Please log in again.')
      setLoadingBranches(false)
    }
  }, [token])

  const handlePlaceOrder = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError('')

    if (!branchId) {
      setError('Please select a branch.')
      return
    }

    if (items.length === 0) {
      setError('Your cart is empty.')
      return
    }

    try {
      setPlacingOrder(true)

      const requestBody = {
        branchId: Number(branchId),
        items: items.map((item) => ({
          productId: item.product.id,
          quantity: item.quantity,
        })),
      }

      const response = await fetch(`${API_URL}/api/orders`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify(requestBody),
      })

      const data = await response.json().catch(() => null)

      if (!response.ok) {
        throw new Error(
          data?.message ||
          data?.error ||
          `Order placement failed (${response.status}).`
        )
      }

      setSuccessOrder(data as OrderResponse)
      clearCart()
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Unable to place your order.'
      )
    } finally {
      setPlacingOrder(false)
    }
  }

  if (successOrder) {
    return (
      <section className="mx-auto max-w-2xl rounded-2xl border border-green-200 bg-white p-8 text-center shadow-sm">
        <CheckCircle size={65} className="mx-auto text-green-600" />

        <h1 className="mt-5 text-3xl font-bold text-slate-900">
          Order Placed Successfully!
        </h1>

        <p className="mt-3 text-slate-500">
          Thank you for ordering with BrewOps AI.
        </p>

        <div className="mt-7 rounded-xl bg-green-50 p-5 text-left">
          <div className="flex justify-between py-2">
            <span className="text-slate-600">Order ID</span>
            <strong>#{successOrder.id}</strong>
          </div>

          <div className="flex justify-between py-2">
            <span className="text-slate-600">Branch</span>
            <strong>{successOrder.branchName}</strong>
          </div>

          <div className="flex justify-between py-2">
            <span className="text-slate-600">Status</span>
            <strong className="text-amber-800">
              {successOrder.status}
            </strong>
          </div>

          <div className="mt-3 flex justify-between border-t border-green-200 pt-4">
            <span className="font-semibold">Total</span>
            <strong className="text-xl text-green-700">
              ₹{Number(successOrder.totalAmount).toFixed(2)}
            </strong>
          </div>
        </div>

        <button
          onClick={() => navigate('/customer/orders')}
          className="mt-7 w-full rounded-lg bg-amber-800 px-5 py-3 font-semibold text-white hover:bg-amber-900"
        >
          Track My Order
        </button>

        <Link
          to="/customer/menu"
          className="mt-4 block text-sm text-amber-800 hover:underline"
        >
          Continue Shopping
        </Link>
      </section>
    )
  }

  if (items.length === 0) {
    return (
      <div className="rounded-2xl bg-white p-12 text-center">
        <ShoppingBag size={45} className="mx-auto text-amber-800" />
        <h1 className="mt-4 text-2xl font-bold">Your cart is empty</h1>
        <Link
          to="/customer/menu"
          className="mt-5 inline-block rounded-lg bg-amber-800 px-6 py-3 text-white"
        >
          Browse Menu
        </Link>
      </div>
    )
  }

  return (
    <section className="space-y-7">
      <div>
        <h1 className="text-3xl font-bold text-slate-900">
          Checkout
        </h1>
        <p className="mt-2 text-slate-500">
          Choose your preferred branch and confirm your order.
        </p>
      </div>

      <div className="grid grid-cols-1 gap-7 lg:grid-cols-3">
        <form
          onSubmit={handlePlaceOrder}
          className="space-y-6 lg:col-span-2"
        >
          <div className="rounded-2xl border border-slate-200 bg-white p-6">
            <div className="flex items-center gap-3">
              <MapPin className="text-amber-800" />
              <h2 className="text-xl font-bold">Select Your Branch</h2>
            </div>

            {loadingBranches ? (
              <p className="mt-5 text-sm text-slate-500">
                Loading branches...
              </p>
            ) : branches.length === 0 ? (
              <p className="mt-5 text-sm text-red-600">
                No active branches available.
              </p>
            ) : (
              <div className="mt-5 space-y-3">
                {branches.map((branch) => (
                  <label
                    key={branch.id}
                    className={`flex cursor-pointer items-start gap-3 rounded-xl border p-4 transition ${
                      branchId === String(branch.id)
                        ? 'border-amber-700 bg-amber-50'
                        : 'border-slate-200 hover:border-amber-400'
                    }`}
                  >
                    <input
                      type="radio"
                      name="branch"
                      value={branch.id}
                      checked={branchId === String(branch.id)}
                      onChange={(event) => setBranchId(event.target.value)}
                      className="mt-1 accent-amber-800"
                    />

                    <div className="flex-1">
                      <h3 className="font-semibold text-slate-900">
                        {branch.branchName}
                      </h3>

                      <p className="mt-1 text-sm text-slate-500">
                        {branch.address}, {branch.city}
                      </p>

                      <p className="text-xs text-slate-400">
                        {branch.state} - {branch.postalCode}
                      </p>
                    </div>

                    <Coffee size={21} className="text-amber-800" />
                  </label>
                ))}
              </div>
            )}
          </div>

          {error && (
            <div
              role="alert"
              className="rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700"
            >
              {error}
            </div>
          )}

          <button
            type="submit"
            disabled={
              placingOrder ||
              loadingBranches ||
              branches.length === 0 ||
              !branchId
            }
            className="w-full rounded-xl bg-amber-800 px-5 py-4 font-semibold text-white hover:bg-amber-900 disabled:cursor-not-allowed disabled:opacity-50"
          >
            {placingOrder ? 'Placing Your Order...' : 'Place Order'}
          </button>
        </form>

        <aside className="h-fit rounded-2xl border border-slate-200 bg-white p-6">
          <h2 className="text-lg font-bold">Order Summary</h2>

          <div className="mt-5 space-y-4">
            {items.map((item) => (
              <div
                key={item.product.id}
                className="flex justify-between gap-3 text-sm"
              >
                <span className="text-slate-600">
                  {item.product.productName} × {item.quantity}
                </span>

                <strong>
                  ₹{(
                    Number(item.product.price) * item.quantity
                  ).toFixed(2)}
                </strong>
              </div>
            ))}
          </div>

          <div className="my-5 border-t border-slate-200" />

          <div className="flex justify-between font-bold">
            <span>Estimated Total</span>
            <span className="text-amber-800">
              ₹{subtotal.toFixed(2)}
            </span>
          </div>

          <p className="mt-4 text-xs text-slate-400">
            Final pricing is verified by the BrewOps server when your order is placed.
          </p>
        </aside>
      </div>
    </section>
  )
}

export default Checkout
