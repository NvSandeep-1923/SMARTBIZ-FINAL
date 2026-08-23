import express, { Request, Response, NextFunction } from 'express';
import cors from 'cors';
import * as dotenv from 'dotenv';
import { getSupabase } from './lib/supabase';

// Load variables
dotenv.config();

const app = express();
const PORT = process.env.PORT || 5000;

// Enable CORS
app.use(cors());
app.use(express.json());

// Logger middleware
app.use((req, res, next) => {
  console.log(`[${new Date().toISOString()}] ${req.method} ${req.path}`);
  next();
});

// Root check
app.get('/health', (req, res) => {
  res.json({ success: true, message: 'SmartBiz Backend is active' });
});

// Helper for error formatting
const formatError = (message: string) => ({
  success: false,
  message
});

// ----------------------------------------------------
// AUTH ENDPOINTS
// ----------------------------------------------------
app.post('/api/auth/register', async (req: Request, res: Response) => {
  const { email, password, fullName, role } = req.body;
  const supabase = getSupabase(req);

  try {
    const { data, error } = await supabase.auth.signUp({
      email,
      password,
      options: {
        data: {
          full_name: fullName || 'New User',
          role: role || 'CUSTOMER'
        }
      }
    });

    if (error) throw error;
    res.status(201).json({
      success: true,
      message: 'Registration successful',
      data: data
    });
  } catch (err: any) {
    console.error('Registration error:', err);
    res.status(400).json(formatError(err.message || 'Registration failed'));
  }
});

app.post('/api/auth/login', async (req: Request, res: Response) => {
  const { email, password } = req.body;
  const supabase = getSupabase(req);

  try {
    const { data, error } = await supabase.auth.signInWithPassword({
      email,
      password
    });

    if (error) throw error;

    // Fetch user profile and related business
    const { data: profile, error: profileErr } = await supabase
      .from('profiles')
      .select('*, businesses(*)')
      .eq('id', data.user.id)
      .single();

    if (profileErr && profileErr.code !== 'PGRST116') {
      throw profileErr;
    }

    res.json({
      success: true,
      message: 'Login successful',
      data: {
        session: data.session,
        user: data.user,
        profile: profile || null
      }
    });
  } catch (err: any) {
    console.error('Login error:', err);
    res.status(401).json(formatError(err.message || 'Invalid credentials'));
  }
});

app.put('/api/auth/profile', async (req: Request, res: Response) => {
  const { fullName, phoneNumber } = req.body;
  const supabase = getSupabase(req);

  try {
    const { data: { user }, error: authErr } = await supabase.auth.getUser();
    if (authErr || !user) {
      return res.status(401).json(formatError('Unauthorized'));
    }

    const { data, error } = await supabase
      .from('profiles')
      .update({
        full_name: fullName,
        phone_number: phoneNumber
      })
      .eq('id', user.id)
      .select()
      .single();

    if (error) throw error;

    res.json({
      success: true,
      message: 'Profile updated successfully',
      data
    });
  } catch (err: any) {
    console.error('Profile update error:', err);
    res.status(400).json(formatError(err.message || 'Failed to update profile'));
  }
});

// ----------------------------------------------------
// PRODUCTS & INVENTORY ENDPOINTS
// ----------------------------------------------------
app.get('/api/products', async (req: Request, res: Response) => {
  const { businessId } = req.query;
  const supabase = getSupabase(req);

  try {
    if (!businessId) {
      return res.status(400).json(formatError('businessId is required'));
    }

    const { data, error } = await supabase
      .from('products')
      .select('*, inventory(*)')
      .eq('business_id', businessId)
      .order('created_at', { ascending: false });

    if (error) throw error;
    res.json({ success: true, data });
  } catch (err: any) {
    res.status(400).json(formatError(err.message || 'Failed to fetch products'));
  }
});

app.post('/api/products', async (req: Request, res: Response) => {
  const { business_id, name, description, price, sku, quantity, low_stock_threshold } = req.body;
  const supabase = getSupabase(req);

  try {
    // 1. Insert product
    const { data: newProd, error: prodErr } = await supabase
      .from('products')
      .insert({
        business_id,
        name,
        description,
        price,
        sku
      })
      .select()
      .single();

    if (prodErr) throw prodErr;

    // 2. Initialize inventory record
    const { error: invErr } = await supabase
      .from('inventory')
      .insert({
        product_id: newProd.id,
        quantity: quantity || 0,
        low_stock_threshold: low_stock_threshold || 10
      });

    if (invErr) {
      console.error('Inventory init error, rollback product:', invErr);
      await supabase.from('products').delete().eq('id', newProd.id);
      throw invErr;
    }

    res.status(201).json({
      success: true,
      message: 'Product created successfully',
      data: newProd
    });
  } catch (err: any) {
    console.error('Create product error:', err);
    res.status(400).json(formatError(err.message || 'Failed to create product'));
  }
});

app.put('/api/products/:id', async (req: Request, res: Response) => {
  const { id } = req.params;
  const { name, description, price, sku } = req.body;
  const supabase = getSupabase(req);

  try {
    const { data, error } = await supabase
      .from('products')
      .update({
        name,
        description,
        price,
        sku
      })
      .eq('id', id)
      .select()
      .single();

    if (error) throw error;

    res.json({
      success: true,
      message: 'Product updated successfully',
      data
    });
  } catch (err: any) {
    res.status(400).json(formatError(err.message || 'Failed to update product'));
  }
});

app.delete('/api/products/:id', async (req: Request, res: Response) => {
  const { id } = req.params;
  const supabase = getSupabase(req);

  try {
    // Inventory deletes on cascade in pg constraints
    const { error } = await supabase
      .from('products')
      .delete()
      .eq('id', id);

    if (error) throw error;

    res.json({
      success: true,
      message: 'Product deleted successfully'
    });
  } catch (err: any) {
    res.status(400).json(formatError(err.message || 'Failed to delete product'));
  }
});

app.put('/api/inventory', async (req: Request, res: Response) => {
  const { productId, quantity, lowStockThreshold } = req.body;
  const supabase = getSupabase(req);

  try {
    const updatePayload: any = {};
    if (quantity !== undefined) updatePayload.quantity = quantity;
    if (lowStockThreshold !== undefined) updatePayload.low_stock_threshold = lowStockThreshold;
    updatePayload.last_updated = new Date().toISOString();

    const { data, error } = await supabase
      .from('inventory')
      .update(updatePayload)
      .eq('product_id', productId)
      .select()
      .single();

    if (error) throw error;

    res.json({
      success: true,
      message: 'Inventory updated successfully',
      data
    });
  } catch (err: any) {
    res.status(400).json(formatError(err.message || 'Failed to update inventory'));
  }
});

// ----------------------------------------------------
// ORDERS ENDPOINTS
// ----------------------------------------------------
app.post('/api/orders', async (req: Request, res: Response) => {
  const { order, items } = req.body;
  const supabase = getSupabase(req);

  try {
    const validOrderId = order.id || require('crypto').randomUUID();
    const nowStr = new Date().toISOString();

    // 1. Insert order
    const { data: newOrder, error: orderErr } = await supabase
      .from('orders')
      .insert({
        id: validOrderId,
        business_id: order.businessId,
        customer_id: order.customerId || null,
        worker_id: order.workerId || null,
        total_amount: order.totalAmount,
        status: order.status || 'PLACED',
        payment_status: order.paymentStatus || 'PAID',
        payment_method: order.paymentMethod || 'Online / Cash',
        created_at: order.createdAt || nowStr,
        updated_at: nowStr
      })
      .select()
      .single();

    if (orderErr) throw orderErr;

    // 2. Insert items
    if (items && items.length > 0) {
      const itemsPayload = items.map((it: any) => ({
        id: it.id || require('crypto').randomUUID(),
        order_id: validOrderId,
        product_id: it.productId,
        quantity: it.quantity,
        price_at_time: it.priceAtTime
      }));

      const { error: itemsErr } = await supabase
        .from('order_items')
        .insert(itemsPayload);

      if (itemsErr) {
        console.error('Order items insert failed. Rolling back order:', itemsErr);
        await supabase.from('orders').delete().eq('id', validOrderId);
        throw itemsErr;
      }
    }

    // 3. Create payment transaction if customer exists
    if (order.customerId) {
        try {
            const isCod = order.paymentMethod?.toLowerCase().includes('cash') || 
                          order.paymentMethod?.toLowerCase().includes('cod');
            
            await supabase.from('customer_payments').insert({
                id: require('crypto').randomUUID(),
                business_id: order.businessId,
                customer_id: order.customerId,
                order_id: validOrderId,
                amount: order.totalAmount,
                payment_method: order.paymentMethod || 'Cash on Delivery',
                transaction_id: `TXN_${validOrderId.substring(0, 8).toUpperCase()}`,
                status: isCod ? 'PENDING' : 'COMPLETED'
            });
        } catch (paymentErr) {
            console.warn('Payment record warning, ignoring:', paymentErr);
        }
    }

    res.status(201).json({
      success: true,
      message: 'Order created successfully',
      data: newOrder
    });
  } catch (err: any) {
    console.error('Create order error:', err);
    res.status(400).json(formatError(err.message || 'Failed to create order'));
  }
});

// Helper for status transitions
const isValidTransition = (current: string, next: string): boolean => {
  if (current === next) return true;
  if (next === 'CANCELLED') return current !== 'DELIVERED' && current !== 'COMPLETED';
  
  switch (current) {
    case 'PENDING':
      return ['PLACED', 'CONFIRMED', 'COMPLETED'].includes(next);
    case 'PLACED':
      return ['CONFIRMED', 'CANCELLED'].includes(next);
    case 'CONFIRMED':
      return ['PACKED', 'CANCELLED'].includes(next);
    case 'PACKED':
      return ['SHIPPED', 'CANCELLED'].includes(next);
    case 'SHIPPED':
      return ['OUT_FOR_DELIVERY', 'CANCELLED'].includes(next);
    case 'OUT_FOR_DELIVERY':
      return ['DELIVERED', 'COMPLETED', 'CANCELLED'].includes(next);
    default:
      return false;
  }
};

app.put('/api/orders/:id/status', async (req: Request, res: Response) => {
  const { id } = req.params;
  const { newStatus, userRole } = req.body;
  const supabase = getSupabase(req);

  try {
    // 1. Fetch current order
    const { data: order, error: fetchErr } = await supabase
      .from('orders')
      .select('status')
      .eq('id', id)
      .single();

    if (fetchErr) throw fetchErr;

    // 2. Validate transitions
    if (!isValidTransition(order.status, newStatus)) {
      return res.status(400).json(formatError(`Invalid status transition from ${order.status} to ${newStatus}`));
    }

    // 3. Validate permissions
    if (userRole === 'SHOP_WORKER' && newStatus === 'CANCELLED') {
      return res.status(403).json(formatError('Shop workers cannot cancel orders'));
    }

    // 4. Update status
    const targetStatus = newStatus === 'DELIVERED' ? 'COMPLETED' : newStatus;
    const { data: updatedOrder, error: updateErr } = await supabase
      .from('orders')
      .update({
        status: targetStatus,
        updated_at: new Date().toISOString()
      })
      .eq('id', id)
      .select()
      .single();

    if (updateErr) throw updateErr;

    // Log to delivery tracking
    try {
      await supabase.from('delivery_tracking').insert({
        order_id: id,
        status: newStatus,
        note: `Status updated to ${newStatus}`
      });
    } catch (trErr) {
      console.warn('Could not insert delivery tracking log:', trErr);
    }

    // Update payment status if completed/delivered
    if (newStatus === 'DELIVERED' || newStatus === 'COMPLETED') {
      try {
        await supabase
          .from('customer_payments')
          .update({ status: 'COMPLETED' })
          .eq('order_id', id);
      } catch (payErr) {
        console.warn('Could not update payment status to COMPLETED:', payErr);
      }
    }

    res.json({
      success: true,
      message: 'Order status updated successfully',
      data: updatedOrder
    });
  } catch (err: any) {
    console.error('Update status error:', err);
    res.status(400).json(formatError(err.message || 'Failed to update order status'));
  }
});

// ----------------------------------------------------
// CUSTOMERS & FINANCE ENDPOINTS
// ----------------------------------------------------
app.post('/api/customers', async (req: Request, res: Response) => {
  const { business_id, name, email, phone, credit_balance } = req.body;
  const supabase = getSupabase(req);

  try {
    const { data, error } = await supabase
      .from('customers')
      .insert({
        business_id,
        name,
        email,
        phone,
        credit_balance: credit_balance || 0.0
      })
      .select()
      .single();

    if (error) throw error;

    res.status(201).json({
      success: true,
      message: 'Customer profile created successfully',
      data
    });
  } catch (err: any) {
    res.status(400).json(formatError(err.message || 'Failed to create customer'));
  }
});

app.put('/api/customers/:id', async (req: Request, res: Response) => {
  const { id } = req.params;
  const { name, email, phone, credit_balance } = req.body;
  const supabase = getSupabase(req);

  try {
    const updatePayload: any = {};
    if (name !== undefined) updatePayload.name = name;
    if (email !== undefined) updatePayload.email = email;
    if (phone !== undefined) updatePayload.phone = phone;
    if (credit_balance !== undefined) updatePayload.credit_balance = credit_balance;

    const { data, error } = await supabase
      .from('customers')
      .update(updatePayload)
      .eq('id', id)
      .select()
      .single();

    if (error) throw error;

    res.json({
      success: true,
      message: 'Customer details updated successfully',
      data
    });
  } catch (err: any) {
    res.status(400).json(formatError(err.message || 'Failed to update customer'));
  }
});

app.post('/api/payments', async (req: Request, res: Response) => {
  const { businessId, customerId, amount, paymentMethod, transactionId, status, dueDate } = req.body;
  const supabase = getSupabase(req);

  try {
    // 1. Insert payment record
    const { data: newPayment, error: payErr } = await supabase
      .from('customer_payments')
      .insert({
        id: require('crypto').randomUUID(),
        business_id: businessId,
        customer_id: customerId,
        amount,
        payment_method: paymentMethod || 'UPI / Online',
        transaction_id: transactionId || `TXN_${require('crypto').randomBytes(4).toString('hex').toUpperCase()}`,
        status: status || 'COMPLETED',
        due_date: dueDate || null
      })
      .select()
      .single();

    if (payErr) throw payErr;

    // 2. Adjust customer credit balance
    const { data: customer, error: fetchCustErr } = await supabase
      .from('customers')
      .select('credit_balance')
      .eq('id', customerId)
      .single();

    if (!fetchCustErr && customer) {
      const newBalance = Math.max(0, customer.credit_balance - amount);
      await supabase
        .from('customers')
        .update({ credit_balance: newBalance })
        .eq('id', customerId);
    }

    res.status(201).json({
      success: true,
      message: 'Payment recorded successfully',
      data: newPayment
    });
  } catch (err: any) {
    console.error('Record payment error:', err);
    res.status(400).json(formatError(err.message || 'Failed to record payment'));
  }
});

app.post('/api/reminders', async (req: Request, res: Response) => {
  const { id, businessId, customerId, reminderType, status, sentAt } = req.body;
  const supabase = getSupabase(req);

  try {
    const { data, error } = await supabase
      .from('payment_reminders')
      .insert({
        id: id || require('crypto').randomUUID(),
        business_id: businessId,
        customer_id: customerId,
        reminder_type: reminderType,
        status: status || 'SENT',
        sent_at: sentAt || new Date().toISOString()
      })
      .select()
      .single();

    if (error) throw error;

    res.status(201).json({
      success: true,
      message: 'Reminder logged successfully',
      data
    });
  } catch (err: any) {
    console.error('Log payment reminder error:', err);
    res.status(400).json(formatError(err.message || 'Failed to log reminder'));
  }
});

// Centralized error middleware
app.use((err: any, req: Request, res: Response, next: NextFunction) => {
  console.error('Unhandled error:', err);
  res.status(500).json(formatError('An unexpected server error occurred'));
});

// Start Server
app.listen(PORT, () => {
  console.log(`SmartBiz Backend running on port ${PORT}`);
});
