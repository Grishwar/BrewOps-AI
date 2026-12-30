
import { Link } from 'react-router-dom'
import { Minus, Plus, Trash2, ShoppingBag, ArrowRight } from 'lucide-react'
import { useCart } from '../../context/CartContext'

function Cart() {
  const {
    items,
    subtotal,
    increaseQuantity,
    decreaseQuantity,
    removeFromCart,
  } = useCart()

  if (items.length === 0) {
    return (
      <section className="mx-auto max-w-3xl rounded-2xl bg-white p-12 text-center shadow-sm">
        <ShoppingBag size={55} className="mx-auto text-amber-800" />

        <h1 className="mt-5 text-2xl font-bold text-slate-900">
          Your Cart is Empty
        </h1>

        <p className="mt-2 text-slate-500">
          Explore our menu and add your favourite products.
        </p>

        <Link
          to="/customer/menu"
          className="mt-6 inline-flex items-center gap-2 rounded-lg bg-amber-800 px-6 py-3 font-semibold text-white hover:bg-amber-900"
        >
          Explore Menu
        </Link>
      </section>
    )
  }

  return (
    <section className="space-y-7">
      <div>
        <h1 className="text-3xl font-bold text-slate-900">
          Shopping Cart
        </h1>
        <p className="mt-2 text-slate-500">
          Review your selected coffee and beverages.
        </p>
      </div>

      <div className="grid grid-cols-1 gap-7 lg:grid-cols-3">
        <div className="space-y-4 lg:col-span-2">
          {items.map((item) => (
            <article
              key={item.product.id}
              className="flex flex-col gap-4 rounded-2xl border border-slate-200 bg-white p-5 sm:flex-row sm:items-center"
            >
              <div className="flex h-24 w-24 shrink-0 items-center justify-center overflow-hidden rounded-xl bg-amber-50">
                {item.product.imageUrl ? (
                  <img
                    src={item.product.imageUrl}
                    alt={item.product.productName}
                    className="h-full w-full object-cover"
                  />
                ) : (
                  <ShoppingBag size={35} className="text-amber-800" />
                )}
              </div>

              <div className="min-w-0 flex-1">
                <h2 className="font-bold text-slate-900">
                  {item.product.productName}
                </h2>

                <p className="mt-1 text-sm text-slate-500">
                  {item.product.category}
                </p>

                <p className="mt-2 font-semibold text-amber-800">
                  ₹{Number(item.product.price).toFixed(2)}
                </p>
              </div>

              <div className="flex items-center justify-between gap-4 sm:flex-col sm:items-end">
                <div className="flex items-center gap-3">
                  <button
                    onClick={() => decreaseQuantity(item.product.id)}
                    className="rounded-lg border border-slate-200 p-2 hover:bg-slate-100"
                    aria-label="Decrease quantity"
                  >
                    <Minus size={16} />
                  </button>

                  <span className="min-w-5 text-center font-semibold">
                    {item.quantity}
                  </span>

                  <button
                    onClick={() => increaseQuantity(item.product.id)}
                    className="rounded-lg border border-slate-200 p-2 hover:bg-slate-100"
                    aria-label="Increase quantity"
                  >
                    <Plus size={16} />
                  </button>
                </div>

                <p className="font-bold text-slate-900">
                  ₹{(Number(item.product.price) * item.quantity).toFixed(2)}
                </p>

                <button
                  onClick={() => removeFromCart(item.product.id)}
                  className="flex items-center gap-1 text-xs text-red-600 hover:text-red-800"
                >
                  <Trash2 size={14} />
                  Remove
                </button>
              </div>
            </article>
          ))}
        </div>

        <aside className="h-fit rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <h2 className="text-lg font-bold text-slate-900">
            Order Summary
          </h2>

          <div className="mt-5 flex justify-between text-sm text-slate-600">
            <span>Items</span>
            <span>{items.reduce((sum, item) => sum + item.quantity, 0)}</span>
          </div>

          <div className="mt-4 flex justify-between text-sm text-slate-600">
            <span>Subtotal</span>
            <span>₹{subtotal.toFixed(2)}</span>
          </div>

          <div className="my-5 border-t border-slate-200" />

          <div className="flex justify-between font-bold text-slate-900">
            <span>Total</span>
            <span className="text-amber-800">
              ₹{subtotal.toFixed(2)}
            </span>
          </div>

          <p className="mt-3 text-xs text-slate-400">
            Final amount is calculated by the server using current product prices.
          </p>

          <Link
            to="/customer/checkout"
            className="mt-6 flex w-full items-center justify-center gap-2 rounded-lg bg-amber-800 px-4 py-3 font-semibold text-white hover:bg-amber-900"
          >
            Proceed to Checkout
            <ArrowRight size={18} />
          </Link>

          <Link
            to="/customer/menu"
            className="mt-4 block text-center text-sm font-medium text-amber-800 hover:underline"
          >
            Continue Shopping
          </Link>
        </aside>
      </div>
    </section>
  )
}

export default Cart
