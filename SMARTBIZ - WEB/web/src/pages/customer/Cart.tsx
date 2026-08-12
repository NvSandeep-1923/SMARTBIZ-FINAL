import { useLocation, useNavigate } from 'react-router-dom';
import { Product } from '../../types';
import { ArrowLeft, ShoppingCart, CreditCard, Loader2 } from 'lucide-react';
import { supabase } from '../../lib/supabase';
import { useAuth } from '../../context/AuthContext';
import { useState, useEffect } from 'react';

const Cart = () => {
  const location = useLocation();
  const navigate = useNavigate();
  const { profile, user } = useAuth();
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [razorpayLoaded, setRazorpayLoaded] = useState(false);

  useEffect(() => {
    const script = document.createElement('script');
    script.src = 'https://checkout.razorpay.com/v1/checkout.js';
    script.onload = () => setRazorpayLoaded(true);
    script.onerror = () => setError('Razorpay SDK failed to load. Are you online?');
    document.body.appendChild(script);
    return () => {
      document.body.removeChild(script);
    };
  }, []);
  
  const { cart, products } = (location.state as { cart: Record<string, number>, products: Product[] }) || { cart: {}, products: [] };
  
  const cartItems = Object.entries(cart)
    .filter(([_, qty]) => qty > 0)
    .map(([productId, qty]) => {
      const product = products.find(p => p.id === productId);
      return { product, qty };
    })
    .filter(item => item.product !== undefined) as { product: Product, qty: number }[];

  const subtotal = cartItems.reduce((sum, item) => sum + (item.product.price * item.qty), 0);
  // Simplified GST calculation for mock purposes - assuming GST is included or a standard rate
  const total = subtotal; 

  const processOrder = async (paymentId: string) => {
    try {
      const businessId = cartItems[0].product.business_id;
      
      const { data: customerData, error: custError } = await supabase
        .from('customers')
        .select('id')
        .eq('profile_id', profile?.id)
        .single();
        
      if (custError && custError.code !== 'PGRST116') throw custError;
      
      let customerId = customerData?.id;
      
      // 1. Create the Order in Supabase
      // MUST use PENDING per the DB Enum ('PENDING', 'COMPLETED', 'CANCELLED')
      const { data: createdOrder, error: orderError } = await supabase
        .from('orders')
        .insert([{
          business_id: businessId,
          customer_id: customerId,
          total_amount: total,
          status: 'PENDING',
        }])
        .select()
        .single();

      if (orderError || !createdOrder) {
        throw new Error(`Payment succeeded, but order creation failed. Please contact support. Payment ID: ${paymentId}. Error: ${orderError?.message || 'Unknown'}`);
      }

      const orderItems = cartItems.map(item => ({
        order_id: createdOrder.id,
        product_id: item.product.id,
        quantity: item.qty,
        price_at_time: item.product.price,
      }));

      const { error: itemsError } = await supabase
        .from('order_items')
        .insert(orderItems);

      if (itemsError) throw itemsError;

      const paymentRecord = {
        business_id: businessId,
        customer_id: customerId,
        order_id: createdOrder.id,
        amount: total,
        payment_method: 'Razorpay / Online',
        transaction_id: paymentId,
        status: 'COMPLETED',
      };

      await supabase.from('customer_payments').insert([paymentRecord]);
      
      for (const item of cartItems) {
        const { data: inv, error: getInvError } = await supabase
          .from('inventory')
          .select('quantity')
          .eq('product_id', item.product.id)
          .single();
          
        if (!getInvError && inv) {
          await supabase
            .from('inventory')
            .update({ quantity: Math.max(0, inv.quantity - item.qty) })
            .eq('product_id', item.product.id);
        }
      }
      
      // Insert initial delivery_tracking
      await supabase.from('delivery_tracking').insert([{
        order_id: createdOrder.id,
        status: 'PLACED',
        note: 'Order placed successfully'
      }]);
      
      await supabase.from('notifications').insert([{
        user_id: profile?.id, // Note: Should ideally be routed to business owner/workers
        title: 'New Customer Order (Razorpay)',
        body: `Order #${createdOrder.id.substring(0, 8)} for ₹${total.toFixed(2)}. Payment ID: ${paymentId}`,
      }]);

      navigate('/customer/orders', { state: { success: true } });
    } catch (err: any) {
      setError(err.message || 'Error processing order after payment');
    } finally {
      setLoading(false);
    }
  };

  const handleCheckout = async () => {
    if (cartItems.length === 0) return;
    if (!razorpayLoaded) {
      setError('Razorpay SDK not loaded yet. Please wait.');
      return;
    }
    
    setLoading(true);
    setError(null);
    try {
      const options = {
        key: import.meta.env.VITE_RAZORPAY_KEY_ID || 'rzp_test_TN9fGkzG8XaXwv',
        amount: Math.round(total * 100), // amount in paise
        currency: 'INR',
        name: 'SmartBiz Demo',
        description: 'Test Transaction',
        handler: function (response: any) {
          processOrder(response.razorpay_payment_id);
        },
        prefill: {
          name: profile?.full_name || 'Test User',
          email: user?.email || 'test@example.com',
          contact: '9999999999'
        },
        theme: {
          color: '#4f46e5'
        }
      };

      const rzp = new (window as any).Razorpay(options);
      rzp.on('payment.failed', function (response: any) {
        setLoading(false);
        setError(`Payment failed: ${response.error.description}`);
      });
      rzp.open();
    } catch (err: any) {
      setError(err.message || 'Checkout failed to initialize');
      setLoading(false);
    }
  };

  if (cartItems.length === 0) {
    return (
      <div className="max-w-3xl mx-auto text-center py-16 px-4 sm:px-6 lg:px-8">
        <ShoppingCart className="mx-auto h-16 w-16 text-gray-400 mb-4" />
        <h2 className="text-2xl font-extrabold text-gray-900">Your cart is empty</h2>
        <p className="mt-4 text-gray-500">Looks like you haven't added anything to your cart yet.</p>
        <button
          onClick={() => navigate('/customer')}
          className="mt-8 inline-flex items-center px-6 py-3 border border-transparent text-base font-medium rounded-md shadow-sm text-white bg-indigo-600 hover:bg-indigo-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-indigo-500"
        >
          <ArrowLeft className="mr-2 h-5 w-5" />
          Continue Shopping
        </button>
      </div>
    );
  }

  return (
    <div className="max-w-3xl mx-auto">
      <div className="flex items-center mb-8">
        <button onClick={() => navigate(-1)} className="mr-4 p-2 text-gray-400 hover:text-gray-600 rounded-full hover:bg-gray-100 transition-colors">
          <ArrowLeft className="h-6 w-6" />
        </button>
        <h1 className="text-3xl font-extrabold text-gray-900">Checkout</h1>
      </div>

      {error && (
        <div className="mb-6 bg-red-50 border-l-4 border-red-400 p-4 rounded-md">
          <p className="text-sm text-red-700">{error}</p>
        </div>
      )}

      <div className="bg-white shadow overflow-hidden sm:rounded-lg mb-8">
        <ul className="divide-y divide-gray-200">
          {cartItems.map((item) => (
            <li key={item.product.id} className="px-4 py-4 sm:px-6 flex items-center justify-between">
              <div className="flex items-center flex-1">
                <div className="h-16 w-16 bg-gray-100 rounded flex items-center justify-center flex-shrink-0">
                  <span className="text-xl font-bold text-gray-400">{item.product.name.charAt(0)}</span>
                </div>
                <div className="ml-4 flex-1">
                  <h3 className="text-lg font-medium text-gray-900">{item.product.name}</h3>
                  <p className="text-sm text-gray-500">{item.product.category || 'General'}</p>
                </div>
              </div>
              <div className="flex flex-col items-end">
                <div className="text-lg font-medium text-gray-900">₹{(item.product.price * item.qty).toFixed(2)}</div>
                <div className="text-sm text-gray-500">Qty: {item.qty}</div>
              </div>
            </li>
          ))}
        </ul>
        <div className="px-4 py-5 sm:px-6 bg-gray-50 flex justify-between items-center border-t border-gray-200">
          <span className="text-lg font-medium text-gray-900">Total</span>
          <span className="text-2xl font-extrabold text-indigo-600">₹{total.toFixed(2)}</span>
        </div>
      </div>

      <div className="flex justify-end">
        <button
          onClick={handleCheckout}
          disabled={loading}
          className="inline-flex items-center px-6 py-3 border border-transparent text-base font-medium rounded-md shadow-sm text-white bg-indigo-600 hover:bg-indigo-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-indigo-500 disabled:opacity-50 transition-colors"
        >
          {loading ? (
            <Loader2 className="animate-spin -ml-1 mr-2 h-5 w-5" />
          ) : (
            <CreditCard className="-ml-1 mr-2 h-5 w-5" />
          )}
          Pay Securely (Test)
        </button>
      </div>
    </div>
  );
};

export default Cart;
