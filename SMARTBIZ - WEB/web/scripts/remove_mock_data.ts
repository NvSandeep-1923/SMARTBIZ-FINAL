import { createClient } from '@supabase/supabase-js';
import * as dotenv from 'dotenv';
import { resolve, dirname } from 'path';
import { fileURLToPath } from 'url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = dirname(__filename);

// Load environment variables from web/.env.local
dotenv.config({ path: resolve(__dirname, '../.env.local') });

const supabaseUrl = process.env.VITE_SUPABASE_URL;
const supabaseKey = process.env.VITE_SUPABASE_ANON_KEY;

if (!supabaseUrl || !supabaseKey) {
  console.error('Missing VITE_SUPABASE_URL or VITE_SUPABASE_ANON_KEY in .env.local');
  process.exit(1);
}

const supabase = createClient(supabaseUrl, supabaseKey);

async function removeMockData() {
  console.log('Connecting to Supabase to remove mock business and cascade delete related data...');

  const mockBusinessId = '22222222-2222-2222-2222-222222222222';
  const mockOwnerId = '11111111-1111-1111-1111-111111111111';

  try {
    // Check if business exists
    const { data: bData, error: bError } = await supabase
      .from('businesses')
      .select('id')
      .eq('id', mockBusinessId)
      .single();

    if (bError && bError.code !== 'PGRST116') {
      console.warn('Error checking mock business:', bError.message);
    }

    if (bData) {
      console.log(`Found Mock Business (${mockBusinessId}). Deleting...`);
      
      // Delete orders first because order_items has ON DELETE RESTRICT for product_id
      const { error: ordersError } = await supabase
        .from('orders')
        .delete()
        .eq('business_id', mockBusinessId);
        
      if (ordersError) {
        console.error('Failed to delete mock orders:', ordersError.message);
      }

      const { error: delError } = await supabase
        .from('businesses')
        .delete()
        .eq('id', mockBusinessId);
      
      if (delError) {
        console.error('Failed to delete mock business:', delError.message);
      } else {
        console.log('Successfully deleted mock business (and all cascaded products, inventory, customers, etc).');
      }
    } else {
      console.log('Mock Business not found. It may have already been removed.');
    }

    // Also remove the mock profile just in case
    const { data: pData } = await supabase
      .from('profiles')
      .select('id')
      .eq('id', mockOwnerId)
      .single();

    if (pData) {
      console.log(`Found Mock Profile (${mockOwnerId}). Deleting...`);
      await supabase.from('profiles').delete().eq('id', mockOwnerId);
      console.log('Successfully deleted mock profile.');
    }

    console.log('Mock data cleanup complete.');
  } catch (error) {
    console.error('Unexpected error during cleanup:', error);
  }
}

removeMockData();
