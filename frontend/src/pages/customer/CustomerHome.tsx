
import { Link } from 'react-router-dom'
import {
  Coffee,
  ShoppingBag,
  ArrowRight,
  Sparkles,
} from 'lucide-react'

function CustomerHome() {
  return (
    <div className="space-y-10">

      {/* Welcome */}
      <section className="overflow-hidden rounded-3xl bg-gradient-to-r from-amber-950 to-amber-700 p-8 text-white md:p-12">
        <div className="max-w-2xl">
          <div className="mb-4 flex items-center gap-2 text-amber-200">
            <Sparkles size={20} />
            <span className="text-sm font-medium">
              Welcome to BrewOps AI
            </span>
          </div>

          <h1 className="text-3xl font-bold md:text-5xl">
            Your perfect coffee moment starts here.
          </h1>

          <p className="mt-4 text-amber-100">
            Discover your favourite coffee, explore our menu
            and enjoy every sip.
          </p>

          <Link
            to="/customer/menu"
            className="mt-7 inline-flex items-center gap-2 rounded-xl bg-white px-6 py-3 font-semibold text-amber-900 hover:bg-amber-100"
          >
            Explore Menu
            <ArrowRight size={18} />
          </Link>
        </div>
      </section>

      {/* Quick Actions */}
      <section>
        <h2 className="mb-5 text-2xl font-bold text-slate-900">
          Quick Actions
        </h2>

        <div className="grid gap-5 md:grid-cols-2">

          <Link
            to="/customer/menu"
            className="rounded-2xl border border-slate-200 bg-white p-6 transition hover:-translate-y-1 hover:shadow-lg"
          >
            <Coffee size={30} className="text-amber-800" />

            <h3 className="mt-4 text-lg font-bold">
              Browse Coffee Menu
            </h3>

            <p className="mt-2 text-sm text-slate-500">
              Explore coffee, beverages and snacks.
            </p>
          </Link>

          <Link
            to="/customer/orders"
            className="rounded-2xl border border-slate-200 bg-white p-6 transition hover:-translate-y-1 hover:shadow-lg"
          >
            <ShoppingBag size={30} className="text-amber-800" />

            <h3 className="mt-4 text-lg font-bold">
              My Orders
            </h3>

            <p className="mt-2 text-sm text-slate-500">
              Check your current orders.
            </p>
          </Link>

        </div>
      </section>

    </div>
  )
}

export default CustomerHome
