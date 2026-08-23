import { createClient } from '@supabase/supabase-js';
import * as dotenv from 'dotenv';
import { resolve, dirname } from 'path';
import { fileURLToPath } from 'url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = dirname(__filename);

dotenv.config({ path: resolve(__dirname, '../.env.local') });

const supabaseUrl = process.env.VITE_SUPABASE_URL;
const supabaseKey = process.env.VITE_SUPABASE_ANON_KEY;

const supabase = createClient(supabaseUrl!, supabaseKey!);

async function testTables() {
  console.log('--- Testing ' + supabaseUrl + ' ---');
  
  // 1. Check Orders
  const { data: d1, error: e1 } = await supabase.from('orders').select('*').limit(1);
  console.log('Orders query result:', d1 ? 'Success (row count: ' + d1.length + ')' : 'Failed');
  if (e1) console.log('Orders error:', JSON.stringify(e1, null, 2));

  // 2. Check Delivery Tracking
  const { data: d2, error: e2 } = await supabase.from('delivery_tracking').select('id').limit(1);
  console.log('Delivery Tracking query result:', d2 ? 'Success (row count: ' + d2.length + ')' : 'Failed');
  if (e2) console.log('Delivery Tracking error:', JSON.stringify(e2, null, 2));

  // 3. Check Customer Risk Analysis
  const { data: d3, error: e3 } = await supabase.from('customer_risk_analysis').select('id').limit(1);
  console.log('Customer Risk query result:', d3 ? 'Success (row count: ' + d3.length + ')' : 'Failed');
  if (e3) console.log('Customer Risk error:', JSON.stringify(e3, null, 2));
}

testTables();
