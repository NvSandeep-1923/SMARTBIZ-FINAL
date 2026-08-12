-- Seed Data for SmartBiz AI

-- 1. Insert a Business (Note: You must replace the UUIDs with real ones if linking to real auth.users)
-- Assuming we have an owner in auth.users, we skip creating businesses until users exist, or we can insert mock users.
-- Note: In Supabase, you cannot directly insert into auth.users easily from standard SQL without admin privileges.
-- So we will rely on the app to create the first owner, then we can seed products/inventory.

-- Mock Business (Replace owner_id with an actual auth.uid() after registration)
-- INSERT INTO businesses (id, owner_id, name) VALUES ('b0000000-0000-0000-0000-000000000001', 'AUTH_USER_ID_HERE', 'SmartBiz Supermarket');

-- Mock Products
/*
INSERT INTO products (id, business_id, name, description, price, sku) VALUES 
('p0000000-0000-0000-0000-000000000001', 'b0000000-0000-0000-0000-000000000001', 'Organic Whole Milk 1L', 'Fresh organic milk', 2.99, 'MILK-ORG-1L'),
('p0000000-0000-0000-0000-000000000002', 'b0000000-0000-0000-0000-000000000001', 'Artisan Sourdough Bread', 'Fresh baked daily', 4.50, 'BREAD-SOUR-01'),
('p0000000-0000-0000-0000-000000000003', 'b0000000-0000-0000-0000-000000000001', 'Free Range Eggs (Dozen)', 'Local farm eggs', 5.99, 'EGGS-FR-12');

-- Mock Inventory
INSERT INTO inventory (product_id, quantity, low_stock_threshold) VALUES
('p0000000-0000-0000-0000-000000000001', 45, 10),
('p0000000-0000-0000-0000-000000000002', 8, 15),
('p0000000-0000-0000-0000-000000000003', 20, 12);
*/
