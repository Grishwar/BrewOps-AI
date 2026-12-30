
import { lazy, Suspense } from 'react'
import { Navigate, Route, Routes } from 'react-router-dom'
import { useAuth } from './context/AuthContext'

// Authentication
const Login = lazy(() => import('./pages/auth/Login'))
const ProtectedRoute = lazy(() => import('./components/auth/ProtectedRoute'))

// Enterprise Layout
const DashboardLayout = lazy(() => import('./components/layout/DashboardLayout'))

// Enterprise Pages
const Dashboard = lazy(() => import('./pages/dashboard/Dashboard'))
const Branches = lazy(() => import('./pages/branches/Branches'))
const Products = lazy(() => import('./pages/products/Products'))
const Inventory = lazy(() => import('./pages/inventory/Inventory'))
const Orders = lazy(() => import('./pages/orders/Orders'))
const Reports = lazy(() => import('./pages/reports/Reports'))
const SalesIntelligence = lazy(
  () => import('./pages/sales-intelligence/SalesIntelligence')
)
const Users = lazy(() => import('./pages/users/Users'))
const Settings = lazy(() => import('./pages/settings/Settings'))

// Recipe Management
const RecipeManagement = lazy(
  () => import('./pages/recipes/RecipeManagement')
)

// Customer Layout
const CustomerLayout = lazy(() => import('./components/customer/CustomerLayout'))

// Customer Pages
const CustomerHome = lazy(() => import('./pages/customer/CustomerHome'))
const CustomerMenu = lazy(() => import('./pages/customer/CustomerMenu'))
const Cart = lazy(() => import('./pages/customer/Cart'))
const Checkout = lazy(() => import('./pages/customer/Checkout'))
const MyOrders = lazy(() => import('./pages/customer/MyOrders'))
const OrderHistory = lazy(() => import('./pages/customer/OrderHistory'))
const CustomerProfile = lazy(() => import('./pages/customer/CustomerProfile'))

// Role permissions
const ENTERPRISE_ROLES = [
  'SUPER_ADMIN',
  'BRANCH_MANAGER',
  'STAFF',
  'BUSINESS_ANALYST',
]

const ADMIN_ROLES = ['SUPER_ADMIN']

const INVENTORY_ROLES = [
  'SUPER_ADMIN',
  'BRANCH_MANAGER',
  'BUSINESS_ANALYST',
]

const ORDER_ROLES = [
  'SUPER_ADMIN',
  'BRANCH_MANAGER',
  'STAFF',
]

const REPORT_ROLES = [
  'SUPER_ADMIN',
  'BRANCH_MANAGER',
  'BUSINESS_ANALYST',
]

const SALES_INTELLIGENCE_ROLES = [
  'SUPER_ADMIN',
  'BRANCH_MANAGER',
  'BUSINESS_ANALYST',
]

// Loading fallback
function PageLoader() {
  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-50">
      <div className="text-center">
        <div className="mx-auto h-10 w-10 animate-spin rounded-full border-4 border-slate-300 border-t-blue-600" />
        <p className="mt-4 text-sm font-medium text-slate-600">
          Loading BrewOps AI...
        </p>
      </div>
    </div>
  )
}

// Redirect according to authenticated role
function HomeRedirect() {
  const { isAuthenticated, user } = useAuth()

  if (!isAuthenticated || !user) {
    return <Navigate to="/login" replace />
  }

  if (user.role === 'CUSTOMER') {
    return <Navigate to="/customer/home" replace />
  }

  if (ENTERPRISE_ROLES.includes(user.role)) {
    return <Navigate to="/dashboard" replace />
  }

  return <Navigate to="/unauthorized" replace />
}

// Unauthorized page
function Unauthorized() {
  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-50 px-4">
      <div className="max-w-md text-center">
        <h1 className="text-7xl font-bold text-red-600">
          403
        </h1>

        <h2 className="mt-4 text-2xl font-semibold text-slate-800">
          Access Denied
        </h2>

        <p className="mt-3 text-slate-500">
          You do not have permission to access this page.
        </p>

        <button
          onClick={() => window.history.back()}
          className="mt-6 rounded-lg bg-slate-900 px-6 py-3 text-white hover:bg-slate-700"
        >
          Go Back
        </button>
      </div>
    </div>
  )
}

function App() {
  return (
    <Suspense fallback={<PageLoader />}>
      <Routes>
        {/* Public Routes */}
        <Route path="/login" element={<Login />} />
        <Route path="/unauthorized" element={<Unauthorized />} />

        {/* Home Redirect */}
        <Route path="/" element={<HomeRedirect />} />

        {/* Enterprise Portal */}
        <Route element={<ProtectedRoute allowedRoles={ENTERPRISE_ROLES} />}>
          <Route element={<DashboardLayout />}>
            <Route path="/dashboard" element={<Dashboard />} />

            {/* SUPER_ADMIN only */}
            <Route element={<ProtectedRoute allowedRoles={ADMIN_ROLES} />}>
              <Route path="/branches" element={<Branches />} />
              <Route path="/products" element={<Products />} />
              <Route path="/users" element={<Users />} />
              <Route path="/settings" element={<Settings />} />

              {/* Recipe Management */}
              <Route path="/recipes" element={<RecipeManagement />} />
            </Route>

            {/* Inventory */}
            <Route element={<ProtectedRoute allowedRoles={INVENTORY_ROLES} />}>
              <Route path="/inventory" element={<Inventory />} />
            </Route>

            {/* Orders */}
            <Route element={<ProtectedRoute allowedRoles={ORDER_ROLES} />}>
              <Route path="/orders" element={<Orders />} />
            </Route>

            {/* Reports */}
            <Route element={<ProtectedRoute allowedRoles={REPORT_ROLES} />}>
              <Route path="/reports" element={<Reports />} />
            </Route>

            {/* Sales Intelligence */}
            <Route
              element={
                <ProtectedRoute allowedRoles={SALES_INTELLIGENCE_ROLES} />
              }
            >
              <Route
                path="/sales-intelligence"
                element={<SalesIntelligence />}
              />
            </Route>
          </Route>
        </Route>

        {/* Customer Portal */}
        <Route element={<ProtectedRoute allowedRoles={['CUSTOMER']} />}>
          <Route element={<CustomerLayout />}>
            <Route path="/customer/home" element={<CustomerHome />} />
            <Route path="/customer/menu" element={<CustomerMenu />} />
            <Route path="/customer/cart" element={<Cart />} />
            <Route path="/customer/checkout" element={<Checkout />} />
            <Route path="/customer/orders" element={<MyOrders />} />
            <Route path="/customer/history" element={<OrderHistory />} />
            <Route path="/customer/profile" element={<CustomerProfile />} />
          </Route>
        </Route>

        {/* Unknown Routes */}
        <Route path="*" element={<HomeRedirect />} />
      </Routes>
    </Suspense>
  )
}

export default App
