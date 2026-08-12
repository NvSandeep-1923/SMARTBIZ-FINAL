export type UserRole = 'BUSINESS_OWNER' | 'SHOP_WORKER' | 'CUSTOMER';

export interface Profile {
  id: string;
  business_id: string | null;
  full_name: string;
  phone_number: string | null;
  role: UserRole;
  created_at: string;
}

export interface Business {
  id: string;
  owner_id: string;
  name: string;
  created_at: string;
}

export interface Customer {
  id: string;
  profile_id: string | null;
  business_id: string;
  name: string;
  email: string | null;
  phone: string | null;
  credit_balance: number;
  loyalty_points: number;
  created_at: string;
}

export interface Product {
  id: string;
  business_id: string;
  product_code: string | null;
  barcode: string | null;
  sku: string | null;
  name: string;
  category: string | null;
  description: string | null;
  image_url: string | null;
  price: number;
  status: string;
  updated_at: string;
  created_at: string;
}

export interface Inventory {
  id: string;
  product_id: string;
  quantity: number;
  low_stock_threshold: number;
  last_updated: string;
}

export interface Order {
  id: string;
  business_id: string;
  customer_id: string | null;
  worker_id: string | null;
  total_amount: number;
  status: string;
  payment_status: string;
  payment_method: string;
  order_number: string | null;
  delivery_address: string | null;
  created_at: string;
}
