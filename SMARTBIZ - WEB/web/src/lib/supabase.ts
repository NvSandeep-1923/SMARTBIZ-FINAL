import { createClient, SupabaseClient } from '@supabase/supabase-js';

const supabaseUrl = import.meta.env.VITE_SUPABASE_URL || '';
const supabaseAnonKey = import.meta.env.VITE_SUPABASE_ANON_KEY || '';

export const isSupabaseConfigured = Boolean(supabaseUrl && supabaseAnonKey);

let supabaseInstance: SupabaseClient;

if (isSupabaseConfigured) {
  supabaseInstance = createClient(supabaseUrl, supabaseAnonKey);
} else {
  console.warn(
    'VITE_SUPABASE_URL or VITE_SUPABASE_ANON_KEY environment variable is missing.'
  );
  // Create a placeholder shell to avoid crashes at module import time
  supabaseInstance = createClient(
    'https://placeholder-url.supabase.co',
    'placeholder-anon-key'
  );
}

export const supabase = supabaseInstance;
