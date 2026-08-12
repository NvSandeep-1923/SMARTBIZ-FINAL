import { createClient } from '@supabase/supabase-js';
import * as dotenv from 'dotenv';
import { resolve } from 'path';

// Load .env.local
dotenv.config({ path: '.env.local' });

const supabaseUrl = process.env.VITE_SUPABASE_URL;
const supabaseKey = process.env.VITE_SUPABASE_ANON_KEY;

if (!supabaseUrl || !supabaseKey) {
  console.error('Missing Supabase credentials in .env.local');
  process.exit(1);
}

const supabase = createClient(supabaseUrl, supabaseKey);

async function seed() {
  console.log('Starting seed process...');

  // Get the first business
  const { data: businesses, error: bizError } = await supabase.from('businesses').select('*').limit(1);
  if (bizError || !businesses || businesses.length === 0) {
    console.error('No business found. Please register an owner account first.');
    process.exit(1);
  }
  
  const business = businesses[0];
  const businessId = business.id;
  const ownerId = business.owner_id;
  console.log(`Seeding data for business: ${business.name} (${businessId})`);

  // Clear existing mock data if any to maintain idempotency
  // We'll delete products and customers which will cascade to inventory, orders, etc.
  console.log('Cleaning up existing mock data...');
  await supabase.from('products').delete().eq('business_id', businessId);
  await supabase.from('customers').delete().eq('business_id', businessId);
  await supabase.from('notifications').delete().eq('user_id', ownerId);

  // 1. Insert Products
  console.log('Inserting 15 Demo Products...');
  const demoProducts = [
    { name: 'Organic Bananas', category: 'Groceries', price: 60, purchase_price: 40, description: 'Fresh organic bananas per dozen', sku: 'ORG-BN-01', brand: 'FarmFresh' },
    { name: 'Whole Wheat Bread', category: 'Bakery', price: 45, purchase_price: 30, description: '100% whole wheat bread loaf', sku: 'WW-BR-02', brand: 'Britannia' },
    { name: 'Cow Milk 1L', category: 'Dairy', price: 65, purchase_price: 55, description: 'Fresh pasteurized cow milk', sku: 'MILK-1L', brand: 'Amul' },
    { name: 'Wireless Mouse', category: 'Electronics', price: 899, purchase_price: 500, description: 'Ergonomic 2.4GHz wireless mouse', sku: 'WL-MOU-01', brand: 'Logitech' },
    { name: 'USB-C Cable', category: 'Electronics', price: 299, purchase_price: 100, description: 'Fast charging braided USB-C cable 2m', sku: 'USBC-2M', brand: 'Boat' },
    { name: 'Shampoo 400ml', category: 'Personal Care', price: 350, purchase_price: 250, description: 'Anti-dandruff shampoo', sku: 'SHMP-400', brand: 'Head & Shoulders' },
    { name: 'Toothpaste 200g', category: 'Personal Care', price: 120, purchase_price: 80, description: 'Complete care toothpaste', sku: 'TP-200', brand: 'Colgate' },
    { name: 'Dishwash Gel 500ml', category: 'Household', price: 110, purchase_price: 75, description: 'Lemon powered dishwash gel', sku: 'DW-500', brand: 'Vim' },
    { name: 'Floor Cleaner 1L', category: 'Household', price: 180, purchase_price: 130, description: 'Floral fragrance floor cleaner', sku: 'FC-1L', brand: 'Lizol' },
    { name: 'Orange Juice 1L', category: 'Beverages', price: 120, purchase_price: 90, description: '100% pure orange juice', sku: 'OJ-1L', brand: 'Real' },
    { name: 'Green Tea 100g', category: 'Beverages', price: 250, purchase_price: 180, description: 'Organic green tea leaves', sku: 'GT-100', brand: 'Lipton' },
    { name: 'A4 Paper Ream', category: 'Stationery', price: 280, purchase_price: 220, description: '500 sheets A4 size printer paper', sku: 'A4-500', brand: 'JK Copier' },
    { name: 'Ball Pens Pack of 10', category: 'Stationery', price: 100, purchase_price: 60, description: 'Blue ink ball point pens', sku: 'PEN-10', brand: 'Reynolds' },
    { name: 'Almonds 500g', category: 'Groceries', price: 450, purchase_price: 350, description: 'Premium quality California almonds', sku: 'ALM-500', brand: 'Happilo' },
    { name: 'Basmati Rice 5kg', category: 'Groceries', price: 650, purchase_price: 500, description: 'Long grain aged basmati rice', sku: 'BR-5KG', brand: 'Daawat' }
  ];

  const { data: insertedProducts, error: prodErr } = await supabase
    .from('products')
    .insert(demoProducts.map(p => ({ ...p, business_id: businessId })))
    .select();

  if (prodErr) {
    console.error('Failed to insert products:', prodErr);
    return;
  }

  // 2. Insert Inventory
  console.log('Inserting Inventory...');
  const inventoryInsert = insertedProducts.map((p, index) => {
    // Make 2 items low stock, 1 item out of stock
    let qty = Math.floor(Math.random() * 80) + 20; // 20-100
    if (index === 0 || index === 1) qty = 5; // Low stock
    if (index === 2) qty = 0; // Out of stock

    return {
      product_id: p.id,
      quantity: qty,
      low_stock_threshold: 10
    };
  });

  await supabase.from('inventory').insert(inventoryInsert);

  // 3. Insert Customers
  console.log('Inserting 10 Demo Customers...');
  const demoCustomers = Array.from({ length: 10 }).map((_, i) => ({
    business_id: businessId,
    name: `Demo Customer ${i + 1}`,
    email: `customer${i + 1}@demo.com`,
    phone: `98765432${i.toString().padStart(2, '0')}`
  }));

  const { data: insertedCustomers } = await supabase
    .from('customers')
    .insert(demoCustomers)
    .select();

  if (!insertedCustomers) return;

  // 4. Insert Historical Orders
  console.log('Inserting 20 Historical Orders and Payments...');
  const orderStatuses = ['PLACED', 'CONFIRMED', 'PACKED', 'SHIPPED', 'OUT_FOR_DELIVERY', 'DELIVERED'];
  
  for (let i = 0; i < 20; i++) {
    // Pick random customer
    const customer = insertedCustomers[Math.floor(Math.random() * insertedCustomers.length)];
    
    // Pick 2-4 random products
    const orderItems = [];
    let orderTotal = 0;
    const numItems = Math.floor(Math.random() * 3) + 2;
    for (let j = 0; j < numItems; j++) {
      const prod = insertedProducts[Math.floor(Math.random() * insertedProducts.length)];
      const qty = Math.floor(Math.random() * 3) + 1;
      orderItems.push({ product_id: prod.id, quantity: qty, price_at_time: prod.price });
      orderTotal += prod.price * qty;
    }

    // Database Enum constraint: orders.status MUST be PENDING, COMPLETED, or CANCELLED
    const trackingStatus = i < 15 ? 'DELIVERED' : orderStatuses[Math.floor(Math.random() * orderStatuses.length)];
    const dbStatus = trackingStatus === 'DELIVERED' ? 'COMPLETED' : 'PENDING';
    const date = new Date();
    date.setDate(date.getDate() - Math.floor(Math.random() * 30)); // random date in last 30 days

    // Insert Order
    const { data: order, error: oError } = await supabase.from('orders').insert({
      business_id: businessId,
      customer_id: customer.id,
      total_amount: orderTotal,
      status: dbStatus,
      created_at: date.toISOString()
    }).select().single();
    
    if (oError) {
      console.warn('Failed to seed order:', oError.message);
    }

    if (order) {
      // Insert Items
      await supabase.from('order_items').insert(
        orderItems.map(item => ({ ...item, order_id: order.id }))
      );

      // Insert Payment
      const paymentStatus = (i % 5 === 0) ? 'PENDING' : 'COMPLETED';
      await supabase.from('customer_payments').insert({
        business_id: businessId,
        customer_id: customer.id,
        order_id: order.id,
        amount: orderTotal,
        payment_method: 'Razorpay / Online',
        status: paymentStatus,
        payment_date: date.toISOString(),
        created_at: date.toISOString()
      });

      // Insert Delivery Tracking
      const trackingSteps = [];
      const stepsToLog = orderStatuses.slice(0, orderStatuses.indexOf(trackingStatus) + 1);
      
      let stepDate = new Date(date);
      for (const step of stepsToLog) {
        trackingSteps.push({
          order_id: order.id,
          status: step,
          timestamp: stepDate.toISOString()
        });
        stepDate.setHours(stepDate.getHours() + 2); // Add 2 hours for next step
      }
      
      await supabase.from('delivery_tracking').insert(trackingSteps);

      // Insert Sale record if delivered
      if (dbStatus === 'COMPLETED' && paymentStatus === 'COMPLETED') {
        await supabase.from('sales').insert({
          business_id: businessId,
          order_id: order.id,
          amount: orderTotal,
          recorded_at: date.toISOString()
        });
      }
    }
  }

  // 5. Update Risk Analysis for Customers
  console.log('Generating Risk Analysis...');
  const riskInserts = insertedCustomers.map((c, i) => {
    let riskLevel = 'LOW';
    let score = 85 + Math.floor(Math.random() * 10);
    if (i % 4 === 0) {
      riskLevel = 'MODERATE';
      score = 65 + Math.floor(Math.random() * 10);
    }
    if (i % 7 === 0) {
      riskLevel = 'HIGH';
      score = 45 + Math.floor(Math.random() * 10);
    }
    return {
      customer_id: c.id,
      business_id: businessId,
      credit_score: score,
      risk_level: riskLevel
    };
  });
  // Upsert risk analysis
  for (const risk of riskInserts) {
    const { data: existing } = await supabase.from('customer_risk_analysis').select('id').eq('customer_id', risk.customer_id).single();
    if (existing) {
       await supabase.from('customer_risk_analysis').update(risk).eq('id', existing.id);
    } else {
       await supabase.from('customer_risk_analysis').insert(risk);
    }
  }

  // 6. Insert Notifications
  await supabase.from('notifications').insert([
    { user_id: ownerId, title: 'Low Stock Alert', body: 'Organic Bananas are running low on stock (5 remaining)' },
    { user_id: ownerId, title: 'Payment Overdue', body: 'Demo Customer 1 has an overdue payment of ₹450' }
  ]);

  console.log('Seed completed successfully!');
}

seed().catch(err => {
  console.error(err);
  process.exit(1);
});
