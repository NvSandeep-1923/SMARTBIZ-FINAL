import { createClient } from '@supabase/supabase-js';
import * as dotenv from 'dotenv';
import { resolve } from 'path';
import * as fs from 'fs';

dotenv.config({ path: resolve(process.cwd(), '.env') });
dotenv.config({ path: resolve(process.cwd(), '.env.local') });

const supabaseUrl = process.env.VITE_SUPABASE_URL;
const supabaseKey = process.env.VITE_SUPABASE_ANON_KEY;
const supabase = createClient(supabaseUrl!, supabaseKey!);

async function main() {
  console.log('Querying Supabase database elements...');
  
  const { data: businesses, error: bErr } = await supabase.from('businesses').select('id, name');
  console.log('Businesses:', JSON.stringify(businesses, null, 2), bErr || '');

  const { data: customers, error: cErr } = await supabase.from('customers').select('id, name, business_id');
  console.log('Customers count:', customers?.length || 0, cErr || '');
  if (customers) {
    console.log('Sample Customers:', JSON.stringify(customers.slice(0, 10), null, 2));
  }

  const { data: orders, error: oErr } = await supabase.from('orders').select('id, customer_id, total_amount, status');
  console.log('Orders count:', orders?.length || 0, oErr || '');
  if (orders) {
    console.log('Sample Orders:', JSON.stringify(orders.slice(0, 1), null, 2));
  }

  const { data: products, error: pErr } = await supabase.from('products').select('*').limit(1);
  console.log('Sample Product columns:', products ? Object.keys(products[0] || {}) : [], pErr || '');
  const { data: profiles, error: pErrDetails } = await supabase.from('profiles').select('*').neq('role', 'CUSTOMER');
  fs.writeFileSync('db_output.json', JSON.stringify({ profiles, pErrDetails }, null, 2));
}

main();
