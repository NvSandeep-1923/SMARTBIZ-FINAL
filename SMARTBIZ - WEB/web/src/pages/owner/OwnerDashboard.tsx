import { useEffect, useState } from 'react';
import { supabase } from '../../lib/supabase';
import { useAuth } from '../../context/AuthContext';
import { BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer } from 'recharts';
import { IndianRupee, ShoppingBag, Users, Package, Loader2 } from 'lucide-react';
import { Link } from 'react-router-dom';

const OwnerDashboard = () => {
  const { profile } = useAuth();
  const [loading, setLoading] = useState(true);
  const [metrics, setMetrics] = useState({
    totalSales: 0,
    totalOrders: 0,
    totalCustomers: 0,
    lowStockItems: 0
  });
  const [salesData, setSalesData] = useState<any[]>([]);

  useEffect(() => {
    const fetchDashboardData = async () => {
      try {
        if (!profile?.business_id) return;

        // Fetch orders for metrics
        const { data: orders } = await supabase
          .from('orders')
          .select('total_amount, created_at, status')
          .eq('business_id', profile.business_id);

        const totalSales = orders?.filter(o => o.status !== 'CANCELLED').reduce((sum, o) => sum + o.total_amount, 0) || 0;
        const totalOrders = orders?.length || 0;

        // Group sales by date for chart (simple last 7 days mockup logic based on real data)
        const last7Days = [...Array(7)].map((_, i) => {
          const d = new Date();
          d.setDate(d.getDate() - i);
          return d.toISOString().split('T')[0];
        }).reverse();

        const chartData = last7Days.map(date => {
          const daySales = orders?.filter(o => o.created_at.startsWith(date) && o.status !== 'CANCELLED')
            .reduce((sum, o) => sum + o.total_amount, 0) || 0;
          
          return {
            name: new Date(date).toLocaleDateString('en-IN', { weekday: 'short' }),
            sales: daySales
          };
        });

        setSalesData(chartData);

        // Fetch customers
        const { count: customersCount } = await supabase
          .from('customers')
          .select('*', { count: 'exact', head: true })
          .eq('business_id', profile.business_id);

        // Fetch low stock inventory (schema: inventory has product_id, products have business_id)
        const { data: bizProducts } = await supabase
          .from('products')
          .select('id')
          .eq('business_id', profile.business_id);
          
        let lowStockCount = 0;
        if (bizProducts && bizProducts.length > 0) {
           const { data: invs } = await supabase
            .from('inventory')
            .select('quantity, low_stock_threshold')
            .in('product_id', bizProducts.map(p => p.id));
            
           lowStockCount = invs?.filter(i => i.quantity <= i.low_stock_threshold).length || 0;
        }

        setMetrics({
          totalSales,
          totalOrders,
          totalCustomers: customersCount || 0,
          lowStockItems: lowStockCount
        });

      } catch (err) {
        console.error('Error fetching dashboard', err);
      } finally {
        setLoading(false);
      }
    };

    fetchDashboardData();
  }, [profile]);

  if (loading) {
    return (
      <div className="flex items-center justify-center h-64">
        <Loader2 className="animate-spin h-8 w-8 text-indigo-600" />
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-gray-900">Business Overview</h1>
      
      {/* Metrics Cards */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-white p-6 rounded-xl shadow-sm border flex items-center">
          <div className="p-3 rounded-lg bg-green-100 text-green-600 mr-4">
            <IndianRupee className="h-6 w-6" />
          </div>
          <div>
            <p className="text-sm font-medium text-gray-500">Total Revenue</p>
            <p className="text-2xl font-bold text-gray-900">₹{metrics.totalSales.toFixed(2)}</p>
          </div>
        </div>
        
        <div className="bg-white p-6 rounded-xl shadow-sm border flex items-center">
          <div className="p-3 rounded-lg bg-blue-100 text-blue-600 mr-4">
            <ShoppingBag className="h-6 w-6" />
          </div>
          <div>
            <p className="text-sm font-medium text-gray-500">Total Orders</p>
            <p className="text-2xl font-bold text-gray-900">{metrics.totalOrders}</p>
          </div>
        </div>
        
        <div className="bg-white p-6 rounded-xl shadow-sm border flex items-center">
          <div className="p-3 rounded-lg bg-purple-100 text-purple-600 mr-4">
            <Users className="h-6 w-6" />
          </div>
          <div>
            <p className="text-sm font-medium text-gray-500">Customers</p>
            <p className="text-2xl font-bold text-gray-900">{metrics.totalCustomers}</p>
          </div>
        </div>
        
        <div className="bg-white p-6 rounded-xl shadow-sm border flex items-center">
          <div className="p-3 rounded-lg bg-orange-100 text-orange-600 mr-4">
            <Package className="h-6 w-6" />
          </div>
          <div>
            <p className="text-sm font-medium text-gray-500">Low Stock Items</p>
            <p className="text-2xl font-bold text-gray-900">{metrics.lowStockItems}</p>
          </div>
        </div>
      </div>

      {/* Main Content Area */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Chart */}
        <div className="lg:col-span-2 bg-white p-6 rounded-xl shadow-sm border">
          <h2 className="text-lg font-medium text-gray-900 mb-4">Sales Last 7 Days</h2>
          <div className="h-72 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={salesData} margin={{ top: 10, right: 10, left: -20, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" vertical={false} />
                <XAxis dataKey="name" axisLine={false} tickLine={false} />
                <YAxis axisLine={false} tickLine={false} tickFormatter={(value) => `₹${value}`} />
                <Tooltip cursor={{ fill: '#f3f4f6' }} contentStyle={{ borderRadius: '8px', border: 'none', boxShadow: '0 4px 6px -1px rgb(0 0 0 / 0.1)' }} />
                <Bar dataKey="sales" fill="#4f46e5" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>
        
        {/* Quick Actions */}
        <div className="bg-white p-6 rounded-xl shadow-sm border flex flex-col">
          <h2 className="text-lg font-medium text-gray-900 mb-4">Quick Actions</h2>
          <div className="space-y-3 flex-1">
            <Link to="/owner/products" className="block w-full text-left px-4 py-3 rounded-lg border border-gray-200 hover:border-indigo-300 hover:bg-indigo-50 transition-colors">
              <div className="font-medium text-gray-900">Manage Products</div>
              <div className="text-sm text-gray-500">Add or edit your catalog</div>
            </Link>
            <Link to="/owner/inventory" className="block w-full text-left px-4 py-3 rounded-lg border border-gray-200 hover:border-indigo-300 hover:bg-indigo-50 transition-colors">
              <div className="font-medium text-gray-900">Inventory Control</div>
              <div className="text-sm text-gray-500">Update stock levels</div>
            </Link>
            <Link to="/owner/orders" className="block w-full text-left px-4 py-3 rounded-lg border border-gray-200 hover:border-indigo-300 hover:bg-indigo-50 transition-colors">
              <div className="font-medium text-gray-900">View Orders</div>
              <div className="text-sm text-gray-500">Process pending orders</div>
            </Link>
            <Link to="/owner/customers" className="block w-full text-left px-4 py-3 rounded-lg border border-gray-200 hover:border-indigo-300 hover:bg-indigo-50 transition-colors">
              <div className="font-medium text-gray-950">Customer Finance</div>
              <div className="text-sm text-gray-500 font-medium">Risk analysis & payments</div>
            </Link>
            <Link to="/owner/reports" className="block w-full text-left px-4 py-3 rounded-slate-100 rounded-lg border border-gray-200 hover:border-indigo-300 hover:bg-indigo-50/50 transition-all duration-200 group">
              <div className="font-semibold text-slate-800 group-hover:text-indigo-600 transition-colors">Business Reports & AI Profit Analytics</div>
              <div className="text-xs text-gray-500 font-medium mt-0.5">Track profitability status, margins, cost of goods, and AI insight summaries</div>
            </Link>
          </div>
        </div>
      </div>
    </div>
  );
};

export default OwnerDashboard;
