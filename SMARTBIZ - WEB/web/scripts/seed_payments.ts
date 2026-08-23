import { createClient } from '@supabase/supabase-js';
import * as dotenv from 'dotenv';
import { resolve } from 'path';

dotenv.config({ path: resolve(process.cwd(), '.env') });
dotenv.config({ path: resolve(process.cwd(), '.env.local') });

const supabaseUrl = process.env.VITE_SUPABASE_URL;
const supabaseKey = process.env.VITE_SUPABASE_ANON_KEY;
const supabase = createClient(supabaseUrl!, supabaseKey!);

const BUSINESS_ID = 'c56dc827-c5a3-4452-bf1b-177c6e7ae2ec';

// Customer IDs from dump
const CUST_8_ID = 'd9ccf385-2637-4f3e-9b67-f073c5a34768'; // Demo Customer 8
const CUST_10_ID = 'eafc5915-53e6-424f-8d08-e9f6c4da2392'; // Demo Customer 10
const CUST_1_ID = '87bff7d7-341b-4bc6-8847-0dd3ce7764b3'; // Demo Customer 1

// Order IDs from dump
const CUST_8_ORDER_1 = '2941ed41-0e80-4b1f-a225-53f51108b683'; // COMPLETED (2920)
const CUST_8_ORDER_2 = '6bd42a63-acb9-40ae-bc0f-e749a90248f5'; // COMPLETED (120)

const CUST_10_ORDER_1 = 'adf00eb6-674c-4dff-953c-5870368a9683'; // COMPLETED (825)
const CUST_10_ORDER_2 = 'babf2b25-9a28-4116-91f6-86cbed5db790'; // COMPLETED (1650)

const CUST_1_ORDER_1 = 'bd21bd91-a660-4d31-b674-b759c0b2ac7a'; // COMPLETED (2879)

async function seed() {
  console.log('Starting Supabase database payment seeder...');

  // 1. Delete existing payments for this business to prevent duplicates
  console.log('Clearing existing payments for business:', BUSINESS_ID);
  const { error: delError } = await supabase
    .from('customer_payments')
    .delete()
    .eq('business_id', BUSINESS_ID);
    
  if (delError) {
    console.error('Error clearing old payments:', delError);
    return;
  }
  console.log('Old payments cleared.');

  // 2. Prepare mock details
  const today = new Date();
  
  const paymentsToInsert = [
    // --- DEMO CUSTOMER 8 ---
    // Completed Payment (₹1,500)
    {
      business_id: BUSINESS_ID,
      customer_id: CUST_8_ID,
      order_id: CUST_8_ORDER_1,
      amount: 1500.00,
      payment_method: 'UPI / Online',
      transaction_id: 'TXN' + Math.floor(1000000000 + Math.random() * 9000000000),
      invoice_number: 'INV-2026-0008A',
      status: 'COMPLETED',
      payment_date: new Date(Date.now() - 5 * 24 * 60 * 60 * 1000).toISOString(),
      due_date: null
    },
    // Partial payment component (₹500)
    {
      business_id: BUSINESS_ID,
      customer_id: CUST_8_ID,
      order_id: CUST_8_ORDER_1,
      amount: 500.00,
      payment_method: 'Cash',
      transaction_id: 'TXN' + Math.floor(1000000000 + Math.random() * 9000000000),
      invoice_number: 'INV-2026-0008B',
      status: 'COMPLETED',
      payment_date: new Date(Date.now() - 2 * 24 * 60 * 60 * 1000).toISOString(),
      due_date: null
    },
    // Pending payment dues (₹920)
    {
      business_id: BUSINESS_ID,
      customer_id: CUST_8_ID,
      order_id: CUST_8_ORDER_1,
      amount: 920.00,
      payment_method: 'UPI / Online',
      transaction_id: null,
      invoice_number: 'INV-2026-0008C',
      status: 'PENDING',
      payment_date: null,
      due_date: new Date(Date.now() + 10 * 24 * 60 * 60 * 1000).toISOString()
    },
    // Overdue payment dues (₹120)
    {
      business_id: BUSINESS_ID,
      customer_id: CUST_8_ID,
      order_id: CUST_8_ORDER_2,
      amount: 120.00,
      payment_method: 'UPI / Online',
      transaction_id: null,
      invoice_number: 'INV-2026-0008D',
      status: 'PENDING', // Will render as overdue because due date is in the past!
      payment_date: null,
      due_date: new Date(Date.now() - 4 * 24 * 60 * 60 * 1000).toISOString()
    },

    // --- DEMO CUSTOMER 10 ---
    // Completed (₹825)
    {
      business_id: BUSINESS_ID,
      customer_id: CUST_10_ID,
      order_id: CUST_10_ORDER_1,
      amount: 825.00,
      payment_method: 'Bank Transfer',
      transaction_id: 'TXN' + Math.floor(1000000000 + Math.random() * 9000000000),
      invoice_number: 'INV-2026-0010A',
      status: 'COMPLETED',
      payment_date: new Date(Date.now() - 12 * 24 * 60 * 60 * 1000).toISOString(),
      due_date: null
    },
    // Overdue outstanding dues (₹1,650)
    {
      business_id: BUSINESS_ID,
      customer_id: CUST_10_ID,
      order_id: CUST_10_ORDER_2,
      amount: 1650.00,
      payment_method: 'UPI / Online',
      transaction_id: null,
      invoice_number: 'INV-2026-0010B',
      status: 'PENDING',
      payment_date: null,
      due_date: new Date(Date.now() - 10 * 24 * 60 * 60 * 1000).toISOString()
    },

    // --- DEMO CUSTOMER 1 ---
    // Partially paid completion (₹1,500 Completed, ₹1,379 Pending)
    {
      business_id: BUSINESS_ID,
      customer_id: CUST_1_ID,
      order_id: CUST_1_ORDER_1,
      amount: 1500.00,
      payment_method: 'Bank Transfer',
      transaction_id: 'TXN' + Math.floor(1000000000 + Math.random() * 9000000000),
      invoice_number: 'INV-2026-0001A',
      status: 'COMPLETED',
      payment_date: new Date(Date.now() - 15 * 24 * 60 * 60 * 1000).toISOString(),
      due_date: null
    },
    {
      business_id: BUSINESS_ID,
      customer_id: CUST_1_ID,
      order_id: CUST_1_ORDER_1,
      amount: 1379.00,
      payment_method: 'UPI / Online',
      transaction_id: null,
      invoice_number: 'INV-2026-0001B',
      status: 'PENDING',
      payment_date: null,
      due_date: new Date(Date.now() + 15 * 24 * 60 * 60 * 1000).toISOString()
    }
  ];

  console.log('Inserting', paymentsToInsert.length, 'sample payments in database...');
  const { data, error } = await supabase
    .from('customer_payments')
    .insert(paymentsToInsert)
    .select();

  if (error) {
    console.error('Insertion failed:', error);
  } else {
    console.log('Success! Inserted payments list:', data?.length);
  }
}

seed();
