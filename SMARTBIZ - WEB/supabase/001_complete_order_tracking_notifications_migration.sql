-- SmartBiz AI Comprehensive Supabase Migration 001
-- Enhances orders, order_items, notifications, customer_risk_analysis, and delivery_tracking

-- 1. ORDERS TABLE ENHANCEMENTS
ALTER TABLE orders ADD COLUMN IF NOT EXISTS order_number TEXT;
ALTER TABLE orders ADD COLUMN IF NOT EXISTS payment_status TEXT DEFAULT 'PAID';
ALTER TABLE orders ADD COLUMN IF NOT EXISTS payment_method TEXT DEFAULT 'Cash on Delivery';
ALTER TABLE orders ADD COLUMN IF NOT EXISTS delivery_address TEXT;
ALTER TABLE orders ADD COLUMN IF NOT EXISTS accepted_at TIMESTAMPTZ;
ALTER TABLE orders ADD COLUMN IF NOT EXISTS prepared_at TIMESTAMPTZ;
ALTER TABLE orders ADD COLUMN IF NOT EXISTS assigned_at TIMESTAMPTZ;
ALTER TABLE orders ADD COLUMN IF NOT EXISTS out_for_delivery_at TIMESTAMPTZ;
ALTER TABLE orders ADD COLUMN IF NOT EXISTS delivered_at TIMESTAMPTZ;
ALTER TABLE orders ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ DEFAULT NOW();

-- 2. NOTIFICATIONS TABLE ENHANCEMENTS
ALTER TABLE notifications ADD COLUMN IF NOT EXISTS order_id UUID REFERENCES orders(id) ON DELETE SET NULL;
ALTER TABLE notifications ADD COLUMN IF NOT EXISTS type TEXT DEFAULT 'ORDER_UPDATE';

-- 3. CUSTOMER RISK ANALYSIS TABLE ENHANCEMENTS
CREATE TABLE IF NOT EXISTS customer_risk_analysis (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    business_id UUID NOT NULL REFERENCES businesses(id) ON DELETE CASCADE,
    credit_score INT NOT NULL DEFAULT 85,
    risk_level TEXT NOT NULL DEFAULT 'LOW',
    avg_delay_days DECIMAL(5,1) DEFAULT 0.0,
    overdue_count INT DEFAULT 0,
    on_time_ratio DECIMAL(5,2) DEFAULT 1.0,
    total_purchases DECIMAL(10,2) DEFAULT 0.0,
    outstanding_balance DECIMAL(10,2) DEFAULT 0.0,
    last_assessment_date TIMESTAMPTZ DEFAULT NOW(),
    CONSTRAINT unique_customer_risk UNIQUE (customer_id)
);

-- 4. DELIVERY TRACKING TABLE
CREATE TABLE IF NOT EXISTS delivery_tracking (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    worker_id UUID REFERENCES profiles(id) ON DELETE SET NULL,
    status TEXT NOT NULL,
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    note TEXT,
    timestamp TIMESTAMPTZ DEFAULT NOW()
);

-- 5. RLS POLICIES FOR DELIVERY TRACKING
ALTER TABLE delivery_tracking ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Users can read delivery tracking for own orders or business" ON delivery_tracking;
CREATE POLICY "Users can read delivery tracking for own orders or business" ON delivery_tracking
  FOR SELECT USING (
    order_id IN (SELECT id FROM orders WHERE customer_id = auth.uid() OR customer_id IN (SELECT id FROM customers WHERE profile_id = auth.uid()))
    OR
    order_id IN (SELECT id FROM orders WHERE business_id IN (SELECT business_id FROM profiles WHERE id = auth.uid()))
  );

DROP POLICY IF EXISTS "Staff can insert delivery tracking" ON delivery_tracking;
CREATE POLICY "Staff can insert delivery tracking" ON delivery_tracking
  FOR INSERT WITH CHECK (
    worker_id = auth.uid() OR order_id IN (SELECT id FROM orders WHERE business_id IN (SELECT business_id FROM profiles WHERE id = auth.uid()))
  );

-- Enable Realtime replication for orders, notifications, and delivery_tracking safely
DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM pg_publication_rel pr 
    JOIN pg_publication p ON pr.prpubid = p.oid 
    JOIN pg_class c ON pr.prrelid = c.oid 
    WHERE p.pubname = 'supabase_realtime' AND c.relname = 'orders'
  ) THEN
    ALTER PUBLICATION supabase_realtime ADD TABLE orders;
  END IF;
END $$;

DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM pg_publication_rel pr 
    JOIN pg_publication p ON pr.prpubid = p.oid 
    JOIN pg_class c ON pr.prrelid = c.oid 
    WHERE p.pubname = 'supabase_realtime' AND c.relname = 'notifications'
  ) THEN
    ALTER PUBLICATION supabase_realtime ADD TABLE notifications;
  END IF;
END $$;

DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM pg_publication_rel pr 
    JOIN pg_publication p ON pr.prpubid = p.oid 
    JOIN pg_class c ON pr.prrelid = c.oid 
    WHERE p.pubname = 'supabase_realtime' AND c.relname = 'delivery_tracking'
  ) THEN
    ALTER PUBLICATION supabase_realtime ADD TABLE delivery_tracking;
  END IF;
END $$;
