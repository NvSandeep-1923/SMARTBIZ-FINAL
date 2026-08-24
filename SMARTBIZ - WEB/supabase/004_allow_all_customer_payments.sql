-- Migration 004: Add development bypass policy for customer_payments
CREATE POLICY "Allow All for now" ON customer_payments FOR ALL USING (true);
