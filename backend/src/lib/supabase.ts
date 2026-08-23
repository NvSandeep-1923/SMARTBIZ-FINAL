import { createClient } from '@supabase/supabase-js';
import * as dotenv from 'dotenv';
import { Request } from 'express';

// Load root or local env variables
dotenv.config();

const supabaseUrl = process.env.SUPABASE_URL || 'https://nxvaqutewvgpwtojobiy.supabase.co';
const supabaseAnonKey = process.env.SUPABASE_ANON_KEY || '';

if (!supabaseAnonKey) {
  console.warn('Warning: SUPABASE_ANON_KEY is not defined in the environment.');
}

/**
 * Gets a Supabase client instance.
 * If the incoming request has a JWT authorization header, it attaches it
 * so that Supabase Row Level Security (RLS) is applied on behalf of the user.
 */
export const getSupabase = (req?: Request) => {
  const authHeader = req?.headers.authorization;
  const token = authHeader && authHeader.split(' ')[1];

  if (token) {
    return createClient(supabaseUrl, supabaseAnonKey, {
      auth: {
        persistSession: false,
        autoRefreshToken: false
      },
      global: {
        headers: {
          Authorization: `Bearer ${token}`
        }
      }
    });
  }

  return createClient(supabaseUrl, supabaseAnonKey, {
    auth: {
      persistSession: false,
      autoRefreshToken: false
    }
  });
};
