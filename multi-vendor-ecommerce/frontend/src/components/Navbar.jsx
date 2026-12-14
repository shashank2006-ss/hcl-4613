import { Link, useNavigate } from 'react-router-dom';
import { Bell, LogOut, Package, Shield, ShoppingCart, Store, User } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export default function Navbar() {
  const { isAuthenticated, user, hasRole, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  return (
    <header className="sticky top-0 z-30 border-b border-slate-200 bg-white/95 backdrop-blur">
      <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6">
        <Link to="/" className="flex items-center gap-2 text-lg font-bold tracking-tight text-indigo-600">
          <Store className="h-6 w-6" />
          <span>MarketHub</span>
        </Link>

        <nav className="flex items-center gap-2 sm:gap-4 text-sm font-medium text-slate-700">
          <Link to="/" className="rounded-lg px-3 py-1.5 hover:bg-slate-100">
            Shop
          </Link>

          {isAuthenticated ? (
            <>
              <Link to="/cart" className="flex items-center gap-1.5 rounded-lg px-3 py-1.5 hover:bg-slate-100">
                <ShoppingCart className="h-4 w-4" />
                <span>Cart</span>
              </Link>
              <Link to="/orders" className="flex items-center gap-1.5 rounded-lg px-3 py-1.5 hover:bg-slate-100">
                <Package className="h-4 w-4" />
                <span>Orders</span>
              </Link>

              {hasRole('ROLE_VENDOR') ? (
                <Link to="/vendor" className="flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-indigo-600 hover:bg-indigo-50">
                  <Store className="h-4 w-4" />
                  <span>Vendor Hub</span>
                </Link>
              ) : (
                !hasRole('ROLE_ADMIN') && (
                  <Link to="/vendor/apply" className="rounded-lg px-3 py-1.5 hover:bg-slate-100">
                    Sell
                  </Link>
                )
              )}

              {hasRole('ROLE_ADMIN') && (
                <Link to="/admin" className="flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-amber-700 hover:bg-amber-50">
                  <Shield className="h-4 w-4" />
                  <span>Admin</span>
                </Link>
              )}

              <Link to="/account" className="flex items-center gap-1.5 rounded-lg px-3 py-1.5 hover:bg-slate-100" title={user?.email}>
                <Bell className="h-4 w-4" />
                <User className="h-4 w-4" />
              </Link>

              <button
                onClick={handleLogout}
                className="flex items-center gap-1 rounded-lg border border-slate-200 px-3 py-1.5 text-slate-600 hover:bg-slate-100"
              >
                <LogOut className="h-4 w-4" />
                <span className="hidden sm:inline">Logout</span>
              </button>
            </>
          ) : (
            <>
              <Link to="/login" className="rounded-lg px-3 py-1.5 hover:bg-slate-100">
                Login
              </Link>
              <Link to="/register" className="rounded-lg bg-indigo-600 px-4 py-1.5 text-white hover:bg-indigo-700">
                Sign Up
              </Link>
            </>
          )}
        </nav>
      </div>
    </header>
  );
}