import { createClient } from '@supabase/supabase-js';
import * as dotenv from 'dotenv';
import { resolve } from 'path';

dotenv.config({ path: resolve(process.cwd(), '.env.local') });

const supabaseUrl = process.env.VITE_SUPABASE_URL;
const supabaseKey = process.env.VITE_SUPABASE_ANON_KEY;
const supabase = createClient(supabaseUrl!, supabaseKey!);

async function testOrderUpdate() {
  const { data: order } = await supabase.from('orders').select('id').limit(1).single();
  if (order) {
    const { error } = await supabase.from('orders').update({ status: 'PLACED' }).eq('id', order.id);
    console.log('Update result:', JSON.stringify(error, null, 2));
  }
}
testOrderUpdate();
