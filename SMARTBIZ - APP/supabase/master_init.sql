
-- ==========================================
-- SMARTBIZ: COMMERCIAL INVENTORY DB SCRIPT
-- ==========================================

DROP TABLE IF EXISTS error_logs CASCADE;
DROP TABLE IF EXISTS workers CASCADE;
DROP TABLE IF EXISTS order_items CASCADE;
DROP TABLE IF EXISTS orders CASCADE;
DROP TABLE IF EXISTS customers CASCADE;
DROP TABLE IF EXISTS inventory CASCADE;
DROP TABLE IF EXISTS products CASCADE;
DROP TABLE IF EXISTS notifications CASCADE;
DROP TABLE IF EXISTS profiles CASCADE;
DROP TABLE IF EXISTS businesses CASCADE;
DROP TABLE IF EXISTS activity_logs CASCADE;
DROP TABLE IF EXISTS settings CASCADE;
DROP TABLE IF EXISTS analytics CASCADE;
DROP TABLE IF EXISTS reports CASCADE;
DROP TABLE IF EXISTS sales CASCADE;
DROP TABLE IF EXISTS suppliers CASCADE;
DROP TABLE IF EXISTS purchase_orders CASCADE;
DROP TYPE IF EXISTS user_role CASCADE;
DROP TYPE IF EXISTS order_status CASCADE;

CREATE TYPE user_role AS ENUM ('BUSINESS_OWNER', 'SHOP_WORKER', 'CUSTOMER');
CREATE TYPE order_status AS ENUM ('PENDING', 'PLACED', 'CONFIRMED', 'PACKED', 'SHIPPED', 'OUT_FOR_DELIVERY', 'DELIVERED', 'COMPLETED', 'CANCELLED');

CREATE TABLE error_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    error_message TEXT,
    error_detail TEXT,
    error_hint TEXT,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE businesses (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    business_id UUID REFERENCES businesses(id) ON DELETE CASCADE,
    full_name TEXT NOT NULL,
    phone_number TEXT,
    role user_role NOT NULL DEFAULT 'CUSTOMER',
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE workers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    profile_id UUID NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
    business_id UUID REFERENCES businesses(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE suppliers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    business_id UUID NOT NULL REFERENCES businesses(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    contact_person TEXT,
    phone TEXT,
    email TEXT,
    gstin TEXT,
    address TEXT,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE products (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    business_id UUID NOT NULL REFERENCES businesses(id) ON DELETE CASCADE,
    supplier_id UUID REFERENCES suppliers(id) ON DELETE SET NULL,
    product_code TEXT UNIQUE,
    barcode TEXT UNIQUE,
    qr_code TEXT UNIQUE,
    sku TEXT,
    name TEXT NOT NULL,
    category TEXT,
    sub_category TEXT,
    brand TEXT,
    description TEXT,
    image_url TEXT,
    purchase_price DECIMAL(10,2) NOT NULL DEFAULT 0,
    price DECIMAL(10,2) NOT NULL,
    gst DECIMAL(4,2) DEFAULT 0,
    discount DECIMAL(4,2) DEFAULT 0,
    unit TEXT,
    weight TEXT,
    color TEXT,
    size TEXT,
    location TEXT,
    status TEXT DEFAULT 'ACTIVE',
    updated_at TIMESTAMPTZ DEFAULT NOW(),
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE inventory (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    quantity INT NOT NULL DEFAULT 0,
    low_stock_threshold INT NOT NULL DEFAULT 10,
    maximum_stock INT DEFAULT 100,
    batch_number TEXT,
    manufacturing_date DATE,
    expiry_date DATE,
    last_updated TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE customers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    profile_id UUID REFERENCES profiles(id) ON DELETE CASCADE,
    business_id UUID REFERENCES businesses(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    email TEXT,
    phone TEXT,
    credit_balance DECIMAL(10,2) DEFAULT 0.00,
    loyalty_points INT DEFAULT 0,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE orders (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    business_id UUID NOT NULL REFERENCES businesses(id) ON DELETE CASCADE,
    customer_id UUID REFERENCES customers(id) ON DELETE SET NULL,
    worker_id UUID REFERENCES profiles(id) ON DELETE SET NULL,
    total_amount DECIMAL(10,2) NOT NULL,
    status order_status NOT NULL DEFAULT 'COMPLETED',
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE order_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE RESTRICT,
    quantity INT NOT NULL,
    price_at_time DECIMAL(10,2) NOT NULL,
    gst_at_time DECIMAL(4,2) DEFAULT 0,
    discount_at_time DECIMAL(4,2) DEFAULT 0
);

CREATE TABLE purchase_orders (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    business_id UUID NOT NULL REFERENCES businesses(id) ON DELETE CASCADE,
    supplier_id UUID NOT NULL REFERENCES suppliers(id) ON DELETE CASCADE,
    total_amount DECIMAL(10,2) NOT NULL,
    status TEXT DEFAULT 'COMPLETED',
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    body TEXT NOT NULL,
    is_read BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE sales (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    business_id UUID NOT NULL REFERENCES businesses(id) ON DELETE CASCADE,
    order_id UUID REFERENCES orders(id) ON DELETE SET NULL,
    amount DECIMAL(10,2) NOT NULL,
    recorded_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE reports (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    business_id UUID NOT NULL REFERENCES businesses(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    report_type TEXT NOT NULL,
    file_url TEXT,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE analytics (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    business_id UUID NOT NULL REFERENCES businesses(id) ON DELETE CASCADE,
    metric_name TEXT NOT NULL,
    metric_value DECIMAL(12,2) NOT NULL,
    recorded_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE settings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    profile_id UUID NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
    language TEXT DEFAULT 'English',
    notifications_enabled BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE activity_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    profile_id UUID NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
    action TEXT NOT NULL,
    details TEXT,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- ==========================================
-- CUSTOMER FINANCE, PAYMENTS & RISK TABLES
-- ==========================================

CREATE TABLE customer_payments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    business_id UUID NOT NULL REFERENCES businesses(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    order_id UUID REFERENCES orders(id) ON DELETE SET NULL,
    amount DECIMAL(10,2) NOT NULL,
    payment_method TEXT NOT NULL DEFAULT 'UPI / Online',
    transaction_id TEXT,
    invoice_number TEXT,
    status TEXT NOT NULL DEFAULT 'COMPLETED', -- COMPLETED, PENDING, PARTIAL, OVERDUE
    payment_date TIMESTAMPTZ DEFAULT NOW(),
    due_date TIMESTAMPTZ,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE customer_risk_analysis (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    business_id UUID NOT NULL REFERENCES businesses(id) ON DELETE CASCADE,
    credit_score INT NOT NULL DEFAULT 85, -- 0 to 100
    risk_level TEXT NOT NULL DEFAULT 'LOW', -- LOW, MODERATE, HIGH
    avg_delay_days DECIMAL(5,1) DEFAULT 0.0,
    overdue_count INT DEFAULT 0,
    on_time_ratio DECIMAL(5,2) DEFAULT 1.0,
    total_purchases DECIMAL(10,2) DEFAULT 0.0,
    outstanding_balance DECIMAL(10,2) DEFAULT 0.0,
    last_assessment_date TIMESTAMPTZ DEFAULT NOW(),
    CONSTRAINT unique_customer_risk UNIQUE (customer_id)
);

CREATE TABLE payment_reminders (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    business_id UUID NOT NULL REFERENCES businesses(id) ON DELETE CASCADE,
    reminder_type TEXT NOT NULL, -- CALL, WHATSAPP, SMS, EMAIL
    status TEXT DEFAULT 'SENT',
    sent_at TIMESTAMPTZ DEFAULT NOW()
);

-- Enable Realtime
DO $$
BEGIN
  IF EXISTS (SELECT 1 FROM pg_publication WHERE pubname = 'supabase_realtime') THEN
    ALTER PUBLICATION supabase_realtime ADD TABLE businesses, profiles, workers, products, inventory, customers, orders, order_items, notifications, sales, reports, analytics, settings, activity_logs, suppliers, purchase_orders;
  END IF;
EXCEPTION WHEN OTHERS THEN
END $$;

ALTER TABLE businesses ENABLE ROW LEVEL SECURITY;
ALTER TABLE profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE workers ENABLE ROW LEVEL SECURITY;
ALTER TABLE products ENABLE ROW LEVEL SECURITY;
ALTER TABLE inventory ENABLE ROW LEVEL SECURITY;
ALTER TABLE customers ENABLE ROW LEVEL SECURITY;
ALTER TABLE orders ENABLE ROW LEVEL SECURITY;
ALTER TABLE order_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE notifications ENABLE ROW LEVEL SECURITY;
ALTER TABLE sales ENABLE ROW LEVEL SECURITY;
ALTER TABLE reports ENABLE ROW LEVEL SECURITY;
ALTER TABLE analytics ENABLE ROW LEVEL SECURITY;
ALTER TABLE settings ENABLE ROW LEVEL SECURITY;
ALTER TABLE activity_logs ENABLE ROW LEVEL SECURITY;
ALTER TABLE suppliers ENABLE ROW LEVEL SECURITY;
ALTER TABLE purchase_orders ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Allow All for now" ON profiles FOR ALL USING (true);
CREATE POLICY "Allow All for now" ON businesses FOR ALL USING (true);
CREATE POLICY "Allow All for now" ON products FOR ALL USING (true);
CREATE POLICY "Allow All for now" ON inventory FOR ALL USING (true);
CREATE POLICY "Allow All for now" ON orders FOR ALL USING (true);
CREATE POLICY "Allow All for now" ON order_items FOR ALL USING (true);
CREATE POLICY "Allow All for now" ON customers FOR ALL USING (true);
CREATE POLICY "Allow All for now" ON suppliers FOR ALL USING (true);
CREATE POLICY "Allow All for now" ON purchase_orders FOR ALL USING (true);
CREATE POLICY "Allow All for now" ON activity_logs FOR ALL USING (true);
CREATE POLICY "Allow All for now" ON sales FOR ALL USING (true);
CREATE POLICY "Allow All for now" ON analytics FOR ALL USING (true);

-- handle_new_user TRIGGER
CREATE OR REPLACE FUNCTION public.handle_new_user()
RETURNS TRIGGER AS $$
DECLARE
    new_role_str TEXT;
    new_role user_role;
    new_business_id UUID;
    full_name_val TEXT;
    phone_val TEXT;
    email_val TEXT;
BEGIN
    new_role_str := new.raw_user_meta_data->>'role';
    IF new_role_str = 'BUSINESS_OWNER' THEN new_role := 'BUSINESS_OWNER';
    ELSIF new_role_str = 'SHOP_WORKER' THEN new_role := 'SHOP_WORKER';
    ELSE new_role := 'CUSTOMER'; END IF;
    full_name_val := COALESCE(new.raw_user_meta_data->>'full_name', 'New User');
    phone_val := new.raw_user_meta_data->>'phone';
    email_val := new.email;
    
    INSERT INTO public.profiles (id, full_name, role, phone_number) VALUES (new.id, full_name_val, new_role, phone_val) ON CONFLICT DO NOTHING;
    
    IF new_role = 'BUSINESS_OWNER' THEN
        new_business_id := gen_random_uuid();
        INSERT INTO public.businesses (id, owner_id, name) VALUES (new_business_id, new.id, COALESCE(new.raw_user_meta_data->>'business_name', 'My Business'));
        UPDATE public.profiles SET business_id = new_business_id WHERE id = new.id;
    ELSIF new_role = 'SHOP_WORKER' THEN
        INSERT INTO public.workers (profile_id) VALUES (new.id);
    ELSIF new_role = 'CUSTOMER' THEN
        INSERT INTO public.customers (profile_id, name, email, phone) VALUES (new.id, full_name_val, email_val, phone_val);
    END IF;

    INSERT INTO public.settings (profile_id) VALUES (new.id);
    INSERT INTO public.activity_logs (profile_id, action, details) VALUES (new.id, 'ACCOUNT_CREATED', 'User signed up successfully');
    RETURN new;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER SET search_path = public;

DROP TRIGGER IF EXISTS on_auth_user_created ON auth.users;
CREATE TRIGGER on_auth_user_created AFTER INSERT ON auth.users FOR EACH ROW EXECUTE PROCEDURE public.handle_new_user();

-- MOCK DATA BLOCK
DO $$
DECLARE
  mock_owner_id UUID := '11111111-1111-1111-1111-111111111111';
  mock_business_id UUID := '22222222-2222-2222-2222-222222222222';

  supp0_id UUID := 'b3d74cc5-f026-4493-975f-ca6579d3c776';
  supp1_id UUID := 'bdb1fffa-426d-4cae-a4ce-1a7caed35fe6';
  supp2_id UUID := '2571310b-9376-45b0-b14b-d5f7287cd9fd';
  supp3_id UUID := '99ae32b4-fec3-4f9b-adec-9ee64c3493e3';
  supp4_id UUID := 'a001fd1e-31fc-4362-965e-7154802248c6';
  supp5_id UUID := '98c6ea75-6797-46ea-a5bd-f02246bb2f2d';
  supp6_id UUID := 'b6a51245-7d07-44c6-a630-6ff2975182c1';
  supp7_id UUID := 'f711b3f9-094a-44fd-9c82-743d80b1aafd';
  supp8_id UUID := '5fbe29fb-8099-4471-b6bd-3a18669c571c';
  supp9_id UUID := 'f0c822cd-f249-49b4-91d2-78d49fa97bc2';
  supp10_id UUID := 'ff706a77-0c65-4f7d-a703-0352f8d02dce';
  supp11_id UUID := 'cfc9ac04-9eb1-4872-acfb-00d9ba0966b1';
  supp12_id UUID := '1ff07509-af0b-4dd8-ae84-71ebb980be80';
  supp13_id UUID := '4bdd4e0a-1cb6-4e4a-9002-38c865598c02';
  supp14_id UUID := 'a865b0a8-79ef-4a44-bf4a-4c7af7c83a81';
  supp15_id UUID := 'ce1ea2a7-586a-4085-9518-28edc65d29cf';
  supp16_id UUID := 'b6ff31b4-bb06-45ba-b775-57a792511f41';
  supp17_id UUID := 'bf63917b-c9ee-4789-a590-a22f78689d9a';
  supp18_id UUID := '97f5d6fa-53e8-4bf7-8778-8d488dafee99';
  supp19_id UUID := '1907a364-5595-47b0-a4d6-9935f374ded9';
  cust0_id UUID := 'cd525185-c0d3-45ff-8ac7-414fc7892fe3';
  cust1_id UUID := 'c21a2d1e-dfa5-49f7-990d-6d9ad0b249a9';
  cust2_id UUID := '5cf9e87e-988e-412d-831a-0a912b6642e4';
  cust3_id UUID := '101989ca-f552-4fcf-9f6f-e35b11ae9acc';
  cust4_id UUID := 'df597d73-7099-4672-9996-45c4e02f97e8';
  cust5_id UUID := '8beda9eb-fb60-41b8-9eb2-d6cdcfe2ef55';
  cust6_id UUID := '10a34f9f-6bab-4abd-ab30-2ff33bbc1dc0';
  cust7_id UUID := 'dbd5dc9b-57b9-4906-83ce-074c31edcdf7';
  cust8_id UUID := '7286de2d-259d-45f5-ac0b-b8a16f9d8582';
  cust9_id UUID := '0c3a693d-2a0f-4833-a2f0-2a03b447c6d7';
  cust10_id UUID := 'c373b14e-799f-4a0e-87b3-f54af87e5310';
  cust11_id UUID := 'c74cfcc0-30c6-4048-8f93-b8e678f3955f';
  cust12_id UUID := 'cb446af9-12ce-46ab-9597-e2c4802630e0';
  cust13_id UUID := '27d6f48b-c46c-4112-8e6a-9e42c09fa926';
  cust14_id UUID := '90a4bca5-ddf8-4e47-9413-c436bb50d07a';
  cust15_id UUID := 'd89ddbd5-f0ce-4745-b77e-f19efe86bc3e';
  cust16_id UUID := '127c0098-3334-4ffa-a960-12a945a18652';
  cust17_id UUID := '27edb3b4-b361-4736-a607-dee652469ace';
  cust18_id UUID := 'ddd19d23-dd61-4ad4-92ad-936513539301';
  cust19_id UUID := '0ef1cc7b-4b47-40c8-a3d5-e4aedf769106';
  cust20_id UUID := 'c670ca75-dae0-4473-ad12-c8079232cc39';
  cust21_id UUID := '0886de43-012b-4412-84d1-5dff98820cfb';
  cust22_id UUID := 'a99fbf13-8c0f-45e8-b522-a9a66cda0712';
  cust23_id UUID := '282ca63d-4fdc-4dc1-b8d3-421f613d0810';
  cust24_id UUID := '225273bc-42e9-42a0-bdef-c34bda2a6ce7';
  cust25_id UUID := '4f8859f4-d395-4f4d-9b76-4a8b22086a90';
  cust26_id UUID := '6fc1d16b-4119-4684-9783-fc0f1c527957';
  cust27_id UUID := '70617be3-87c2-4173-b361-49712debd6b9';
  cust28_id UUID := 'afab22b3-8656-4068-b8cf-c4be53ff7837';
  cust29_id UUID := 'd280e42d-5022-4092-b4ae-df3162ac6017';
  cust30_id UUID := '0798b879-a1cf-476b-851a-825d1d69a4a7';
  cust31_id UUID := '15835c58-2064-4bee-bdb7-382d0e6eb250';
  cust32_id UUID := '391d8cb7-572b-4110-818d-4d5945520d20';
  cust33_id UUID := '888dc232-1469-464d-a6cd-9043573203ac';
  cust34_id UUID := '3d69ae65-3fb8-431b-99e6-167338a8518b';
  cust35_id UUID := 'f4d03549-b453-4ef9-bd03-86dd3744ad76';
  cust36_id UUID := '184788bc-2f61-4afd-a293-b617b57585b3';
  cust37_id UUID := 'a6ea6bcc-355c-488f-8bd2-4f8ea32151c5';
  cust38_id UUID := '7386d5c0-c7f0-4ec0-bafd-577c3152462b';
  cust39_id UUID := '286a3fc0-c85b-44d6-8a22-bc8048fb4bf9';
  cust40_id UUID := 'ba4e88f0-ac65-4802-b0be-ceff1a9cfc08';
  cust41_id UUID := '4e64ce1f-63f0-46dc-adbb-efd776a92110';
  cust42_id UUID := '67039aef-2d30-4909-9b24-8d9c434e1eeb';
  cust43_id UUID := 'd7848beb-5145-41e3-8584-a9330164f5c6';
  cust44_id UUID := 'ceb14720-061b-4572-9ecb-5bc205472b89';
  cust45_id UUID := 'aa40809d-aafe-4039-afa0-163a7e0f51d1';
  cust46_id UUID := '01726cc5-6c1b-4b93-8c50-ea6e5f80e413';
  cust47_id UUID := '182eb886-5e88-441a-a38e-45ee5cab4172';
  cust48_id UUID := 'a4468ca9-363a-4837-98e7-a8f3676fb0cf';
  cust49_id UUID := '4a219d8e-46da-4438-b8b0-1c40270e64c0';
BEGIN
  IF NOT EXISTS (SELECT 1 FROM auth.users WHERE id = mock_owner_id) THEN
    INSERT INTO auth.users (id, instance_id, email, encrypted_password, email_confirmed_at, raw_app_meta_data, raw_user_meta_data, created_at, updated_at, role, confirmation_token, email_change, email_change_token_new, recovery_token, aud, is_super_admin) VALUES (mock_owner_id, '00000000-0000-0000-0000-000000000000', 'admin@smartbiz.com', crypt('password123', gen_salt('bf')), now(), '{"provider":"email","providers":["email"]}', '{"full_name":"Admin Owner","role":"BUSINESS_OWNER"}', now(), now(), 'authenticated', '', '', '', '', 'authenticated', false);
    INSERT INTO auth.identities (provider_id, user_id, identity_data, provider, last_sign_in_at, created_at, updated_at, id) VALUES (mock_owner_id::text, mock_owner_id, format('{"sub":"%s","email":"%s"}', mock_owner_id::text, 'admin@smartbiz.com')::jsonb, 'email', now(), now(), now(), gen_random_uuid());
  END IF;
  INSERT INTO profiles (id, full_name, role) VALUES (mock_owner_id, 'Admin Owner', 'BUSINESS_OWNER') ON CONFLICT DO NOTHING;
  INSERT INTO businesses (id, owner_id, name) VALUES (mock_business_id, mock_owner_id, 'SmartBiz Premium Market') ON CONFLICT DO NOTHING;
  UPDATE profiles SET business_id = mock_business_id WHERE id = mock_owner_id;
  INSERT INTO suppliers (id, business_id, name, contact_person, phone, email) VALUES (supp0_id, mock_business_id, 'Supplier 1', 'Contact 0', '9876543000', 'supplier0@example.com');
  INSERT INTO suppliers (id, business_id, name, contact_person, phone, email) VALUES (supp1_id, mock_business_id, 'Supplier 2', 'Contact 1', '9876543001', 'supplier1@example.com');
  INSERT INTO suppliers (id, business_id, name, contact_person, phone, email) VALUES (supp2_id, mock_business_id, 'Supplier 3', 'Contact 2', '9876543002', 'supplier2@example.com');
  INSERT INTO suppliers (id, business_id, name, contact_person, phone, email) VALUES (supp3_id, mock_business_id, 'Supplier 4', 'Contact 3', '9876543003', 'supplier3@example.com');
  INSERT INTO suppliers (id, business_id, name, contact_person, phone, email) VALUES (supp4_id, mock_business_id, 'Supplier 5', 'Contact 4', '9876543004', 'supplier4@example.com');
  INSERT INTO suppliers (id, business_id, name, contact_person, phone, email) VALUES (supp5_id, mock_business_id, 'Supplier 6', 'Contact 5', '9876543005', 'supplier5@example.com');
  INSERT INTO suppliers (id, business_id, name, contact_person, phone, email) VALUES (supp6_id, mock_business_id, 'Supplier 7', 'Contact 6', '9876543006', 'supplier6@example.com');
  INSERT INTO suppliers (id, business_id, name, contact_person, phone, email) VALUES (supp7_id, mock_business_id, 'Supplier 8', 'Contact 7', '9876543007', 'supplier7@example.com');
  INSERT INTO suppliers (id, business_id, name, contact_person, phone, email) VALUES (supp8_id, mock_business_id, 'Supplier 9', 'Contact 8', '9876543008', 'supplier8@example.com');
  INSERT INTO suppliers (id, business_id, name, contact_person, phone, email) VALUES (supp9_id, mock_business_id, 'Supplier 10', 'Contact 9', '9876543009', 'supplier9@example.com');
  INSERT INTO suppliers (id, business_id, name, contact_person, phone, email) VALUES (supp10_id, mock_business_id, 'Supplier 11', 'Contact 10', '9876543010', 'supplier10@example.com');
  INSERT INTO suppliers (id, business_id, name, contact_person, phone, email) VALUES (supp11_id, mock_business_id, 'Supplier 12', 'Contact 11', '9876543011', 'supplier11@example.com');
  INSERT INTO suppliers (id, business_id, name, contact_person, phone, email) VALUES (supp12_id, mock_business_id, 'Supplier 13', 'Contact 12', '9876543012', 'supplier12@example.com');
  INSERT INTO suppliers (id, business_id, name, contact_person, phone, email) VALUES (supp13_id, mock_business_id, 'Supplier 14', 'Contact 13', '9876543013', 'supplier13@example.com');
  INSERT INTO suppliers (id, business_id, name, contact_person, phone, email) VALUES (supp14_id, mock_business_id, 'Supplier 15', 'Contact 14', '9876543014', 'supplier14@example.com');
  INSERT INTO suppliers (id, business_id, name, contact_person, phone, email) VALUES (supp15_id, mock_business_id, 'Supplier 16', 'Contact 15', '9876543015', 'supplier15@example.com');
  INSERT INTO suppliers (id, business_id, name, contact_person, phone, email) VALUES (supp16_id, mock_business_id, 'Supplier 17', 'Contact 16', '9876543016', 'supplier16@example.com');
  INSERT INTO suppliers (id, business_id, name, contact_person, phone, email) VALUES (supp17_id, mock_business_id, 'Supplier 18', 'Contact 17', '9876543017', 'supplier17@example.com');
  INSERT INTO suppliers (id, business_id, name, contact_person, phone, email) VALUES (supp18_id, mock_business_id, 'Supplier 19', 'Contact 18', '9876543018', 'supplier18@example.com');
  INSERT INTO suppliers (id, business_id, name, contact_person, phone, email) VALUES (supp19_id, mock_business_id, 'Supplier 20', 'Contact 19', '9876543019', 'supplier19@example.com');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust0_id, mock_business_id, 'Customer 1', 'cust0@example.com', '9876543000');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust1_id, mock_business_id, 'Customer 2', 'cust1@example.com', '9876543001');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust2_id, mock_business_id, 'Customer 3', 'cust2@example.com', '9876543002');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust3_id, mock_business_id, 'Customer 4', 'cust3@example.com', '9876543003');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust4_id, mock_business_id, 'Customer 5', 'cust4@example.com', '9876543004');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust5_id, mock_business_id, 'Customer 6', 'cust5@example.com', '9876543005');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust6_id, mock_business_id, 'Customer 7', 'cust6@example.com', '9876543006');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust7_id, mock_business_id, 'Customer 8', 'cust7@example.com', '9876543007');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust8_id, mock_business_id, 'Customer 9', 'cust8@example.com', '9876543008');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust9_id, mock_business_id, 'Customer 10', 'cust9@example.com', '9876543009');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust10_id, mock_business_id, 'Customer 11', 'cust10@example.com', '9876543010');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust11_id, mock_business_id, 'Customer 12', 'cust11@example.com', '9876543011');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust12_id, mock_business_id, 'Customer 13', 'cust12@example.com', '9876543012');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust13_id, mock_business_id, 'Customer 14', 'cust13@example.com', '9876543013');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust14_id, mock_business_id, 'Customer 15', 'cust14@example.com', '9876543014');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust15_id, mock_business_id, 'Customer 16', 'cust15@example.com', '9876543015');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust16_id, mock_business_id, 'Customer 17', 'cust16@example.com', '9876543016');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust17_id, mock_business_id, 'Customer 18', 'cust17@example.com', '9876543017');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust18_id, mock_business_id, 'Customer 19', 'cust18@example.com', '9876543018');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust19_id, mock_business_id, 'Customer 20', 'cust19@example.com', '9876543019');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust20_id, mock_business_id, 'Customer 21', 'cust20@example.com', '9876543020');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust21_id, mock_business_id, 'Customer 22', 'cust21@example.com', '9876543021');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust22_id, mock_business_id, 'Customer 23', 'cust22@example.com', '9876543022');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust23_id, mock_business_id, 'Customer 24', 'cust23@example.com', '9876543023');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust24_id, mock_business_id, 'Customer 25', 'cust24@example.com', '9876543024');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust25_id, mock_business_id, 'Customer 26', 'cust25@example.com', '9876543025');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust26_id, mock_business_id, 'Customer 27', 'cust26@example.com', '9876543026');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust27_id, mock_business_id, 'Customer 28', 'cust27@example.com', '9876543027');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust28_id, mock_business_id, 'Customer 29', 'cust28@example.com', '9876543028');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust29_id, mock_business_id, 'Customer 30', 'cust29@example.com', '9876543029');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust30_id, mock_business_id, 'Customer 31', 'cust30@example.com', '9876543030');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust31_id, mock_business_id, 'Customer 32', 'cust31@example.com', '9876543031');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust32_id, mock_business_id, 'Customer 33', 'cust32@example.com', '9876543032');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust33_id, mock_business_id, 'Customer 34', 'cust33@example.com', '9876543033');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust34_id, mock_business_id, 'Customer 35', 'cust34@example.com', '9876543034');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust35_id, mock_business_id, 'Customer 36', 'cust35@example.com', '9876543035');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust36_id, mock_business_id, 'Customer 37', 'cust36@example.com', '9876543036');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust37_id, mock_business_id, 'Customer 38', 'cust37@example.com', '9876543037');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust38_id, mock_business_id, 'Customer 39', 'cust38@example.com', '9876543038');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust39_id, mock_business_id, 'Customer 40', 'cust39@example.com', '9876543039');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust40_id, mock_business_id, 'Customer 41', 'cust40@example.com', '9876543040');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust41_id, mock_business_id, 'Customer 42', 'cust41@example.com', '9876543041');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust42_id, mock_business_id, 'Customer 43', 'cust42@example.com', '9876543042');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust43_id, mock_business_id, 'Customer 44', 'cust43@example.com', '9876543043');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust44_id, mock_business_id, 'Customer 45', 'cust44@example.com', '9876543044');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust45_id, mock_business_id, 'Customer 46', 'cust45@example.com', '9876543045');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust46_id, mock_business_id, 'Customer 47', 'cust46@example.com', '9876543046');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust47_id, mock_business_id, 'Customer 48', 'cust47@example.com', '9876543047');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust48_id, mock_business_id, 'Customer 49', 'cust48@example.com', '9876543048');
  INSERT INTO customers (id, business_id, name, email, phone) VALUES (cust49_id, mock_business_id, 'Customer 50', 'cust49@example.com', '9876543049');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('06967eb9-e865-42aa-90c6-7806c8f2ac78', mock_business_id, supp2_id, '890100000002', 'QR-SB-PROD-000001', 'SB-PROD-000001', 'SKU-000001', 'Mock Product 1', 'Oils', 'General', 'Mother Dairy', 'High quality Mock Product 1 from Mother Dairy', 193.09, 251.02, 5, 'box', '256g', 'N/A', 'XL', 'Aisle 16');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('06967eb9-e865-42aa-90c6-7806c8f2ac78', 79, 15, 200, 'BATCH-2166', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('5819c2bd-4722-4e4b-b7a0-e5b21fe4895c', mock_business_id, supp10_id, '890100000003', 'QR-SB-PROD-000002', 'SB-PROD-000002', 'SKU-000002', 'Mock Product 2', 'Personal Care', 'General', 'Samsung', 'High quality Mock Product 2 from Samsung', 38.9, 50.57, 12, 'box', '69g', 'White', 'N/A', 'Aisle 11');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('5819c2bd-4722-4e4b-b7a0-e5b21fe4895c', 82, 15, 200, 'BATCH-9848', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('54fcf060-0013-447e-af30-4564204d1406', mock_business_id, supp17_id, '890100000004', 'QR-SB-PROD-000003', 'SB-PROD-000003', 'SKU-000003', 'Mock Product 3', 'Electronics', 'General', 'Fortune', 'High quality Mock Product 3 from Fortune', 66.96, 87.05, 0, 'box', '730g', 'N/A', 'S', 'Aisle 12');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('54fcf060-0013-447e-af30-4564204d1406', 69, 15, 200, 'BATCH-5190', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('c997273e-b66d-4b5b-94e0-4690c0e6ddd6', mock_business_id, supp0_id, '890100000005', 'QR-SB-PROD-000004', 'SB-PROD-000004', 'SKU-000004', 'Mock Product 4', 'Baby Care', 'General', 'Britannia', 'High quality Mock Product 4 from Britannia', 453.26, 589.24, 12, 'ltr', '29g', 'Blue', 'L', 'Aisle 15');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('c997273e-b66d-4b5b-94e0-4690c0e6ddd6', 2, 15, 200, 'BATCH-4719', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('f9c1abbe-a3c6-48bb-a776-385e876faf75', mock_business_id, supp6_id, '890100000006', 'QR-SB-PROD-000005', 'SB-PROD-000005', 'SKU-000005', 'Mock Product 5', 'Electronics', 'General', 'Patanjali', 'High quality Mock Product 5 from Patanjali', 85.97, 111.76, 18, 'pcs', '73g', 'White', 'L', 'Aisle 3');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('f9c1abbe-a3c6-48bb-a776-385e876faf75', 64, 15, 200, 'BATCH-4042', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('ac89fec7-0088-4f32-b222-0e65bbaf9108', mock_business_id, supp6_id, '890100000007', 'QR-SB-PROD-000006', 'SB-PROD-000006', 'SKU-000006', 'Mock Product 6', 'Baby Care', 'General', 'P&G', 'High quality Mock Product 6 from P&G', 346.47, 450.41, 28, 'pack', '754g', 'Black', 'N/A', 'Aisle 7');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('ac89fec7-0088-4f32-b222-0e65bbaf9108', 95, 15, 200, 'BATCH-7068', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('4476b8fe-063f-4651-bc06-cd5b2157dc23', mock_business_id, supp3_id, '890100000008', 'QR-SB-PROD-000007', 'SB-PROD-000007', 'SKU-000007', 'Mock Product 7', 'Snacks', 'General', 'Nestle', 'High quality Mock Product 7 from Nestle', 396.96, 516.05, 0, 'pack', '190g', 'White', 'L', 'Aisle 20');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('4476b8fe-063f-4651-bc06-cd5b2157dc23', 142, 15, 200, 'BATCH-2029', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('ab3cfe37-7865-4fef-a6a8-74ddd8cf3521', mock_business_id, supp0_id, '890100000009', 'QR-SB-PROD-000008', 'SB-PROD-000008', 'SKU-000008', 'Mock Product 8', 'Frozen', 'General', 'Dabur', 'High quality Mock Product 8 from Dabur', 150.99, 196.29, 28, 'ltr', '122g', 'N/A', 'XL', 'Aisle 2');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('ab3cfe37-7865-4fef-a6a8-74ddd8cf3521', 60, 15, 200, 'BATCH-5086', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('36df0ae0-aae0-4899-beb0-1120757f252b', mock_business_id, supp3_id, '890100000010', 'QR-SB-PROD-000009', 'SB-PROD-000009', 'SKU-000009', 'Mock Product 9', 'Fruits', 'General', 'Xiaomi', 'High quality Mock Product 9 from Xiaomi', 148.61, 193.19, 5, 'pack', '589g', 'Blue', 'S', 'Aisle 19');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('36df0ae0-aae0-4899-beb0-1120757f252b', 182, 15, 200, 'BATCH-3392', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('b8a95f2e-bc04-4e19-bc91-8ae8200fd944', mock_business_id, supp10_id, '890100000011', 'QR-SB-PROD-000010', 'SB-PROD-000010', 'SKU-000010', 'Mock Product 10', 'Electronics', 'General', 'Dabur', 'High quality Mock Product 10 from Dabur', 24.17, 31.42, 12, 'pcs', '47g', 'Red', 'S', 'Aisle 20');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('b8a95f2e-bc04-4e19-bc91-8ae8200fd944', 43, 15, 200, 'BATCH-5108', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('ea5b06f6-7fce-49d4-9919-603a7baaedc8', mock_business_id, supp5_id, '890100000012', 'QR-SB-PROD-000011', 'SB-PROD-000011', 'SKU-000011', 'Mock Product 11', 'Groceries', 'General', 'Amul', 'High quality Mock Product 11 from Amul', 495.39, 644.01, 5, 'ltr', '389g', 'Green', 'N/A', 'Aisle 2');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('ea5b06f6-7fce-49d4-9919-603a7baaedc8', 133, 15, 200, 'BATCH-2281', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('1f64db64-71ba-4128-a4ce-33cb2dc42206', mock_business_id, supp4_id, '890100000013', 'QR-SB-PROD-000012', 'SB-PROD-000012', 'SKU-000012', 'Mock Product 12', 'Beverages', 'General', 'Apple', 'High quality Mock Product 12 from Apple', 22.11, 28.74, 0, 'box', '615g', 'Red', 'N/A', 'Aisle 2');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('1f64db64-71ba-4128-a4ce-33cb2dc42206', 156, 15, 200, 'BATCH-6796', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('8f438ccc-e582-411d-a05d-b60bd6ec24a0', mock_business_id, supp8_id, '890100000014', 'QR-SB-PROD-000013', 'SB-PROD-000013', 'SKU-000013', 'Mock Product 13', 'Bakery', 'General', 'Dabur', 'High quality Mock Product 13 from Dabur', 152.72, 198.54, 18, 'pack', '81g', 'N/A', 'XL', 'Aisle 18');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('8f438ccc-e582-411d-a05d-b60bd6ec24a0', 189, 15, 200, 'BATCH-5442', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('bcdb8e30-cead-42a3-ba85-870e5eba7a32', mock_business_id, supp15_id, '890100000015', 'QR-SB-PROD-000014', 'SB-PROD-000014', 'SKU-000014', 'Mock Product 14', 'Snacks', 'General', 'Aashirvaad', 'High quality Mock Product 14 from Aashirvaad', 29.79, 38.73, 18, 'pcs', '841g', 'Blue', 'XL', 'Aisle 4');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('bcdb8e30-cead-42a3-ba85-870e5eba7a32', 192, 15, 200, 'BATCH-3127', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('2c7d13ca-a336-4623-9875-da87483ecd0e', mock_business_id, supp14_id, '890100000016', 'QR-SB-PROD-000015', 'SB-PROD-000015', 'SKU-000015', 'Mock Product 15', 'Bakery', 'General', 'Samsung', 'High quality Mock Product 15 from Samsung', 149.01, 193.71, 28, 'kg', '983g', 'N/A', 'N/A', 'Aisle 14');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('2c7d13ca-a336-4623-9875-da87483ecd0e', 172, 15, 200, 'BATCH-4577', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('27455626-75c2-4e62-b035-7506954416e8', mock_business_id, supp17_id, '890100000017', 'QR-SB-PROD-000016', 'SB-PROD-000016', 'SKU-000016', 'Mock Product 16', 'Bakery', 'General', 'Samsung', 'High quality Mock Product 16 from Samsung', 398.79, 518.43, 12, 'pcs', '241g', 'N/A', 'XL', 'Aisle 9');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('27455626-75c2-4e62-b035-7506954416e8', 76, 15, 200, 'BATCH-1474', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('260a5566-49d4-4797-81a0-4de19d3f0f11', mock_business_id, supp19_id, '890100000018', 'QR-SB-PROD-000017', 'SB-PROD-000017', 'SKU-000017', 'Mock Product 17', 'Frozen', 'General', 'Xiaomi', 'High quality Mock Product 17 from Xiaomi', 117.58, 152.85, 18, 'pack', '196g', 'N/A', 'L', 'Aisle 11');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('260a5566-49d4-4797-81a0-4de19d3f0f11', 70, 15, 200, 'BATCH-4465', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('d65e6c76-4ae0-4f5e-aa5e-d5c95fd56393', mock_business_id, supp5_id, '890100000019', 'QR-SB-PROD-000018', 'SB-PROD-000018', 'SKU-000018', 'Mock Product 18', 'Frozen', 'General', 'HUL', 'High quality Mock Product 18 from HUL', 90.42, 117.55, 0, 'pack', '246g', 'Black', 'N/A', 'Aisle 8');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('d65e6c76-4ae0-4f5e-aa5e-d5c95fd56393', 77, 15, 200, 'BATCH-7456', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('83198129-d7b5-4752-96df-05d32087e151', mock_business_id, supp8_id, '890100000020', 'QR-SB-PROD-000019', 'SB-PROD-000019', 'SKU-000019', 'Mock Product 19', 'Health', 'General', 'Samsung', 'High quality Mock Product 19 from Samsung', 328.55, 427.12, 28, 'box', '623g', 'Black', 'M', 'Aisle 11');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('83198129-d7b5-4752-96df-05d32087e151', 107, 15, 200, 'BATCH-7793', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('ff33410a-a48a-487d-863d-d639a61afe12', mock_business_id, supp7_id, '890100000021', 'QR-SB-PROD-000020', 'SB-PROD-000020', 'SKU-000020', 'Mock Product 20', 'Vegetables', 'General', 'P&G', 'High quality Mock Product 20 from P&G', 12.58, 16.35, 12, 'ltr', '124g', 'Green', 'N/A', 'Aisle 10');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('ff33410a-a48a-487d-863d-d639a61afe12', 144, 15, 200, 'BATCH-4416', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('ab4d2d32-cd00-4926-946f-d208463ccf5d', mock_business_id, supp10_id, '890100000022', 'QR-SB-PROD-000021', 'SB-PROD-000021', 'SKU-000021', 'Mock Product 21', 'Baby Care', 'General', 'LG', 'High quality Mock Product 21 from LG', 218.6, 284.18, 5, 'pack', '358g', 'Black', 'M', 'Aisle 10');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('ab4d2d32-cd00-4926-946f-d208463ccf5d', 26, 15, 200, 'BATCH-7319', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('5f5542b0-2e2b-4529-bca3-0b5b96bcd3d5', mock_business_id, supp12_id, '890100000023', 'QR-SB-PROD-000022', 'SB-PROD-000022', 'SKU-000022', 'Mock Product 22', 'Health', 'General', 'Mother Dairy', 'High quality Mock Product 22 from Mother Dairy', 59.09, 76.82, 28, 'kg', '51g', 'Black', 'L', 'Aisle 5');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('5f5542b0-2e2b-4529-bca3-0b5b96bcd3d5', 158, 15, 200, 'BATCH-3742', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('1f9579af-9353-4e8a-9585-bd25d8ac9b33', mock_business_id, supp3_id, '890100000024', 'QR-SB-PROD-000023', 'SB-PROD-000023', 'SKU-000023', 'Mock Product 23', 'Fruits', 'General', 'Tata', 'High quality Mock Product 23 from Tata', 467.59, 607.87, 12, 'pack', '403g', 'Red', 'M', 'Aisle 15');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('1f9579af-9353-4e8a-9585-bd25d8ac9b33', 101, 15, 200, 'BATCH-2997', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('b4565c66-8bdb-499c-ad96-f48547e9f4dd', mock_business_id, supp5_id, '890100000025', 'QR-SB-PROD-000024', 'SB-PROD-000024', 'SKU-000024', 'Mock Product 24', 'Groceries', 'General', 'Britannia', 'High quality Mock Product 24 from Britannia', 251.99, 327.59, 12, 'pack', '53g', 'Black', 'S', 'Aisle 7');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('b4565c66-8bdb-499c-ad96-f48547e9f4dd', 54, 15, 200, 'BATCH-8035', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('760d91cf-3bf1-4724-8399-f1d7013eeec6', mock_business_id, supp6_id, '890100000026', 'QR-SB-PROD-000025', 'SB-PROD-000025', 'SKU-000025', 'Mock Product 25', 'Frozen', 'General', 'Aashirvaad', 'High quality Mock Product 25 from Aashirvaad', 350.22, 455.29, 18, 'kg', '492g', 'N/A', 'N/A', 'Aisle 12');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('760d91cf-3bf1-4724-8399-f1d7013eeec6', 154, 15, 200, 'BATCH-2428', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('8024d363-cec0-406a-9427-fd0633cf25e9', mock_business_id, supp15_id, '890100000027', 'QR-SB-PROD-000026', 'SB-PROD-000026', 'SKU-000026', 'Mock Product 26', 'Fruits', 'General', 'Parle', 'High quality Mock Product 26 from Parle', 479.46, 623.3, 12, 'pack', '215g', 'White', 'S', 'Aisle 8');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('8024d363-cec0-406a-9427-fd0633cf25e9', 52, 15, 200, 'BATCH-8547', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('89c87f32-66e6-4a99-b3fa-89dedc46f571', mock_business_id, supp1_id, '890100000028', 'QR-SB-PROD-000027', 'SB-PROD-000027', 'SKU-000027', 'Mock Product 27', 'Health', 'General', 'Parle', 'High quality Mock Product 27 from Parle', 124.19, 161.45, 0, 'kg', '347g', 'Black', 'S', 'Aisle 16');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('89c87f32-66e6-4a99-b3fa-89dedc46f571', 139, 15, 200, 'BATCH-2735', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('2881cea7-7986-4030-b8dd-dda594eb4780', mock_business_id, supp13_id, '890100000029', 'QR-SB-PROD-000028', 'SB-PROD-000028', 'SKU-000028', 'Mock Product 28', 'Fruits', 'General', 'Sony', 'High quality Mock Product 28 from Sony', 208.31, 270.8, 12, 'box', '544g', 'Red', 'XL', 'Aisle 1');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('2881cea7-7986-4030-b8dd-dda594eb4780', 33, 15, 200, 'BATCH-7934', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('e4469deb-b0e8-4530-a8f1-d7e5d41fabb1', mock_business_id, supp2_id, '890100000030', 'QR-SB-PROD-000029', 'SB-PROD-000029', 'SKU-000029', 'Mock Product 29', 'Frozen', 'General', 'Godrej', 'High quality Mock Product 29 from Godrej', 347.92, 452.3, 12, 'pack', '289g', 'Green', 'M', 'Aisle 3');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('e4469deb-b0e8-4530-a8f1-d7e5d41fabb1', 63, 15, 200, 'BATCH-6358', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('a822996d-3d99-40f5-81d8-66a3a6fa4e53', mock_business_id, supp19_id, '890100000031', 'QR-SB-PROD-000030', 'SB-PROD-000030', 'SKU-000030', 'Mock Product 30', 'Oils', 'General', 'Fortune', 'High quality Mock Product 30 from Fortune', 77.41, 100.63, 12, 'pcs', '645g', 'Blue', 'XL', 'Aisle 14');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('a822996d-3d99-40f5-81d8-66a3a6fa4e53', 148, 15, 200, 'BATCH-5807', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('97cb7e58-de93-48c1-bfc5-b4c640aadf56', mock_business_id, supp18_id, '890100000032', 'QR-SB-PROD-000031', 'SB-PROD-000031', 'SKU-000031', 'Mock Product 31', 'Fruits', 'General', 'Parle', 'High quality Mock Product 31 from Parle', 397.98, 517.37, 28, 'kg', '151g', 'Red', 'M', 'Aisle 14');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('97cb7e58-de93-48c1-bfc5-b4c640aadf56', 124, 15, 200, 'BATCH-8596', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('4230abce-dfc7-4f19-be1c-e8a8b3455fec', mock_business_id, supp6_id, '890100000033', 'QR-SB-PROD-000032', 'SB-PROD-000032', 'SKU-000032', 'Mock Product 32', 'Electronics', 'General', 'Mother Dairy', 'High quality Mock Product 32 from Mother Dairy', 411.14, 534.48, 5, 'kg', '433g', 'Black', 'S', 'Aisle 5');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('4230abce-dfc7-4f19-be1c-e8a8b3455fec', 33, 15, 200, 'BATCH-7457', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('c539a2ed-9916-49cf-9d46-a8aa2f197930', mock_business_id, supp6_id, '890100000034', 'QR-SB-PROD-000033', 'SB-PROD-000033', 'SKU-000033', 'Mock Product 33', 'Cleaning', 'General', 'Aashirvaad', 'High quality Mock Product 33 from Aashirvaad', 323.29, 420.28, 12, 'pcs', '155g', 'Black', 'M', 'Aisle 19');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('c539a2ed-9916-49cf-9d46-a8aa2f197930', 91, 15, 200, 'BATCH-1435', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('69380f63-59ca-4649-9f5e-9450def59c5d', mock_business_id, supp15_id, '890100000035', 'QR-SB-PROD-000034', 'SB-PROD-000034', 'SKU-000034', 'Mock Product 34', 'Bakery', 'General', 'Sony', 'High quality Mock Product 34 from Sony', 61.38, 79.79, 5, 'pcs', '357g', 'White', 'S', 'Aisle 18');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('69380f63-59ca-4649-9f5e-9450def59c5d', 82, 15, 200, 'BATCH-6303', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('71e2ca09-1e18-454f-842d-4ea810e16279', mock_business_id, supp0_id, '890100000036', 'QR-SB-PROD-000035', 'SB-PROD-000035', 'SKU-000035', 'Mock Product 35', 'Personal Care', 'General', 'Samsung', 'High quality Mock Product 35 from Samsung', 46.78, 60.81, 28, 'ltr', '665g', 'White', 'L', 'Aisle 16');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('71e2ca09-1e18-454f-842d-4ea810e16279', 98, 15, 200, 'BATCH-9408', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('41a891ef-c6c3-4417-afe6-d0318f3ac72b', mock_business_id, supp1_id, '890100000037', 'QR-SB-PROD-000036', 'SB-PROD-000036', 'SKU-000036', 'Mock Product 36', 'Health', 'General', 'Amul', 'High quality Mock Product 36 from Amul', 241.4, 313.82, 0, 'pack', '823g', 'Black', 'S', 'Aisle 16');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('41a891ef-c6c3-4417-afe6-d0318f3ac72b', 164, 15, 200, 'BATCH-1161', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('95ef1301-e23b-47f8-b188-c49d3df4eed6', mock_business_id, supp1_id, '890100000038', 'QR-SB-PROD-000037', 'SB-PROD-000037', 'SKU-000037', 'Mock Product 37', 'Oils', 'General', 'Godrej', 'High quality Mock Product 37 from Godrej', 63.48, 82.52, 28, 'pack', '615g', 'Black', 'N/A', 'Aisle 3');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('95ef1301-e23b-47f8-b188-c49d3df4eed6', 82, 15, 200, 'BATCH-8636', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('62669bd4-5f6f-4a78-87a1-ae59ea51c6c8', mock_business_id, supp0_id, '890100000039', 'QR-SB-PROD-000038', 'SB-PROD-000038', 'SKU-000038', 'Mock Product 38', 'Bakery', 'General', 'P&G', 'High quality Mock Product 38 from P&G', 145.71, 189.42, 12, 'kg', '952g', 'Blue', 'M', 'Aisle 7');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('62669bd4-5f6f-4a78-87a1-ae59ea51c6c8', 193, 15, 200, 'BATCH-3396', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('e1c1bec0-01ba-48b4-8127-aa1b277ca88b', mock_business_id, supp0_id, '890100000040', 'QR-SB-PROD-000039', 'SB-PROD-000039', 'SKU-000039', 'Mock Product 39', 'Bakery', 'General', 'Sony', 'High quality Mock Product 39 from Sony', 421.83, 548.38, 28, 'pack', '712g', 'Black', 'M', 'Aisle 13');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('e1c1bec0-01ba-48b4-8127-aa1b277ca88b', 149, 15, 200, 'BATCH-5722', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('61fa0689-4144-4e07-8b71-502bad54ede3', mock_business_id, supp0_id, '890100000041', 'QR-SB-PROD-000040', 'SB-PROD-000040', 'SKU-000040', 'Mock Product 40', 'Cleaning', 'General', 'Sony', 'High quality Mock Product 40 from Sony', 112.97, 146.86, 5, 'pcs', '184g', 'Red', 'XL', 'Aisle 19');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('61fa0689-4144-4e07-8b71-502bad54ede3', 36, 15, 200, 'BATCH-7281', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('6682769c-d523-43fa-ab9f-50efd56783c8', mock_business_id, supp8_id, '890100000042', 'QR-SB-PROD-000041', 'SB-PROD-000041', 'SKU-000041', 'Mock Product 41', 'Personal Care', 'General', 'Godrej', 'High quality Mock Product 41 from Godrej', 412.52, 536.28, 28, 'kg', '336g', 'White', 'M', 'Aisle 9');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('6682769c-d523-43fa-ab9f-50efd56783c8', 27, 15, 200, 'BATCH-6386', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('af22930b-689a-445a-928f-962a877d0a33', mock_business_id, supp13_id, '890100000043', 'QR-SB-PROD-000042', 'SB-PROD-000042', 'SKU-000042', 'Mock Product 42', 'Beverages', 'General', 'ITC', 'High quality Mock Product 42 from ITC', 184.28, 239.56, 28, 'pcs', '749g', 'Blue', 'M', 'Aisle 6');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('af22930b-689a-445a-928f-962a877d0a33', 186, 15, 200, 'BATCH-1585', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('76f3deca-41db-4893-8be5-0c4a0f31eb92', mock_business_id, supp10_id, '890100000044', 'QR-SB-PROD-000043', 'SB-PROD-000043', 'SKU-000043', 'Mock Product 43', 'Meat', 'General', 'Haldiram''s', 'High quality Mock Product 43 from Haldiram''s', 366.69, 476.7, 12, 'ltr', '245g', 'Green', 'XL', 'Aisle 7');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('76f3deca-41db-4893-8be5-0c4a0f31eb92', 65, 15, 200, 'BATCH-4613', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('57863c89-4277-40b3-9ebd-bae87e50caa1', mock_business_id, supp12_id, '890100000045', 'QR-SB-PROD-000044', 'SB-PROD-000044', 'SKU-000044', 'Mock Product 44', 'Beverages', 'General', 'Apple', 'High quality Mock Product 44 from Apple', 22.16, 28.81, 0, 'kg', '311g', 'Blue', 'XL', 'Aisle 4');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('57863c89-4277-40b3-9ebd-bae87e50caa1', 67, 15, 200, 'BATCH-4811', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('625e20f3-3bc3-4559-867e-88f2185f9428', mock_business_id, supp1_id, '890100000046', 'QR-SB-PROD-000045', 'SB-PROD-000045', 'SKU-000045', 'Mock Product 45', 'Health', 'General', 'Parle', 'High quality Mock Product 45 from Parle', 429.86, 558.82, 0, 'box', '596g', 'Black', 'XL', 'Aisle 15');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('625e20f3-3bc3-4559-867e-88f2185f9428', 176, 15, 200, 'BATCH-6527', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('0f4570fe-e910-48fe-995d-d1f61d485320', mock_business_id, supp8_id, '890100000047', 'QR-SB-PROD-000046', 'SB-PROD-000046', 'SKU-000046', 'Mock Product 46', 'Electronics', 'General', 'Godrej', 'High quality Mock Product 46 from Godrej', 195.71, 254.42, 18, 'pack', '432g', 'Red', 'N/A', 'Aisle 8');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('0f4570fe-e910-48fe-995d-d1f61d485320', 38, 15, 200, 'BATCH-7695', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('4b8be89a-1567-41fb-97af-8b6dd59063f2', mock_business_id, supp7_id, '890100000048', 'QR-SB-PROD-000047', 'SB-PROD-000047', 'SKU-000047', 'Mock Product 47', 'Health', 'General', 'Tata', 'High quality Mock Product 47 from Tata', 131.14, 170.48, 18, 'pack', '521g', 'Black', 'S', 'Aisle 10');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('4b8be89a-1567-41fb-97af-8b6dd59063f2', 17, 15, 200, 'BATCH-1304', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('61a55c07-e189-49a3-8c17-a1a2d3b41ed4', mock_business_id, supp11_id, '890100000049', 'QR-SB-PROD-000048', 'SB-PROD-000048', 'SKU-000048', 'Mock Product 48', 'Packaged Food', 'General', 'Godrej', 'High quality Mock Product 48 from Godrej', 335.47, 436.11, 18, 'pcs', '728g', 'Green', 'XL', 'Aisle 1');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('61a55c07-e189-49a3-8c17-a1a2d3b41ed4', 34, 15, 200, 'BATCH-6940', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('c833e04b-53a3-47a7-9d08-499b1b6f5dd8', mock_business_id, supp13_id, '890100000050', 'QR-SB-PROD-000049', 'SB-PROD-000049', 'SKU-000049', 'Mock Product 49', 'Health', 'General', 'Britannia', 'High quality Mock Product 49 from Britannia', 200.93, 261.21, 12, 'box', '776g', 'Red', 'N/A', 'Aisle 11');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('c833e04b-53a3-47a7-9d08-499b1b6f5dd8', 7, 15, 200, 'BATCH-1436', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('fa8d79ad-4a47-4c6a-9dbe-f137b99665fc', mock_business_id, supp9_id, '890100000051', 'QR-SB-PROD-000050', 'SB-PROD-000050', 'SKU-000050', 'Mock Product 50', 'Fruits', 'General', 'LG', 'High quality Mock Product 50 from LG', 280.92, 365.2, 5, 'ltr', '301g', 'N/A', 'N/A', 'Aisle 15');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('fa8d79ad-4a47-4c6a-9dbe-f137b99665fc', 88, 15, 200, 'BATCH-1932', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('938bbf9c-bfd8-4c8d-95e5-7b67642b6391', mock_business_id, supp5_id, '890100000052', 'QR-SB-PROD-000051', 'SB-PROD-000051', 'SKU-000051', 'Mock Product 51', 'Personal Care', 'General', 'Xiaomi', 'High quality Mock Product 51 from Xiaomi', 137.5, 178.75, 18, 'box', '84g', 'Blue', 'M', 'Aisle 20');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('938bbf9c-bfd8-4c8d-95e5-7b67642b6391', 19, 15, 200, 'BATCH-1841', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('2366c115-8ea0-4981-94eb-b7f07d182f18', mock_business_id, supp14_id, '890100000053', 'QR-SB-PROD-000052', 'SB-PROD-000052', 'SKU-000052', 'Mock Product 52', 'Stationery', 'General', 'Sony', 'High quality Mock Product 52 from Sony', 143.13, 186.07, 18, 'box', '918g', 'Blue', 'S', 'Aisle 16');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('2366c115-8ea0-4981-94eb-b7f07d182f18', 27, 15, 200, 'BATCH-5479', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('448b8d31-09c8-46de-b83f-21b4c862981a', mock_business_id, supp11_id, '890100000054', 'QR-SB-PROD-000053', 'SB-PROD-000053', 'SKU-000053', 'Mock Product 53', 'Groceries', 'General', 'Xiaomi', 'High quality Mock Product 53 from Xiaomi', 398.63, 518.22, 0, 'box', '434g', 'White', 'S', 'Aisle 16');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('448b8d31-09c8-46de-b83f-21b4c862981a', 14, 15, 200, 'BATCH-4397', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('6d7f0d48-fc48-4351-9526-3e81705ec24e', mock_business_id, supp6_id, '890100000055', 'QR-SB-PROD-000054', 'SB-PROD-000054', 'SKU-000054', 'Mock Product 54', 'Packaged Food', 'General', 'P&G', 'High quality Mock Product 54 from P&G', 267.69, 348.0, 5, 'kg', '673g', 'Black', 'L', 'Aisle 12');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('6d7f0d48-fc48-4351-9526-3e81705ec24e', 185, 15, 200, 'BATCH-4090', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('8845a5a1-35ca-4668-af75-6d14154f2b1d', mock_business_id, supp8_id, '890100000056', 'QR-SB-PROD-000055', 'SB-PROD-000055', 'SKU-000055', 'Mock Product 55', 'Household', 'General', 'Dabur', 'High quality Mock Product 55 from Dabur', 448.56, 583.13, 28, 'pack', '588g', 'N/A', 'L', 'Aisle 13');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('8845a5a1-35ca-4668-af75-6d14154f2b1d', 138, 15, 200, 'BATCH-8737', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('3553ac7e-6ee6-4aff-8d49-9ad2d1c51bcf', mock_business_id, supp11_id, '890100000057', 'QR-SB-PROD-000056', 'SB-PROD-000056', 'SKU-000056', 'Mock Product 56', 'Pet Care', 'General', 'ITC', 'High quality Mock Product 56 from ITC', 486.84, 632.89, 18, 'pack', '536g', 'Green', 'M', 'Aisle 18');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('3553ac7e-6ee6-4aff-8d49-9ad2d1c51bcf', 59, 15, 200, 'BATCH-5161', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('cf0e7aca-f66a-4b90-b93c-dd618d983e29', mock_business_id, supp5_id, '890100000058', 'QR-SB-PROD-000057', 'SB-PROD-000057', 'SKU-000057', 'Mock Product 57', 'Oils', 'General', 'Samsung', 'High quality Mock Product 57 from Samsung', 248.54, 323.1, 28, 'pack', '570g', 'N/A', 'N/A', 'Aisle 9');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('cf0e7aca-f66a-4b90-b93c-dd618d983e29', 40, 15, 200, 'BATCH-4480', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('dfae42f1-6242-4327-9722-0e939c68120a', mock_business_id, supp4_id, '890100000059', 'QR-SB-PROD-000058', 'SB-PROD-000058', 'SKU-000058', 'Mock Product 58', 'Snacks', 'General', 'Sony', 'High quality Mock Product 58 from Sony', 430.36, 559.47, 28, 'pack', '436g', 'Red', 'L', 'Aisle 9');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('dfae42f1-6242-4327-9722-0e939c68120a', 33, 15, 200, 'BATCH-7002', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('4d0425f6-e47f-4889-84ff-39ccc91be7a5', mock_business_id, supp14_id, '890100000060', 'QR-SB-PROD-000059', 'SB-PROD-000059', 'SKU-000059', 'Mock Product 59', 'Frozen', 'General', 'Aashirvaad', 'High quality Mock Product 59 from Aashirvaad', 260.22, 338.29, 0, 'pcs', '593g', 'White', 'XL', 'Aisle 11');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('4d0425f6-e47f-4889-84ff-39ccc91be7a5', 85, 15, 200, 'BATCH-3950', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('52c1cf95-6202-4237-ade4-7aa0fcac57cf', mock_business_id, supp3_id, '890100000061', 'QR-SB-PROD-000060', 'SB-PROD-000060', 'SKU-000060', 'Mock Product 60', 'Dairy', 'General', 'Samsung', 'High quality Mock Product 60 from Samsung', 157.8, 205.14, 0, 'box', '639g', 'Red', 'N/A', 'Aisle 1');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('52c1cf95-6202-4237-ade4-7aa0fcac57cf', 200, 15, 200, 'BATCH-4409', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('ab6078c7-a626-4ed1-ab9a-bedf8d2c5774', mock_business_id, supp5_id, '890100000062', 'QR-SB-PROD-000061', 'SB-PROD-000061', 'SKU-000061', 'Mock Product 61', 'Frozen', 'General', 'Samsung', 'High quality Mock Product 61 from Samsung', 475.04, 617.55, 28, 'pack', '91g', 'Blue', 'M', 'Aisle 7');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('ab6078c7-a626-4ed1-ab9a-bedf8d2c5774', 100, 15, 200, 'BATCH-3926', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('26153e9a-97a0-4f6d-abf6-438a63febc04', mock_business_id, supp19_id, '890100000063', 'QR-SB-PROD-000062', 'SB-PROD-000062', 'SKU-000062', 'Mock Product 62', 'Frozen', 'General', 'ITC', 'High quality Mock Product 62 from ITC', 49.91, 64.88, 12, 'pcs', '536g', 'Blue', 'M', 'Aisle 2');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('26153e9a-97a0-4f6d-abf6-438a63febc04', 155, 15, 200, 'BATCH-8200', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('ab1d43ee-0fd1-4708-8fdb-a68d977d9259', mock_business_id, supp17_id, '890100000064', 'QR-SB-PROD-000063', 'SB-PROD-000063', 'SKU-000063', 'Mock Product 63', 'Cleaning', 'General', 'Haldiram''s', 'High quality Mock Product 63 from Haldiram''s', 318.15, 413.59, 0, 'box', '332g', 'Blue', 'M', 'Aisle 11');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('ab1d43ee-0fd1-4708-8fdb-a68d977d9259', 117, 15, 200, 'BATCH-6120', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('b12ba580-9d23-4130-b0cf-6bfc7187a808', mock_business_id, supp8_id, '890100000065', 'QR-SB-PROD-000064', 'SB-PROD-000064', 'SKU-000064', 'Mock Product 64', 'Fruits', 'General', 'Patanjali', 'High quality Mock Product 64 from Patanjali', 43.25, 56.23, 0, 'box', '733g', 'Green', 'M', 'Aisle 3');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('b12ba580-9d23-4130-b0cf-6bfc7187a808', 120, 15, 200, 'BATCH-7109', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('d91c7da1-9c8a-4b12-aa77-a108dd7855d7', mock_business_id, supp13_id, '890100000066', 'QR-SB-PROD-000065', 'SB-PROD-000065', 'SKU-000065', 'Mock Product 65', 'Beverages', 'General', 'Godrej', 'High quality Mock Product 65 from Godrej', 318.32, 413.82, 18, 'ltr', '614g', 'Red', 'XL', 'Aisle 6');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('d91c7da1-9c8a-4b12-aa77-a108dd7855d7', 189, 15, 200, 'BATCH-9792', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('1af0a8cb-2d4b-467e-b6ae-773c074e6f51', mock_business_id, supp19_id, '890100000067', 'QR-SB-PROD-000066', 'SB-PROD-000066', 'SKU-000066', 'Mock Product 66', 'Packaged Food', 'General', 'Aashirvaad', 'High quality Mock Product 66 from Aashirvaad', 321.92, 418.5, 12, 'pcs', '303g', 'Green', 'L', 'Aisle 6');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('1af0a8cb-2d4b-467e-b6ae-773c074e6f51', 52, 15, 200, 'BATCH-6421', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('55d0c713-e5ff-46b3-bc81-886d99054a4c', mock_business_id, supp6_id, '890100000068', 'QR-SB-PROD-000067', 'SB-PROD-000067', 'SKU-000067', 'Mock Product 67', 'Bakery', 'General', 'Godrej', 'High quality Mock Product 67 from Godrej', 275.9, 358.67, 28, 'ltr', '534g', 'N/A', 'N/A', 'Aisle 16');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('55d0c713-e5ff-46b3-bc81-886d99054a4c', 198, 15, 200, 'BATCH-6613', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('ff2f74e8-f1a3-4c7a-bdd3-725ca3debba5', mock_business_id, supp2_id, '890100000069', 'QR-SB-PROD-000068', 'SB-PROD-000068', 'SKU-000068', 'Mock Product 68', 'Bakery', 'General', 'ITC', 'High quality Mock Product 68 from ITC', 165.02, 214.53, 12, 'pcs', '670g', 'Blue', 'XL', 'Aisle 5');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('ff2f74e8-f1a3-4c7a-bdd3-725ca3debba5', 22, 15, 200, 'BATCH-7713', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('9b4e1bee-b4b0-4ecb-ba14-d40e03246f27', mock_business_id, supp0_id, '890100000070', 'QR-SB-PROD-000069', 'SB-PROD-000069', 'SKU-000069', 'Mock Product 69', 'Electronics', 'General', 'Samsung', 'High quality Mock Product 69 from Samsung', 203.57, 264.64, 28, 'pack', '666g', 'White', 'N/A', 'Aisle 7');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('9b4e1bee-b4b0-4ecb-ba14-d40e03246f27', 11, 15, 200, 'BATCH-9775', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('603ea80e-ff73-4a07-9a23-bd3c3fd91475', mock_business_id, supp10_id, '890100000071', 'QR-SB-PROD-000070', 'SB-PROD-000070', 'SKU-000070', 'Mock Product 70', 'Household', 'General', 'Britannia', 'High quality Mock Product 70 from Britannia', 316.63, 411.62, 28, 'ltr', '468g', 'N/A', 'L', 'Aisle 9');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('603ea80e-ff73-4a07-9a23-bd3c3fd91475', 75, 15, 200, 'BATCH-2019', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('c5c53e2b-8de7-4b68-aa8f-a1087f4584da', mock_business_id, supp19_id, '890100000072', 'QR-SB-PROD-000071', 'SB-PROD-000071', 'SKU-000071', 'Mock Product 71', 'Spices', 'General', 'ITC', 'High quality Mock Product 71 from ITC', 466.84, 606.89, 0, 'box', '989g', 'Blue', 'XL', 'Aisle 12');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('c5c53e2b-8de7-4b68-aa8f-a1087f4584da', 119, 15, 200, 'BATCH-6990', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('7e34eff0-30b1-43e0-87cd-7bb4027a11a1', mock_business_id, supp4_id, '890100000073', 'QR-SB-PROD-000072', 'SB-PROD-000072', 'SKU-000072', 'Mock Product 72', 'Health', 'General', 'Patanjali', 'High quality Mock Product 72 from Patanjali', 351.5, 456.95, 5, 'kg', '326g', 'White', 'XL', 'Aisle 5');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('7e34eff0-30b1-43e0-87cd-7bb4027a11a1', 98, 15, 200, 'BATCH-9446', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('fdd44c68-da73-4c34-8ec7-c25195e5a40a', mock_business_id, supp1_id, '890100000074', 'QR-SB-PROD-000073', 'SB-PROD-000073', 'SKU-000073', 'Mock Product 73', 'Baby Care', 'General', 'Godrej', 'High quality Mock Product 73 from Godrej', 168.28, 218.76, 18, 'box', '362g', 'Blue', 'N/A', 'Aisle 12');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('fdd44c68-da73-4c34-8ec7-c25195e5a40a', 127, 15, 200, 'BATCH-1195', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('88bb6334-53cc-4dbb-8a43-5845969e6e14', mock_business_id, supp6_id, '890100000075', 'QR-SB-PROD-000074', 'SB-PROD-000074', 'SKU-000074', 'Mock Product 74', 'Bakery', 'General', 'ITC', 'High quality Mock Product 74 from ITC', 314.47, 408.81, 12, 'pcs', '633g', 'Green', 'S', 'Aisle 6');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('88bb6334-53cc-4dbb-8a43-5845969e6e14', 172, 15, 200, 'BATCH-5968', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('91689139-2bdf-4d8f-bd3d-ee028f6ec27e', mock_business_id, supp2_id, '890100000076', 'QR-SB-PROD-000075', 'SB-PROD-000075', 'SKU-000075', 'Mock Product 75', 'Bakery', 'General', 'Mother Dairy', 'High quality Mock Product 75 from Mother Dairy', 108.49, 141.04, 28, 'ltr', '189g', 'Black', 'S', 'Aisle 5');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('91689139-2bdf-4d8f-bd3d-ee028f6ec27e', 162, 15, 200, 'BATCH-7663', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('e0553614-45f8-4851-9b50-3de178303ea1', mock_business_id, supp11_id, '890100000077', 'QR-SB-PROD-000076', 'SB-PROD-000076', 'SKU-000076', 'Mock Product 76', 'Groceries', 'General', 'Tata', 'High quality Mock Product 76 from Tata', 324.98, 422.47, 18, 'kg', '764g', 'Black', 'S', 'Aisle 10');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('e0553614-45f8-4851-9b50-3de178303ea1', 196, 15, 200, 'BATCH-2232', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('7ec48d78-8f25-4860-aa56-4a8b5ef0dc07', mock_business_id, supp12_id, '890100000078', 'QR-SB-PROD-000077', 'SB-PROD-000077', 'SKU-000077', 'Mock Product 77', 'Household', 'General', 'HUL', 'High quality Mock Product 77 from HUL', 184.6, 239.98, 0, 'box', '704g', 'Green', 'N/A', 'Aisle 9');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('7ec48d78-8f25-4860-aa56-4a8b5ef0dc07', 55, 15, 200, 'BATCH-9132', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('aab628f6-9267-4a89-a870-e8eea3de3ea9', mock_business_id, supp18_id, '890100000079', 'QR-SB-PROD-000078', 'SB-PROD-000078', 'SKU-000078', 'Mock Product 78', 'Oils', 'General', 'Tata', 'High quality Mock Product 78 from Tata', 211.58, 275.05, 18, 'kg', '688g', 'Black', 'S', 'Aisle 20');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('aab628f6-9267-4a89-a870-e8eea3de3ea9', 174, 15, 200, 'BATCH-8731', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('7c04c4d4-0004-479b-ad10-6ef09d428beb', mock_business_id, supp13_id, '890100000080', 'QR-SB-PROD-000079', 'SB-PROD-000079', 'SKU-000079', 'Mock Product 79', 'Meat', 'General', 'Mother Dairy', 'High quality Mock Product 79 from Mother Dairy', 164.6, 213.98, 12, 'ltr', '301g', 'N/A', 'N/A', 'Aisle 11');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('7c04c4d4-0004-479b-ad10-6ef09d428beb', 122, 15, 200, 'BATCH-1698', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('308b1921-9559-4de7-9e60-6a5b9a5b0229', mock_business_id, supp18_id, '890100000081', 'QR-SB-PROD-000080', 'SB-PROD-000080', 'SKU-000080', 'Mock Product 80', 'Household', 'General', 'Patanjali', 'High quality Mock Product 80 from Patanjali', 41.4, 53.82, 28, 'box', '77g', 'Green', 'N/A', 'Aisle 15');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('308b1921-9559-4de7-9e60-6a5b9a5b0229', 108, 15, 200, 'BATCH-5722', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('099408df-b107-4279-8c28-e6bc40c6b281', mock_business_id, supp4_id, '890100000082', 'QR-SB-PROD-000081', 'SB-PROD-000081', 'SKU-000081', 'Mock Product 81', 'Packaged Food', 'General', 'HUL', 'High quality Mock Product 81 from HUL', 96.43, 125.36, 28, 'kg', '8g', 'White', 'S', 'Aisle 12');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('099408df-b107-4279-8c28-e6bc40c6b281', 43, 15, 200, 'BATCH-5564', '2023-01-01', '2025-12-31');
  INSERT INTO products (id, business_id, supplier_id, barcode, qr_code, product_code, sku, name, category, sub_category, brand, description, purchase_price, price, gst, unit, weight, color, size, location) VALUES ('80b94814-afa1-48f7-b7d0-8cd753beeb7e', mock_business_id, supp9_id, '890100000083', 'QR-SB-PROD-000082', 'SB-PROD-000082', 'SKU-000082', 'Mock Product 82', 'Bakery', 'General', 'P&G', 'High quality Mock Product 82 from P&G', 244.47, 317.81, 28, 'pcs', '320g', 'White', 'L', 'Aisle 5');
  INSERT INTO inventory (product_id, quantity, low_stock_threshold, maximum_stock, batch_number, manufacturing_date, expiry_date) VALUES ('80b94814-afa1-48f7-b7d0-8cd753beeb7e', 184, 15, 200, 'BATCH-3861', '2023-01-01', '2025-12-31');
END $$;
