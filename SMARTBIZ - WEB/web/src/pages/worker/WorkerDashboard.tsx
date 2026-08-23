import { useEffect, useState } from 'react';
import { supabase } from '../../lib/supabase';
import { Product, Inventory, Order } from '../../types';
import { Search, ShoppingCart, Loader2, CreditCard, Banknote, Truck, CheckCircle } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';

const WorkerDashboard = () => {
  const { profile } = useAuth();
  const [products, setProducts] = useState<Product[]>([]);
  const [inventory, setInventory] = useState<Record<string, Inventory>>({});
  const [pendingOrders, setPendingOrders] = useState<Order[]>([]);
  
  const [loading, setLoading] = useState(true);
  const [searchQuery, setSearchQuery] = useState('');
  const [cart, setCart] = useState<Record<string, number>>({});
  const [checkoutLoading, setCheckoutLoading] = useState(false);
  const [activeTab, setActiveTab] = useState<'POS' | 'ORDERS'>('POS');

  const fetchWorkerData = async () => {
    try {
      setLoading(true);
      // Fetch products for the business the worker belongs to
      // Fetch business_id from the worker's profile
      const { data: workerData, error: workerErr } = await supabase
        .from('profiles')
        .select('business_id')
        .eq('id', profile?.id)
        .single();
        
      if (workerErr) throw workerErr;
      const businessId = workerData.business_id;

      if (!businessId) return;

      const { data: prods } = await supabase
        .from('products')
        .select('*')
        .eq('business_id', businessId)
        .eq('status', 'ACTIVE');
        
      if (prods) {
        setProducts(prods as Product[]);
        const { data: invs } = await supabase
          .from('inventory')
          .select('*')
          .in('product_id', prods.map(p => p.id));
          
        const invMap: Record<string, Inventory> = {};
        invs?.forEach(i => { invMap[i.product_id] = i as Inventory; });
        setInventory(invMap);
      }

      // Fetch all pending orders
      const { data: orders } = await supabase
        .from('orders')
        .select('*')
        .eq('business_id', businessId)
        .eq('status', 'PENDING')
        .order('created_at', { ascending: false });
        
      if (orders) {
        // Fetch latest delivery tracking for these orders to know their exact stage
        const orderIds = orders.map(o => o.id);
        const { data: tracking } = await supabase
          .from('delivery_tracking')
          .select('*')
          .in('order_id', orderIds)
          .order('timestamp', { ascending: false });
          
        const trackingMap: Record<string, string> = {};
        if (tracking) {
          // Since it's ordered by timestamp descending, the first we see is the latest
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
        
        // Attach tracking status to order objects for UI rendering
        const ordersWithTracking = orders.map(o => ({
          ...o,
          tracking_status: trackingMap[o.id] || 'PENDING',
          items_summary: itemsMap[o.id] || 'No items found'
        }));
        
        setPendingOrders(ordersWithTracking as any[]);
      }

    } catch (err) {
      console.error('Error fetching worker data', err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (profile) fetchWorkerData();
  }, [profile]);

  const filteredProducts = products.filter(p => p.name.toLowerCase().includes(searchQuery.toLowerCase()) || p.barcode === searchQuery);

  const addToCart = (id: string) => setCart(prev => ({ ...prev, [id]: (prev[id] || 0) + 1 }));
  const removeFromCart = (id: string) => setCart(prev => {
    const current = prev[id] || 0;
    if (current <= 1) {
      const { [id]: _, ...rest } = prev;
      return rest;
    }
    return { ...prev, [id]: current - 1 };
  });

  const cartItems = Object.entries(cart).map(([id, qty]) => ({
    product: products.find(p => p.id === id)!,
    qty
  })).filter(i => i.product);

  const cartTotal = cartItems.reduce((sum, item) => sum + (item.product.price * item.qty), 0);

  const handleCheckout = async (method: 'CASH' | 'CARD') => {
    if (cartItems.length === 0) return;
    setCheckoutLoading(true);
    try {
      const businessId = cartItems[0].product.business_id;
      
      const order = {
        business_id: businessId,
        worker_id: profile?.id,
        total_amount: cartTotal,
        status: 'DELIVERED', // POS orders are instantly fulfilled
        payment_status: 'PAID',
        payment_method: method,
      };

      const { data: createdOrder, error } = await supabase.from('orders').insert([order]).select().single();
      if (error) throw error;

      const orderItems = cartItems.map(item => ({
        order_id: createdOrder.id,
        product_id: item.product.id,
        quantity: item.qty,
        price_at_time: item.product.price,
      }));

      await supabase.from('order_items').insert(orderItems);

      // Update Inventory
      for (const item of cartItems) {
        const currentInv = inventory[item.product.id];
        if (currentInv) {
          await supabase.from('inventory')
            .update({ quantity: Math.max(0, currentInv.quantity - item.qty) })
            .eq('product_id', item.product.id);
        }
      }

      setCart({});
      fetchWorkerData();
      alert(`Order Successful! Order ID: ${createdOrder.id.substring(0, 8)}`);
    } catch (err) {
      console.error('Checkout failed', err);
      alert('Checkout failed');
    } finally {
      setCheckoutLoading(false);
    }
  };

  const updateOrderStatus = async (id: string, newStatus: string) => {
    try {
      // 1. Always insert into delivery_tracking
      const { error: trackingError } = await supabase.from('delivery_tracking').insert([{
        order_id: id,
        status: newStatus,
        worker_id: profile?.id,
        note: `Status updated by worker`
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
        
        // Also mark payment as COMPLETED if it was cash on delivery
        await supabase.from('customer_payments').update({ status: 'COMPLETED' }).eq('order_id', id);
      } else if (newStatus === 'CANCELLED') {
        await supabase.from('orders').update({ status: 'CANCELLED' }).eq('id', id);
      } else {
        await supabase.from('orders').update({ status: 'PENDING' }).eq('id', id);
      }

      fetchWorkerData();
    } catch (err) {
      console.error('Failed to update order', err);
    }
  };

  if (loading) {
    return (
      <div className="flex justify-center h-64 items-center">
        <Loader2 className="animate-spin h-8 w-8 text-indigo-600" />
      </div>
    );
  }

  return (
    <div className="space-y-6 max-w-7xl mx-auto h-[calc(100vh-8rem)] flex flex-col">
      <div className="flex space-x-4 border-b border-gray-200">
        <button 
          onClick={() => setActiveTab('POS')} 
          className={`py-2 px-4 border-b-2 font-medium text-sm transition-colors ${activeTab === 'POS' ? 'border-indigo-500 text-indigo-600' : 'border-transparent text-gray-500 hover:text-gray-700'}`}
        >
          Point of Sale (POS)
        </button>
        <button 
          onClick={() => setActiveTab('ORDERS')} 
          className={`py-2 px-4 border-b-2 font-medium text-sm transition-colors ${activeTab === 'ORDERS' ? 'border-indigo-500 text-indigo-600' : 'border-transparent text-gray-500 hover:text-gray-700'}`}
        >
          Pending Orders ({pendingOrders.length})
        </button>
      </div>

      {activeTab === 'POS' ? (
        <div className="flex flex-col lg:flex-row gap-6 flex-1 min-h-0">
          {/* Products Grid */}
          <div className="flex-1 flex flex-col min-h-0 bg-white rounded-xl shadow-sm border p-4">
            <div className="mb-4">
              <div className="relative">
                <Search className="absolute left-3 top-1/2 transform -translate-y-1/2 h-5 w-5 text-gray-400" />
                <input
                  type="text"
                  placeholder="Search products by name or scan barcode..."
                  className="w-full pl-10 pr-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-500 focus:border-indigo-500"
                  value={searchQuery}
                  onChange={e => setSearchQuery(e.target.value)}
                />
              </div>
            </div>
            
            <div className="flex-1 overflow-y-auto pr-2">
              <div className="grid grid-cols-2 sm:grid-cols-3 xl:grid-cols-4 gap-4">
                {filteredProducts.map(product => {
                  const stock = inventory[product.id]?.quantity || 0;
                  return (
                    <div 
                      key={product.id} 
                      onClick={() => stock > 0 && addToCart(product.id)}
                      className={`p-4 border rounded-lg cursor-pointer transition-all ${stock > 0 ? 'hover:border-indigo-500 hover:shadow-md bg-white' : 'opacity-50 bg-gray-50 cursor-not-allowed'}`}
                    >
                      <h3 className="font-medium text-gray-900 truncate" title={product.name}>{product.name}</h3>
                      <p className="text-indigo-600 font-bold mt-1">₹{product.price.toFixed(2)}</p>
                      <p className="text-xs text-gray-500 mt-2">{stock} in stock</p>
                    </div>
                  );
                })}
              </div>
            </div>
          </div>

          {/* Cart Sidebar */}
          <div className="w-full lg:w-96 flex flex-col bg-white rounded-xl shadow-sm border p-4 min-h-[400px]">
            <h2 className="text-lg font-bold text-gray-900 mb-4 flex items-center">
              <ShoppingCart className="mr-2 h-5 w-5" /> Current Order
            </h2>
            
            <div className="flex-1 overflow-y-auto mb-4">
              {cartItems.length === 0 ? (
                <div className="text-center text-gray-500 mt-10">Cart is empty</div>
              ) : (
                <ul className="space-y-3">
                  {cartItems.map(item => (
                    <li key={item.product.id} className="flex justify-between items-center border-b pb-2">
                      <div className="flex-1 pr-2">
                        <div className="font-medium text-sm text-gray-900 truncate" title={item.product.name}>{item.product.name}</div>
                        <div className="text-gray-500 text-xs">₹{item.product.price.toFixed(2)} x {item.qty}</div>
                      </div>
                      <div className="flex items-center space-x-2">
                        <button onClick={() => removeFromCart(item.product.id)} className="w-6 h-6 rounded-full bg-gray-100 flex items-center justify-center font-bold text-gray-600 hover:bg-gray-200">-</button>
                        <span className="w-4 text-center text-sm font-medium">{item.qty}</span>
                        <button onClick={() => addToCart(item.product.id)} className="w-6 h-6 rounded-full bg-gray-100 flex items-center justify-center font-bold text-gray-600 hover:bg-gray-200">+</button>
                      </div>
                    </li>
                  ))}
                </ul>
              )}
            </div>

            <div className="border-t pt-4">
              <div className="flex justify-between mb-4">
                <span className="text-lg font-medium">Total</span>
                <span className="text-2xl font-bold text-indigo-600">₹{cartTotal.toFixed(2)}</span>
              </div>
              <div className="grid grid-cols-2 gap-2">
                <button 
                  onClick={() => handleCheckout('CASH')}
                  disabled={cartItems.length === 0 || checkoutLoading}
                  className="flex items-center justify-center px-4 py-3 bg-green-600 text-white rounded-lg hover:bg-green-700 disabled:opacity-50 font-medium"
                >
                  {checkoutLoading ? <Loader2 className="animate-spin h-5 w-5" /> : <Banknote className="mr-2 h-5 w-5" />}
                  Cash
                </button>
                <button 
                  onClick={() => handleCheckout('CARD')}
                  disabled={cartItems.length === 0 || checkoutLoading}
                  className="flex items-center justify-center px-4 py-3 bg-blue-600 text-white rounded-lg hover:bg-blue-700 disabled:opacity-50 font-medium"
                >
                  {checkoutLoading ? <Loader2 className="animate-spin h-5 w-5" /> : <CreditCard className="mr-2 h-5 w-5" />}
                  Card
                </button>
              </div>
            </div>
          </div>
        </div>
      ) : (
        <div className="bg-white shadow overflow-hidden sm:rounded-lg">
          <table className="min-w-full divide-y divide-gray-200">
            <thead className="bg-gray-50">
              <tr>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Order ID</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Items</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Total</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Status</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Action</th>
              </tr>
            </thead>
            <tbody className="bg-white divide-y divide-gray-200">
              {pendingOrders.map(order => (
                <tr key={order.id}>
                  <td className="px-6 py-4 whitespace-nowrap text-sm font-medium text-gray-900">#{order.id.substring(0, 8).toUpperCase()}</td>
                  <td className="px-6 py-4 text-sm text-gray-500 max-w-xs truncate" title={(order as any).items_summary}>
                    {(order as any).items_summary}
                  </td>
                  <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-900">₹{order.total_amount.toFixed(2)}</td>
                  <td className="px-6 py-4 whitespace-nowrap">
                    <span className="px-2 inline-flex text-xs leading-5 font-semibold rounded-full bg-blue-100 text-blue-800">
                      {(order as any).tracking_status?.replace(/_/g, ' ')}
                    </span>
                  </td>
                  <td className="px-6 py-4 whitespace-nowrap text-sm font-medium">
                    {(order as any).tracking_status === 'PLACED' && (
                      <button onClick={() => updateOrderStatus(order.id, 'CONFIRMED')} className="text-indigo-600 hover:text-indigo-900 mr-3">Confirm</button>
                    )}
                    {((order as any).tracking_status === 'CONFIRMED' || (order as any).tracking_status === 'PLACED') && (
                      <button onClick={() => updateOrderStatus(order.id, 'PACKED')} className="text-blue-600 hover:text-blue-900 mr-3">Pack</button>
                    )}
                    {(order as any).tracking_status === 'PACKED' && (
                      <button onClick={() => updateOrderStatus(order.id, 'OUT_FOR_DELIVERY')} className="flex items-center text-green-600 hover:text-green-900">
                        <Truck size={16} className="mr-1"/> Out for Delivery
                      </button>
                    )}
                    {(order as any).tracking_status === 'OUT_FOR_DELIVERY' && (
                      <button onClick={() => updateOrderStatus(order.id, 'DELIVERED')} className="flex items-center text-green-600 hover:text-green-900">
                        <CheckCircle size={16} className="mr-1"/> Mark Delivered
                      </button>
                    )}
                  </td>
                </tr>
              ))}
              {pendingOrders.length === 0 && (
                <tr>
                  <td colSpan={4} className="px-6 py-8 text-center text-gray-500">No pending orders to fulfill.</td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
};

export default WorkerDashboard;
