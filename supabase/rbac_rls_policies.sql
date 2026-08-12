-- SmartBiz AI Comprehensive Supabase RBAC & Row Level Security (RLS) Policy Setup

-- Enable RLS on all tables
ALTER TABLE profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE businesses ENABLE ROW LEVEL SECURITY;
ALTER TABLE products ENABLE ROW LEVEL SECURITY;
ALTER TABLE inventory ENABLE ROW LEVEL SECURITY;
ALTER TABLE orders ENABLE ROW LEVEL SECURITY;
ALTER TABLE order_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE customers ENABLE ROW LEVEL SECURITY;
ALTER TABLE customer_payments ENABLE ROW LEVEL SECURITY;
ALTER TABLE notifications ENABLE ROW LEVEL SECURITY;

-- 1. PROFILES POLICIES
DROP POLICY IF EXISTS "Allow All for now" ON profiles;
DROP POLICY IF EXISTS "Users can read own profile" ON profiles;
DROP POLICY IF EXISTS "Users can update own profile" ON profiles;
DROP POLICY IF EXISTS "Owners can read business profiles" ON profiles;

CREATE POLICY "Users can read own profile" ON profiles 
  FOR SELECT USING (auth.uid() = id);

CREATE POLICY "Users can update own profile" ON profiles 
  FOR UPDATE USING (auth.uid() = id);

CREATE POLICY "Owners can read business profiles" ON profiles 
  FOR SELECT USING (
    business_id IN (SELECT id FROM businesses WHERE owner_id = auth.uid())
  );

-- 2. BUSINESSES POLICIES
DROP POLICY IF EXISTS "Allow All for now" ON businesses;
DROP POLICY IF EXISTS "Owners can manage own business" ON businesses;
DROP POLICY IF EXISTS "Workers and Customers can read business" ON businesses;

CREATE POLICY "Owners can manage own business" ON businesses 
  FOR ALL USING (owner_id = auth.uid());

CREATE POLICY "Workers and Customers can read business" ON businesses 
  FOR SELECT USING (
    id IN (SELECT business_id FROM profiles WHERE id = auth.uid()) 
    OR 
    id IN (SELECT id FROM businesses)
  );

-- 3. PRODUCTS POLICIES
DROP POLICY IF EXISTS "Allow All for now" ON products;
DROP POLICY IF EXISTS "Owners can manage business products" ON products;
DROP POLICY IF EXISTS "Workers can read and update products for sales" ON products;
DROP POLICY IF EXISTS "Customers can view active products" ON products;

CREATE POLICY "Owners can manage business products" ON products 
  FOR ALL USING (
    business_id IN (SELECT id FROM businesses WHERE owner_id = auth.uid())
  );

CREATE POLICY "Workers can read products for sales" ON products 
  FOR SELECT USING (
    business_id IN (SELECT business_id FROM profiles WHERE id = auth.uid())
  );

CREATE POLICY "Customers can view active products" ON products 
  FOR SELECT USING (true);

-- 4. INVENTORY POLICIES
DROP POLICY IF EXISTS "Allow All for now" ON inventory;
DROP POLICY IF EXISTS "Owners can manage business inventory" ON inventory;
DROP POLICY IF EXISTS "Workers can read inventory" ON inventory;
DROP POLICY IF EXISTS "Workers can update inventory on sale" ON inventory;
DROP POLICY IF EXISTS "Customers can view product availability" ON inventory;

CREATE POLICY "Owners can manage business inventory" ON inventory 
  FOR ALL USING (
    business_id IN (SELECT id FROM businesses WHERE owner_id = auth.uid())
  );

CREATE POLICY "Workers can read inventory" ON inventory 
  FOR SELECT USING (
    business_id IN (SELECT business_id FROM profiles WHERE id = auth.uid())
  );

CREATE POLICY "Workers can update inventory on sale" ON inventory 
  FOR UPDATE USING (
    business_id IN (SELECT business_id FROM profiles WHERE id = auth.uid())
  );

CREATE POLICY "Customers can view product availability" ON inventory 
  FOR SELECT USING (true);

-- 5. ORDERS POLICIES
DROP POLICY IF EXISTS "Allow All for now" ON orders;
DROP POLICY IF EXISTS "Owners can manage business orders" ON orders;
DROP POLICY IF EXISTS "Workers can manage business orders" ON orders;
DROP POLICY IF EXISTS "Customers can read own orders" ON orders;
DROP POLICY IF EXISTS "Customers can insert own orders" ON orders;

CREATE POLICY "Owners can manage business orders" ON orders 
  FOR ALL USING (
    business_id IN (SELECT id FROM businesses WHERE owner_id = auth.uid())
  );

CREATE POLICY "Workers can manage business orders" ON orders 
  FOR ALL USING (
    business_id IN (SELECT business_id FROM profiles WHERE id = auth.uid())
  );

CREATE POLICY "Customers can read own orders" ON orders 
  FOR SELECT USING (
    customer_id = auth.uid() OR customer_id IN (SELECT id FROM customers WHERE profile_id = auth.uid())
  );

CREATE POLICY "Customers can insert own orders" ON orders 
  FOR INSERT WITH CHECK (
    customer_id = auth.uid() OR customer_id IN (SELECT id FROM customers WHERE profile_id = auth.uid())
  );

-- 6. ORDER ITEMS POLICIES
DROP POLICY IF EXISTS "Allow All for now" ON order_items;
DROP POLICY IF EXISTS "Business members and order owners can read order_items" ON order_items;
DROP POLICY IF EXISTS "Order creators can insert order_items" ON order_items;

CREATE POLICY "Business members and order owners can read order_items" ON order_items 
  FOR SELECT USING (
    order_id IN (SELECT id FROM orders WHERE customer_id = auth.uid() OR customer_id IN (SELECT id FROM customers WHERE profile_id = auth.uid()))
    OR
    order_id IN (SELECT id FROM orders WHERE business_id IN (SELECT business_id FROM profiles WHERE id = auth.uid()))
  );

CREATE POLICY "Order creators can insert order_items" ON order_items 
  FOR INSERT WITH CHECK (true);

-- 7. CUSTOMERS POLICIES
DROP POLICY IF EXISTS "Allow All for now" ON customers;
DROP POLICY IF EXISTS "Owners and Workers can manage business customers" ON customers;
DROP POLICY IF EXISTS "Customers can read own customer record" ON customers;
DROP POLICY IF EXISTS "Customers can update own customer record" ON customers;

CREATE POLICY "Owners and Workers can manage business customers" ON customers 
  FOR ALL USING (
    business_id IN (SELECT id FROM businesses WHERE owner_id = auth.uid())
    OR
    business_id IN (SELECT business_id FROM profiles WHERE id = auth.uid())
  );

CREATE POLICY "Customers can read own customer record" ON customers 
  FOR SELECT USING (profile_id = auth.uid());

CREATE POLICY "Customers can update own customer record" ON customers 
  FOR UPDATE USING (profile_id = auth.uid());

-- 8. CUSTOMER PAYMENTS POLICIES
DROP POLICY IF EXISTS "Allow All for now" ON customer_payments;
DROP POLICY IF EXISTS "Owners can manage customer payments" ON customer_payments;
DROP POLICY IF EXISTS "Workers can read and record customer payments" ON customer_payments;
DROP POLICY IF EXISTS "Customers can read own payments" ON customer_payments;

CREATE POLICY "Owners can manage customer payments" ON customer_payments 
  FOR ALL USING (
    business_id IN (SELECT id FROM businesses WHERE owner_id = auth.uid())
  );

CREATE POLICY "Workers can read and record customer payments" ON customer_payments 
  FOR ALL USING (
    business_id IN (SELECT business_id FROM profiles WHERE id = auth.uid())
  );

CREATE POLICY "Customers can read own payments" ON customer_payments 
  FOR SELECT USING (
    customer_id IN (SELECT id FROM customers WHERE profile_id = auth.uid())
  );

-- 9. NOTIFICATIONS POLICIES
DROP POLICY IF EXISTS "Allow All for now" ON notifications;
DROP POLICY IF EXISTS "Users can manage own notifications" ON notifications;

CREATE POLICY "Users can manage own notifications" ON notifications 
  FOR ALL USING (user_id = auth.uid());
