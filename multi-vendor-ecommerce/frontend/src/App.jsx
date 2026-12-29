import { BrowserRouter, Link, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import Navbar from './components/Navbar';
import ProtectedRoute from './components/ProtectedRoute';
import LoginPage from './pages/auth/LoginPage';
import RegisterPage from './pages/auth/RegisterPage';
import ForgotPasswordPage from './pages/auth/ForgotPasswordPage';
import OAuthCallbackPage from './pages/auth/OAuthCallbackPage';
import HomePage from './pages/storefront/HomePage';
import ProductDetailPage from './pages/storefront/ProductDetailPage';
import CartPage from './pages/storefront/CartPage';
import CheckoutPage from './pages/storefront/CheckoutPage';
import OrdersPage from './pages/storefront/OrdersPage';
import AccountPage from './pages/storefront/AccountPage';
import VendorApplyPage from './pages/vendor/VendorApplyPage';
import VendorDashboardPage from './pages/vendor/VendorDashboard';
import AdminDashboardPage from './pages/admin/AdminDashboardPage';

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <div className="flex min-h-screen flex-col bg-slate-50 text-slate-900">
          <Navbar />
          <main className="mx-auto w-full max-w-7xl flex-1 px-4 py-8 sm:px-6">
            <Routes>
              <Route path="/" element={<HomePage />} />
              <Route path="/products/:id" element={<ProductDetailPage />} />
              <Route path="/login" element={<LoginPage />} />
              <Route path="/register" element={<RegisterPage />} />
              <Route path="/forgot-password" element={<ForgotPasswordPage />} />
              <Route path="/oauth2/callback" element={<OAuthCallbackPage />} />
              <Route path="/cart" element={<ProtectedRoute><CartPage /></ProtectedRoute>} />
              <Route path="/checkout" element={<ProtectedRoute><CheckoutPage /></ProtectedRoute>} />
              <Route path="/orders" element={<ProtectedRoute><OrdersPage /></ProtectedRoute>} />
              <Route path="/account" element={<ProtectedRoute><AccountPage /></ProtectedRoute>} />
              <Route path="/vendor/apply" element={<ProtectedRoute><VendorApplyPage /></ProtectedRoute>} />
              <Route path="/vendor" element={<ProtectedRoute requiredRole="ROLE_VENDOR"><VendorDashboardPage /></ProtectedRoute>} />
              <Route path="/admin" element={<ProtectedRoute requiredRole="ROLE_ADMIN"><AdminDashboardPage /></ProtectedRoute>} />
            </Routes>
          </main>
          <footer className="border-t border-slate-200 bg-white py-6 text-xs text-slate-500">
            <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-4 px-4 sm:px-6">
              <p className="font-medium text-slate-600">MarketHub • Everyday Multi-Vendor Marketplace</p>
              <div className="flex gap-5">
                <Link to="/" className="hover:text-indigo-600">Shop</Link>
                <Link to="/vendor/apply" className="hover:text-indigo-600">Sell on MarketHub</Link>
                <Link to="/orders" className="hover:text-indigo-600">Track Orders</Link>
                <Link to="/account" className="hover:text-indigo-600">Account</Link>
              </div>
            </div>
          </footer>
        </div>
      </BrowserRouter>
    </AuthProvider>
  );
}
