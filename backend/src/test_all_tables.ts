import { getSupabase } from './lib/supabase';

async function testAll() {
  const supabase = getSupabase();
  console.log('Verifying all database tables...');

  const tables = [
    'profiles',
    'businesses',
    'products',
    'inventory',
    'customers',
    'customer_payments',
    'orders',
    'order_items',
    'delivery_tracking',
    'customer_risk_analysis',
    'notifications'
  ];

  for (const table of tables) {
    try {
      const { data, error } = await supabase.from(table).select('*').limit(1);
      if (error) {
        console.error(`❌ Table "${table}" error:`, error.message);
      } else {
        console.log(`✅ Table "${table}" verified successfully. Row count selected: ${data?.length}`);
      }
    } catch (err: any) {
      console.error(`❌ Table "${table}" exception:`, err.message || err);
    }
  }
}

testAll();
