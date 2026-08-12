import { useEffect, useState } from 'react';
import { supabase } from '../../lib/supabase';
import { Order } from '../../types';
import { Loader2, Package, Truck, CheckCircle, Clock } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';

const Orders = () => {
  const [orders, setOrders] = useState<Order[]>([]);
  const [loading, setLoading] = useState(true);
  const { profile } = useAuth();

  useEffect(() => {
    const fetchOrders = async () => {
      try {
        const { data: customerData } = await supabase
          .from('customers')
          .select('id')
          .eq('profile_id', profile?.id)
          .single();

        if (customerData) {
          const { data, error } = await supabase
            .from('orders')
            .select('*')
            .eq('customer_id', customerData.id)
            .order('created_at', { ascending: false });

          if (data) {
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
            
            const ordersWithTracking = data.map(o => ({
              ...o,
              tracking_status: trackingMap[o.id] || o.status
            }));
            
            setOrders(ordersWithTracking as any[]);
          }
        }
      } catch (err) {
        console.error('Failed to load orders', err);
      } finally {
        setLoading(false);
      }
    };

    if (profile) fetchOrders();

    const channel = supabase.channel('order_updates')
      .on('postgres_changes', { event: '*', schema: 'public', table: 'orders' }, () => {
        fetchOrders();
      })
      .on('postgres_changes', { event: '*', schema: 'public', table: 'delivery_tracking' }, () => {
        fetchOrders();
      })
      .subscribe();

    return () => {
      supabase.removeChannel(channel);
    };
  }, [profile]);

  const getStatusIcon = (status: string) => {
    switch (status) {
      case 'PLACED': return <Clock className="h-6 w-6 text-yellow-500" />;
      case 'CONFIRMED': return <CheckCircle className="h-6 w-6 text-blue-500" />;
      case 'PACKED': return <Package className="h-6 w-6 text-indigo-500" />;
      case 'SHIPPED': return <Truck className="h-6 w-6 text-purple-500" />;
      case 'OUT_FOR_DELIVERY': return <Truck className="h-6 w-6 text-orange-500" />;
      case 'DELIVERED': return <CheckCircle className="h-6 w-6 text-green-500" />;
      default: return <Package className="h-6 w-6 text-gray-500" />;
    }
  };

  if (loading) {
    return (
      <div className="flex items-center justify-center h-64">
        <Loader2 className="animate-spin h-8 w-8 text-indigo-600" />
      </div>
    );
  }

  return (
    <div className="max-w-4xl mx-auto space-y-6">
      <h1 className="text-2xl font-bold text-gray-900">Your Orders</h1>

      {orders.length === 0 ? (
        <div className="text-center py-12 bg-white rounded-lg border border-gray-200">
          <Package className="mx-auto h-12 w-12 text-gray-400" />
          <h3 className="mt-2 text-sm font-medium text-gray-900">No orders found</h3>
          <p className="mt-1 text-sm text-gray-500">You haven't placed any orders yet.</p>
        </div>
      ) : (
        <div className="bg-white shadow overflow-hidden sm:rounded-md">
          <ul className="divide-y divide-gray-200">
            {orders.map((order) => (
              <li key={order.id}>
                <div className="px-4 py-4 sm:px-6 hover:bg-gray-50 transition-colors flex items-start">
                  <div className="flex-shrink-0 mr-4">
                    {getStatusIcon((order as any).tracking_status || order.status)}
                  </div>
                  <div>
                    <h3 className="text-lg font-medium text-gray-900">Order #{order.id.substring(0, 8).toUpperCase()}</h3>
                    <p className="text-sm text-gray-500">Placed on {new Date(order.created_at).toLocaleDateString()}</p>
                    <div className="mt-1 flex items-center">
                      <span className="font-medium capitalize">{((order as any).tracking_status || order.status).replace(/_/g, ' ')}</span>
                    </div>
                  </div>
                  <div className="ml-auto">
                    <p className="px-2 inline-flex text-xs leading-5 font-semibold rounded-full bg-green-100 text-green-800">
                      ₹{order.total_amount.toFixed(2)}
                    </p>
                  </div>
                </div>
              </li>
            ))}
          </ul>
        </div>
      )}
    </div>
  );
};

export default Orders;
