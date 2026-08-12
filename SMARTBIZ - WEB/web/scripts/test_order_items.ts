import { createClient } from '@supabase/supabase-js';
import * as dotenv from 'dotenv';
import { resolve } from 'path';

dotenv.config({ path: resolve(process.cwd(), '.env.local') });

const supabaseUrl = process.env.VITE_SUPABASE_URL;
const supabaseKey = process.env.VITE_SUPABASE_ANON_KEY;
const supabase = createClient(supabaseUrl!, supabaseKey!);

async function checkOrderItems() {
  const { data: orders, error: oErr } = await supabase.from('orders').select('id, status').limit(5);
  if (oErr) { console.error('Error orders:', oErr); return; }
  
  if (orders && orders.length > 0) {
    const orderIds = orders.map(o => o.id);
    const { data: items, error: iErr } = await supabase.from('order_items').select('*').in('order_id', orderIds);
    console.log('Order Items:', items, iErr);
    
    const { data: tracking, error: tErr } = await supabase.from('delivery_tracking').select('*').in('order_id', orderIds);
    console.log('Delivery Tracking:', tracking, tErr);
  }
}

checkOrderItems();
