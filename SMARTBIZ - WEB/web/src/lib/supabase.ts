import { createClient } from '@supabase/supabase-js';

const DEFAULT_SUPABASE_URL = 'https://nxvaqutewvgpwtojobiy.supabase.co';
const DEFAULT_SUPABASE_ANON_KEY = 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Im54dmFxdXRld3ZncHd0b2pvYml5Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3ODU4MzIyNzIsImV4cCI6MjEwMTQwODI3Mn0.08eOmYM8LxJiJrL7Z8GYH1FQaGZAlyZspWyvj9czhes';

const supabaseUrl = import.meta.env.VITE_SUPABASE_URL || DEFAULT_SUPABASE_URL;
const supabaseAnonKey = import.meta.env.VITE_SUPABASE_ANON_KEY || DEFAULT_SUPABASE_ANON_KEY;

if (!supabaseUrl || !supabaseAnonKey) {
  console.warn('Missing Supabase configuration. Using default client fallback.');
}

export const supabase = createClient(supabaseUrl, supabaseAnonKey);

