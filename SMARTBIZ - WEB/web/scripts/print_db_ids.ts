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
  const { data: businesses } = await supabase.from('businesses').select('id, name');
  const { data: customers } = await supabase.from('customers').select('id, name, business_id');
  const { data: orders } = await supabase.from('orders').select('id, customer_id, total_amount, status');

  const report = [];
  report.push('=== BUSINESSES ===');
  businesses?.forEach(b => report.push(`${b.id} : ${b.name}`));
  
  report.push('\n=== CUSTOMERS ===');
  customers?.forEach(c => report.push(`${c.id} : ${c.name} (Business: ${c.business_id})`));

  report.push('\n=== ORDERS ===');
  orders?.forEach(o => report.push(`${o.id} : Customer ${o.customer_id} (Amt: ${o.total_amount}, St: ${o.status})`));

  fs.writeFileSync('C:\\Users\\sande\\AppData\\Local\\Temp\\db_ids.txt', report.join('\n'));
  console.log('Saved data map.');
}

main();
