-- SmartBiz Supabase Schema & RLS Policies

-- 1. Create Enums
CREATE TYPE user_role AS ENUM ('BUSINESS_OWNER', 'SHOP_WORKER', 'CUSTOMER');
CREATE TYPE order_status AS ENUM ('PENDING', 'PLACED', 'CONFIRMED', 'PACKED', 'SHIPPED', 'OUT_FOR_DELIVERY', 'DELIVERED', 'COMPLETED', 'CANCELLED');

-- 2. Create Tables

-- Businesses
CREATE TABLE businesses (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- Profiles (extends auth.users)
CREATE TABLE profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    business_id UUID REFERENCES businesses(id) ON DELETE CASCADE,
    full_name TEXT NOT NULL,
    phone_number TEXT,
    role user_role NOT NULL DEFAULT 'CUSTOMER',
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- Products
CREATE TABLE products (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    business_id UUID NOT NULL REFERENCES businesses(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    description TEXT,
    price DECIMAL(10,2) NOT NULL,
    sku TEXT,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- Inventory
CREATE TABLE inventory (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    quantity INT NOT NULL DEFAULT 0,
    low_stock_threshold INT NOT NULL DEFAULT 10,
    last_updated TIMESTAMPTZ DEFAULT NOW()
);

-- Customers (Specific to a business)
CREATE TABLE customers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    business_id UUID NOT NULL REFERENCES businesses(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    email TEXT,
    phone TEXT,
    credit_balance DECIMAL(10,2) DEFAULT 0.00,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- Orders / Invoices
CREATE TABLE orders (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    business_id UUID NOT NULL REFERENCES businesses(id) ON DELETE CASCADE,
    customer_id UUID REFERENCES customers(id) ON DELETE SET NULL,
    worker_id UUID REFERENCES profiles(id) ON DELETE SET NULL,
    total_amount DECIMAL(10,2) NOT NULL,
    status order_status NOT NULL DEFAULT 'COMPLETED',
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- Order Items
CREATE TABLE order_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE RESTRICT,
    quantity INT NOT NULL,
    price_at_time DECIMAL(10,2) NOT NULL
);

-- Notifications
CREATE TABLE notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    body TEXT NOT NULL,
    is_read BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- Enable Realtime for all tables
ALTER PUBLICATION supabase_realtime ADD TABLE businesses, profiles, products, inventory, customers, orders, order_items, notifications;

-- 3. Row Level Security (RLS)

ALTER TABLE businesses ENABLE ROW LEVEL SECURITY;
ALTER TABLE profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE products ENABLE ROW LEVEL SECURITY;
ALTER TABLE inventory ENABLE ROW LEVEL SECURITY;
ALTER TABLE customers ENABLE ROW LEVEL SECURITY;
ALTER TABLE orders ENABLE ROW LEVEL SECURITY;
ALTER TABLE order_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE notifications ENABLE ROW LEVEL SECURITY;

-- Profiles: Users can read their own profile, and Business Owners can read profiles in their business
CREATE POLICY "Users can read own profile" ON profiles FOR SELECT USING (auth.uid() = id);
CREATE POLICY "Owners can read business profiles" ON profiles FOR SELECT USING (
    EXISTS (SELECT 1 FROM profiles AS p WHERE p.id = auth.uid() AND p.role = 'BUSINESS_OWNER' AND p.business_id = profiles.business_id)
);
CREATE POLICY "Users can update own profile" ON profiles FOR UPDATE USING (auth.uid() = id);

-- Businesses: Owners can manage their business
CREATE POLICY "Owners can read own business" ON businesses FOR SELECT USING (owner_id = auth.uid());
CREATE POLICY "Workers can read assigned business" ON businesses FOR SELECT USING (
    id IN (SELECT business_id FROM profiles WHERE id = auth.uid())
);
CREATE POLICY "Owners can update own business" ON businesses FOR UPDATE USING (owner_id = auth.uid());
CREATE POLICY "Owners can insert own business" ON businesses FOR INSERT WITH CHECK (owner_id = auth.uid());

-- Products: Owners and Workers can read. Owners can manage.
CREATE POLICY "Business members can read products" ON products FOR SELECT USING (
    business_id IN (SELECT business_id FROM profiles WHERE id = auth.uid())
);
CREATE POLICY "Owners can insert products" ON products FOR INSERT WITH CHECK (
    business_id IN (SELECT business_id FROM profiles WHERE id = auth.uid() AND role = 'BUSINESS_OWNER')
);
CREATE POLICY "Owners can update products" ON products FOR UPDATE USING (
    business_id IN (SELECT business_id FROM profiles WHERE id = auth.uid() AND role = 'BUSINESS_OWNER')
);

-- Inventory: Same as products, but workers can also update inventory during sales
CREATE POLICY "Business members can read inventory" ON inventory FOR SELECT USING (
    product_id IN (SELECT id FROM products WHERE business_id IN (SELECT business_id FROM profiles WHERE id = auth.uid()))
);
CREATE POLICY "Business members can update inventory" ON inventory FOR UPDATE USING (
    product_id IN (SELECT id FROM products WHERE business_id IN (SELECT business_id FROM profiles WHERE id = auth.uid()))
);

-- Orders: Owners and Workers can manage orders
CREATE POLICY "Business members can read orders" ON orders FOR SELECT USING (
    business_id IN (SELECT business_id FROM profiles WHERE id = auth.uid())
);
CREATE POLICY "Business members can insert orders" ON orders FOR INSERT WITH CHECK (
    business_id IN (SELECT business_id FROM profiles WHERE id = auth.uid())
);

-- Notifications: Users manage their own
CREATE POLICY "Users can read own notifications" ON notifications FOR SELECT USING (user_id = auth.uid());
CREATE POLICY "Users can update own notifications" ON notifications FOR UPDATE USING (user_id = auth.uid());
CREATE POLICY "System can insert notifications" ON notifications FOR INSERT WITH CHECK (true);

-- 4. Triggers & Functions
-- Create profile on signup
CREATE OR REPLACE FUNCTION public.handle_new_user()
RETURNS TRIGGER AS $$
BEGIN
    INSERT INTO public.profiles (id, full_name, role)
    VALUES (new.id, COALESCE(new.raw_user_meta_data->>'full_name', 'New User'), COALESCE((new.raw_user_meta_data->>'role')::user_role, 'CUSTOMER'));
    RETURN new;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

CREATE TRIGGER on_auth_user_created
    AFTER INSERT ON auth.users
    FOR EACH ROW EXECUTE PROCEDURE public.handle_new_user();

-- Direct password reset function by email
CREATE OR REPLACE FUNCTION public.update_user_password_by_email(
    target_email TEXT,
    new_password TEXT
)
RETURNS BOOLEAN
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    user_found BOOLEAN;
BEGIN
    SELECT EXISTS (
        SELECT 1 FROM auth.users WHERE lower(email) = lower(target_email)
    ) INTO user_found;

    IF NOT user_found THEN
        RETURN FALSE;
    END IF;

    UPDATE auth.users
    SET encrypted_password = crypt(new_password, gen_salt('bf')),
        updated_at = NOW()
    WHERE lower(email) = lower(target_email);

    RETURN TRUE;
END;
$$;

GRANT EXECUTE ON FUNCTION public.update_user_password_by_email(TEXT, TEXT) TO anon, authenticated, service_role;

