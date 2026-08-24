import { Outlet, useNavigate, Link, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { LogOut, User as UserIcon } from 'lucide-react';

const MainLayout = () => {
  const { profile, signOut } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const handleSignOut = async () => {
    await signOut();
    navigate('/login');
  };

  const getNavLinks = () => {
    if (profile?.role === 'BUSINESS_OWNER') {
      return [
        { path: '/owner', label: 'Overview' },
        { path: '/owner/products', label: 'Products' },
        { path: '/owner/inventory', label: 'Inventory' },
        { path: '/owner/orders', label: 'Orders' },
        { path: '/owner/customers', label: 'Customers' },
        { path: '/owner/reports', label: 'Reports' }
      ];
    }
    if (profile?.role === 'CUSTOMER') {
      return [
        { path: '/customer', label: 'Store' },
        { path: '/customer/cart', label: 'Cart' },
        { path: '/customer/orders', label: 'My Orders' }
      ];
    }
    if (profile?.role === 'SHOP_WORKER') {
      return [
        { path: '/worker', label: 'Worker Panel' }
      ];
    }
    return [];
  };

  return (
    <div className="min-h-screen bg-gray-50 flex flex-col">
      <header className="bg-white shadow-sm border-b sticky top-0 z-30">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="flex justify-between h-16">
            <div className="flex items-center space-x-8">
              <div className="flex items-center cursor-pointer select-none" onClick={() => navigate('/')}>
                <span className="text-xl font-bold text-indigo-600">SmartBiz</span>
                <span className="ml-2 px-2  py-0.5 bg-indigo-50 text-indigo-700 text-[10px] font-bold rounded-full uppercase tracking-wider">
                  {profile?.role?.replace('_', ' ')}
                </span>
              </div>
              
              <nav className="hidden md:flex space-x-1">
                {getNavLinks().map((link) => {
                  const isActive = location.pathname === link.path || (link.path !== '/owner' && link.path !== '/customer' && location.pathname.startsWith(link.path));
                  return (
                    <Link
                      key={link.path}
                      to={link.path}
                      className={`px-3 py-1.5 rounded-md text-xs font-bold uppercase tracking-wider transition-colors duration-150 ${
                        isActive 
                          ? 'bg-indigo-50 text-indigo-700' 
                          : 'text-gray-500 hover:text-indigo-600 hover:bg-slate-50'
                      }`}
                    >
                      {link.label}
                    </Link>
                  );
                })}
              </nav>
            </div>
            
            <div className="flex items-center space-x-4">
              <div className="flex items-center text-gray-700">
                <UserIcon className="h-5 w-5 mr-1" />
                <span className="text-sm font-medium">{profile?.full_name}</span>
              </div>
              <button
                onClick={handleSignOut}
                className="inline-flex items-center px-3 py-2 border border-transparent text-sm leading-4 font-medium rounded-md text-gray-500 bg-white hover:text-gray-700 focus:outline-none transition ease-in-out duration-150 cursor-pointer"
              >
                <LogOut className="h-4 w-4 mr-1" />
                Logout
              </button>
            </div>
          </div>
        </div>
      </header>

      <main className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-8">
        <Outlet />
      </main>
    </div>
  );
};

export default MainLayout;
