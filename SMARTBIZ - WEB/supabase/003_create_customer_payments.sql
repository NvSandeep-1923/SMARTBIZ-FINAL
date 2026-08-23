-- Migration 003: Create Customer Payments table and setup RLS policies

-- 1. Create the customer_payments table if it doesn't exist
CREATE TABLE IF NOT EXISTS customer_payments (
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

-- 2. Enable Row Level Security (RLS)
ALTER TABLE customer_payments ENABLE ROW LEVEL SECURITY;

-- 3. Setup RLS Policies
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

-- 4. Enable Realtime Replication
DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM pg_publication_rel pr 
    JOIN pg_publication p ON pr.prpubid = p.oid 
    JOIN pg_class c ON pr.prrelid = c.oid 
    WHERE p.pubname = 'supabase_realtime' AND c.relname = 'customer_payments'
  ) THEN
    ALTER PUBLICATION supabase_realtime ADD TABLE customer_payments;
  END IF;
END $$;
