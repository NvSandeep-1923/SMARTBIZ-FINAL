import { useEffect, useState } from 'react';
import { supabase } from '../../lib/supabase';
import { Order } from '../../types';
import { Loader2 } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';

const OwnerOrders = () => {
  const { profile } = useAuth();
  const [orders, setOrders] = useState<Order[]>([]);
  const [loading, setLoading] = useState(true);

  const fetchOrders = async () => {
    try {
      setLoading(true);
      const { data, error } = await supabase
        .from('orders')
        .select('*')
        .eq('business_id', profile?.business_id)
        .order('created_at', { ascending: false });

      if (error) throw error;
      
      if (data) {
        // Fetch latest delivery tracking for these orders to know their exact stage
        const orderIds = data.map(o => o.id);
        const { data: tracking } = await supabase
          .from('delivery_tracking')
          .select('*')
          .in('order_id', orderIds)
          .order('timestamp', { ascending: false });
          
        const trackingMap: Record<string, string> = {};
        if (tracking) {
          tracking.forEach(t => {
            if (!trackingMap[t.order_id]) {
              trackingMap[t.order_id] = t.status;
            }
          });
        }
        
        // Fetch order items to show products
        const { data: items } = await supabase
          .from('order_items')
          .select(`
            order_id,
            quantity,
            products (name)
          `)
          .in('order_id', orderIds);
          
        const itemsMap: Record<string, string> = {};
        if (items) {
          items.forEach((item: any) => {
            const current = itemsMap[item.order_id] ? itemsMap[item.order_id] + ', ' : '';
            itemsMap[item.order_id] = current + `${item.quantity}x ${item.products?.name || 'Unknown'}`;
          });
        }
        
        const ordersWithTracking = data.map(o => ({
          ...o,
          tracking_status: trackingMap[o.id] || o.status,
          items_summary: itemsMap[o.id] || 'No items found'
        }));
        
        setOrders(ordersWithTracking as any[]);
      }
    } catch (err) {
      console.error('Failed to load orders', err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (profile?.business_id) fetchOrders();

    const channel = supabase.channel('owner_order_updates')
      .on('postgres_changes', { event: '*', schema: 'public', table: 'orders' }, () => {
        fetchOrders();
      })
      .subscribe();

    return () => {
      supabase.removeChannel(channel);
    };
  }, [profile]);

  const updateStatus = async (id: string, newStatus: string) => {
    try {
      // 1. Update delivery tracking
      const { error: trackingError } = await supabase.from('delivery_tracking').insert([{
        order_id: id,
        status: newStatus,
        note: `Status updated to ${newStatus}`
      }]);
      
      if (trackingError) {
        if (trackingError.code === 'PGRST205') {
          alert('Warning: The delivery_tracking table is missing from your Supabase database. Intermediate order tracking statuses will not be saved until the 001_complete_order_tracking_notifications_migration.sql script is executed.');
        } else {
          console.error('Failed to update delivery tracking', trackingError);
        }
      }

      // 2. If delivered or cancelled, update the actual order status
      if (newStatus === 'DELIVERED' || newStatus === 'COMPLETED') {
        await supabase.from('orders').update({ status: 'COMPLETED' }).eq('id', id);
        await supabase.from('customer_payments').update({ status: 'COMPLETED' }).eq('order_id', id);
      } else if (newStatus === 'CANCELLED') {
        await supabase.from('orders').update({ status: 'CANCELLED' }).eq('id', id);
      }
      
      fetchOrders();
    } catch (err) {
      console.error('Failed to update status', err);
    }
  };

  const getStatusColor = (status: string) => {
    switch (status) {
      case 'PLACED': return 'bg-yellow-100 text-yellow-800';
      case 'CONFIRMED': return 'bg-blue-100 text-blue-800';
      case 'PACKED': return 'bg-indigo-100 text-indigo-800';
      case 'SHIPPED': return 'bg-purple-100 text-purple-800';
      case 'OUT_FOR_DELIVERY': return 'bg-orange-100 text-orange-800';
      case 'DELIVERED': return 'bg-green-100 text-green-800';
      case 'COMPLETED': return 'bg-green-100 text-green-800';
      case 'CANCELLED': return 'bg-red-100 text-red-800';
      default: return 'bg-gray-100 text-gray-800';
    }
  };

  if (loading && orders.length === 0) {
    return (
      <div className="flex justify-center h-64 items-center">
        <Loader2 className="animate-spin h-8 w-8 text-indigo-600" />
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex justify-between items-center">
        <h1 className="text-2xl font-bold text-gray-900">Manage Orders</h1>
      </div>

      <div className="bg-white shadow overflow-hidden sm:rounded-lg">
        <table className="min-w-full divide-y divide-gray-200">
          <thead className="bg-gray-50">
            <tr>
              <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Order ID</th>
              <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Date</th>
              <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Items</th>
              <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Total</th>
              <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Status</th>
              <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Action</th>
            </tr>
          </thead>
          <tbody className="bg-white divide-y divide-gray-200">
            {orders.map((order) => (
              <tr key={order.id}>
                <td className="px-6 py-4 whitespace-nowrap text-sm font-medium text-indigo-600">
                  #{order.id.substring(0, 8).toUpperCase()}
                </td>
                <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-500">
                  {new Date(order.created_at).toLocaleString()}
                </td>
                <td className="px-6 py-4 text-sm text-gray-500 max-w-xs truncate" title={(order as any).items_summary}>
                  {(order as any).items_summary}
                </td>
                <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-900">
                  ₹{order.total_amount.toFixed(2)}
                </td>
                <td className="px-6 py-4 whitespace-nowrap">
                  <span className={`px-2 inline-flex text-xs leading-5 font-semibold rounded-full ${getStatusColor((order as any).tracking_status || order.status)}`}>
                    {((order as any).tracking_status || order.status).replace(/_/g, ' ')}
                  </span>
                </td>
                <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-500">
                  <select
                    className="mt-1 block w-full py-2 px-3 border border-gray-300 bg-white rounded-md shadow-sm focus:outline-none focus:ring-indigo-500 focus:border-indigo-500 sm:text-sm"
                    value={(order as any).tracking_status || order.status}
                    onChange={(e) => updateStatus(order.id, e.target.value)}
                  >
                    <option value="PENDING">Pending</option>
                    <option value="PLACED">Placed</option>
                    <option value="CONFIRMED">Confirmed</option>
                    <option value="PACKED">Packed</option>
                    <option value="SHIPPED">Shipped</option>
                    <option value="OUT_FOR_DELIVERY">Out for Delivery</option>
                    <option value="DELIVERED">Delivered</option>
                    <option value="COMPLETED">Completed</option>
                    <option value="CANCELLED">Cancelled</option>
                  </select>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
};

export default OwnerOrders;
