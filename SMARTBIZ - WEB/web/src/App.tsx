import { HashRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import { RoleGuard } from './components/RoleGuard';
import { isSupabaseConfigured } from './lib/supabase';
import { SupabaseConfigError } from './components/SupabaseConfigError';

// Layouts
import MainLayout from './layouts/MainLayout';

// Auth Pages
import Login from './pages/auth/Login';
import Register from './pages/auth/Register';
import ForgotPassword from './pages/auth/ForgotPassword';
import ResetPassword from './pages/auth/ResetPassword';

// Customer Pages
import CustomerDashboard from './pages/customer/CustomerDashboard';
import Cart from './pages/customer/Cart';
import Orders from './pages/customer/Orders';

// Owner Pages
import OwnerDashboard from './pages/owner/OwnerDashboard';
import Products from './pages/owner/Products';
import Inventory from './pages/owner/Inventory';
import OwnerOrders from './pages/owner/OwnerOrders';
import Customers from './pages/owner/Customers';
import Reports from './pages/owner/Reports';

// Worker Pages
import WorkerDashboard from './pages/worker/WorkerDashboard';

const AppRoutes = () => {
  const { session, profile, loading } = useAuth();

  if (loading) {
    return (
      <div className="flex items-center justify-center min-h-screen bg-gray-50">
        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-indigo-600"></div>
      </div>
    );
  }

  return (
    <Routes>
      {/* Public Routes */}
      <Route path="/login" element={session && profile ? <Navigate to="/" replace /> : <Login />} />
      <Route path="/register" element={session && profile ? <Navigate to="/" replace /> : <Register />} />
      <Route path="/forgot-password" element={session && profile ? <Navigate to="/" replace /> : <ForgotPassword />} />
      <Route path="/reset-password" element={session && profile ? <Navigate to="/" replace /> : <ResetPassword />} />

      {/* Root redirect based on role */}
      <Route 
        path="/" 
        element={
          !session ? <Navigate to="/login" replace /> :
          profile?.role === 'BUSINESS_OWNER' ? <Navigate to="/owner" replace /> :
          profile?.role === 'SHOP_WORKER' ? <Navigate to="/worker" replace /> :
          <Navigate to="/customer" replace />
        } 
      />

      {/* Customer Routes */}
      <Route path="/customer" element={<RoleGuard allowedRoles={['CUSTOMER']}><MainLayout /></RoleGuard>}>
        <Route index element={<CustomerDashboard />} />
        <Route path="cart" element={<Cart />} />
        <Route path="orders" element={<Orders />} />
      </Route>

      {/* Owner Routes */}
      <Route path="/owner" element={<RoleGuard allowedRoles={['BUSINESS_OWNER']}><MainLayout /></RoleGuard>}>
        <Route index element={<OwnerDashboard />} />
        <Route path="products" element={<Products />} />
        <Route path="inventory" element={<Inventory />} />
        <Route path="orders" element={<OwnerOrders />} />
        <Route path="customers" element={<Customers />} />
        <Route path="reports" element={<Reports />} />
      </Route>

      {/* Worker Routes */}
      <Route path="/worker" element={<RoleGuard allowedRoles={['SHOP_WORKER']}><MainLayout /></RoleGuard>}>
        <Route index element={<WorkerDashboard />} />
      </Route>
      
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
};

function App() {
  if (!isSupabaseConfigured) {
    return <SupabaseConfigError />;
  }

  return (
    <AuthProvider>
      <HashRouter>
        <AppRoutes />
      </HashRouter>
    </AuthProvider>
  );
}

export default App;
