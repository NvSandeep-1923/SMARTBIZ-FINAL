-- SmartBiz Supabase Migration 003: Expand order_status Enum Values (Both Lowercase & Uppercase)
-- Resolves "invalid input value for enum order_status" error across all database configurations

DO $$ 
BEGIN
    IF EXISTS (SELECT 1 FROM pg_type WHERE typname = 'order_status') THEN
        -- Add lowercase values
        ALTER TYPE order_status ADD VALUE IF NOT EXISTS 'pending';
        ALTER TYPE order_status ADD VALUE IF NOT EXISTS 'placed';
        ALTER TYPE order_status ADD VALUE IF NOT EXISTS 'confirmed';
        ALTER TYPE order_status ADD VALUE IF NOT EXISTS 'packed';
        ALTER TYPE order_status ADD VALUE IF NOT EXISTS 'shipped';
        ALTER TYPE order_status ADD VALUE IF NOT EXISTS 'out_for_delivery';
        ALTER TYPE order_status ADD VALUE IF NOT EXISTS 'delivered';
        ALTER TYPE order_status ADD VALUE IF NOT EXISTS 'completed';
        ALTER TYPE order_status ADD VALUE IF NOT EXISTS 'cancelled';

        -- Add uppercase values
        ALTER TYPE order_status ADD VALUE IF NOT EXISTS 'PENDING';
        ALTER TYPE order_status ADD VALUE IF NOT EXISTS 'PLACED';
        ALTER TYPE order_status ADD VALUE IF NOT EXISTS 'CONFIRMED';
        ALTER TYPE order_status ADD VALUE IF NOT EXISTS 'PACKED';
        ALTER TYPE order_status ADD VALUE IF NOT EXISTS 'SHIPPED';
        ALTER TYPE order_status ADD VALUE IF NOT EXISTS 'OUT_FOR_DELIVERY';
        ALTER TYPE order_status ADD VALUE IF NOT EXISTS 'DELIVERED';
        ALTER TYPE order_status ADD VALUE IF NOT EXISTS 'COMPLETED';
        ALTER TYPE order_status ADD VALUE IF NOT EXISTS 'CANCELLED';
    END IF;
END $$;
