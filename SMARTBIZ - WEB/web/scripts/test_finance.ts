import { createClient } from '@supabase/supabase-js';
import * as dotenv from 'dotenv';
import { resolve } from 'path';
import * as fs from 'fs';

dotenv.config({ path: resolve(process.cwd(), '.env.local') });

const supabaseUrl = process.env.VITE_SUPABASE_URL;
const supabaseKey = process.env.VITE_SUPABASE_ANON_KEY;
const supabase = createClient(supabaseUrl!, supabaseKey!);

async function dumpData() {
  const result: any = {};
  
  const { data: custData } = await supabase.from('customers').select('id, name, credit_balance');
  result.customers = custData || [];

  const { data: orderData } = await supabase.from('orders').select('id, customer_id, total_amount, status, payment_status, created_at');
  result.orders = orderData || [];

  const { data: pmtData } = await supabase.from('customer_payments').select('id, customer_id, order_id, amount, status, due_date');
  result.payments = pmtData || [];

  fs.writeFileSync('dump_output.json', JSON.stringify(result, null, 2), 'utf8');
  console.log('Saved to dump_output.json successfully!');
}

dumpData();
