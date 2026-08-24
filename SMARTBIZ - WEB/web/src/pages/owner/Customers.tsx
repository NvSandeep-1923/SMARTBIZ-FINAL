import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { supabase } from '../../lib/supabase';
import { api } from '../../lib/api';
import { useAuth } from '../../context/AuthContext';
import { 
  Loader2, Search, Users, ShieldAlert, TrendingUp, Wallet, 
  RefreshCw, Phone, Mail, X, AlertCircle, ArrowLeft, Download,
  Calendar, FileText
} from 'lucide-react';
import { jsPDF } from 'jspdf';
import autoTable from 'jspdf-autotable';

interface OrderData {
  id: string;
  customer_id: string | null;
  total_amount: number;
  status: string;
  created_at: string;
  order_number?: string;
  payment_status?: string;
  payment_method?: string;
}

interface PaymentData {
  id: string;
  customer_id: string;
  order_id: string | null;
  amount: number;
  status: string;
  payment_method: string;
  invoice_number: string | null;
  due_date: string | null;
  payment_date: string | null;
  created_at: string;
  transaction_id: string | null;
}

interface CalculatedCustomer {
  id: string;
  name: string;
  phone: string;
  email: string;
  credit_balance: number;
  totalPurchases: number;
  totalPaid: number;
  outstanding: number;
  overdueAmount: number;
  overdueCount: number;
  orderCount: number;
  riskScore: number;
  riskLevel: 'LOW' | 'MEDIUM' | 'HIGH';
  riskReason: string;
  orders: OrderData[];
  payments: PaymentData[];
}

const Customers = () => {
  const { profile } = useAuth();
  const [customers, setCustomers] = useState<CalculatedCustomer[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [searchQuery, setSearchQuery] = useState('');
  const [statusFilter, setStatusFilter] = useState<'ALL' | 'PENDING' | 'OVERDUE' | 'PAID'>('ALL');
  const [activeTab, setActiveTab] = useState<'customers' | 'history' | 'pending' | 'risk' | 'analytics'>('customers');
  const [selectedCustomerId, setSelectedCustomerId] = useState<string | null>(null);

  // Custom Payment History View url searchParams tracking
  const [searchParams, setSearchParams] = useSearchParams();
  const historyCustomerId = searchParams.get('historyCustomerId');
  const setHistoryCustomerId = (id: string | null) => {
    const nextParams = new URLSearchParams(searchParams);
    if (id) {
      nextParams.set('historyCustomerId', id);
    } else {
      nextParams.delete('historyCustomerId');
    }
    setSearchParams(nextParams);
  };

  const [historySearchQuery, setHistorySearchQuery] = useState('');
  const [historyStatusFilter, setHistoryStatusFilter] = useState<'ALL' | 'PAID' | 'PENDING' | 'PARTIAL' | 'OVERDUE' | 'FAILED'>('ALL');
  const [historyDateFilter, setHistoryDateFilter] = useState<'all' | 'today' | '7days' | '30days' | '3months' | 'year' | 'custom'>('all');
  const [historyStartDate, setHistoryStartDate] = useState('');
  const [historyEndDate, setHistoryEndDate] = useState('');

  const logReminder = async (type: 'WHATSAPP' | 'SMS' | 'CALL', customerId: string) => {
    try {
      if (!profile?.business_id) return;
      await api.post('/reminders', {
        businessId: profile.business_id,
        customerId,
        reminderType: type,
        status: 'SENT',
        sentAt: new Date().toISOString()
      });
      console.log(`Successfully logged ${type} reminder for ${customerId}`);
    } catch (err) {
      console.error('Catch error logging payment reminder:', err);
    }
  };

  const downloadStatementPDF = (customer: CalculatedCustomer) => {
    const printWindow = window.open('', '_blank');
    if (!printWindow) {
      alert('Popup blocker blocked statement generation. Please allow popups.');
      return;
    }

    const ordersHTML = customer.orders.length === 0
      ? '<tr><td colspan="4" style="padding: 12px; text-align: center; color: #888;">No orders found</td></tr>'
      : customer.orders.map(o => `
        <tr>
          <td style="padding: 8px; border-bottom: 1px solid #ddd; font-family: monospace;">#${o.id.slice(0, 8).toUpperCase()}</td>
          <td style="padding: 8px; border-bottom: 1px solid #ddd;">${new Date(o.created_at).toLocaleDateString('en-IN')}</td>
          <td style="padding: 8px; border-bottom: 1px solid #ddd;">${o.status}</td>
          <td style="padding: 8px; border-bottom: 1px solid #ddd; text-align: right; font-weight: bold;">₹${o.total_amount.toLocaleString('en-IN', { minimumFractionDigits: 2 })}</td>
        </tr>
      `).join('');

    const paymentsHTML = customer.payments.length === 0
      ? '<tr><td colspan="4" style="padding: 12px; text-align: center; color: #888;">No payments recorded</td></tr>'
      : customer.payments.map(p => `
        <tr>
          <td style="padding: 8px; border-bottom: 1px solid #ddd; font-family: monospace;">${p.invoice_number || p.id.slice(0, 8).toUpperCase()}</td>
          <td style="padding: 8px; border-bottom: 1px solid #ddd;">${p.payment_date ? new Date(p.payment_date).toLocaleDateString('en-IN') : new Date(p.created_at).toLocaleDateString('en-IN')}</td>
          <td style="padding: 8px; border-bottom: 1px solid #ddd;">${p.payment_method}</td>
          <td style="padding: 8px; border-bottom: 1px solid #ddd; text-align: right; font-weight: bold; color: green;">₹${p.amount.toLocaleString('en-IN', { minimumFractionDigits: 2 })}</td>
        </tr>
      `).join('');

    printWindow.document.write(`
      <html>
        <head>
          <title>Statement - ${customer.name}</title>
          <style>
            body { font-family: system-ui, -apple-system, sans-serif; padding: 40px; color: #333; line-height: 1.5; }
            .header { display: flex; justify-content: space-between; border-bottom: 2px solid #ddd; padding-bottom: 20px; margin-bottom: 25px; }
            .title { font-size: 26px; font-weight: bold; color: #1e1b4b; margin: 0; text-transform: uppercase; letter-spacing: 0.5px; }
            .meta { text-align: right; }
            .section-title { font-size: 14px; font-weight: bold; text-transform: uppercase; margin-bottom: 12px; margin-top: 30px; letter-spacing: 1px; color: #4f46e5; border-bottom: 1px solid #e5e7eb; padding-bottom: 4px; }
            .summary-grid { display: flex; gap: 15px; margin-top: 20px; margin-bottom: 20px; }
            .summary-card { flex: 1; border: 1px solid #e5e7eb; padding: 15px; border-radius: 8px; background: #fafafa; }
            .summary-card span { font-size: 10px; text-transform: uppercase; color: #6b7280; display: block; margin-bottom: 4px; font-weight: 600; }
            .summary-card strong { font-size: 18px; color: #111827; }
            table { width: 100%; border-collapse: collapse; margin-top: 10px; font-size: 13px; }
            th { background: #f3f4f6; text-align: left; padding: 10px 8px; font-size: 11px; text-transform: uppercase; color: #374151; border-bottom: 2px solid #e5e7eb; font-weight: 600; }
            td { padding: 10px 8px; }
            .footer-note { text-align: center; margin-top: 50px; font-size: 11px; color: #9ca3af; border-top: 1px solid #f3f4f6; padding-top: 15px; }
          </style>
        </head>
        <body>
          <div class="header">
            <div>
              <div class="title">Account Ledger Statement</div>
              <div style="font-size: 14px; font-weight: 600; margin-top: 8px;">Customer: ${customer.name}</div>
              <div style="font-size: 11px; color: #6b7280; font-family: monospace; margin-top: 2px;">Customer ID: ${customer.id}</div>
              <div style="font-size: 12px; color: #374151; margin-top: 4px;">Phone: ${customer.phone} | Email: ${customer.email}</div>
            </div>
            <div class="meta">
              <div style="font-size: 20px; font-weight: 800; color: #4f46e5; letter-spacing: 0.5px;">SMARTBIZ</div>
              <div style="font-size: 12px; color: #4b5563; margin-top: 6px;">Statement Date: ${new Date().toLocaleDateString('en-IN')}</div>
              <div style="font-size: 11px; margin-top: 4px; font-weight: 650; color: #059669;">AI Risk Rating: ${customer.riskLevel} (${customer.riskScore}/100)</div>
            </div>
          </div>

          <div class="summary-grid">
            <div class="summary-card">
              <span>Total Purchases</span>
              <strong>₹${customer.totalPurchases.toLocaleString('en-IN', { minimumFractionDigits: 2 })}</strong>
            </div>
            <div class="summary-card">
              <span>Total Paid</span>
              <strong style="color: #059669;">₹${customer.totalPaid.toLocaleString('en-IN', { minimumFractionDigits: 2 })}</strong>
            </div>
            <div class="summary-card" style="border-left: 4px solid #4f46e5;">
              <span>Total Outstanding</span>
              <strong style="color: #4f46e5;">₹${customer.outstanding.toLocaleString('en-IN', { minimumFractionDigits: 2 })}</strong>
            </div>
            <div class="summary-card" style="border-left: 4px solid #e11d48;">
              <span>Overdue receivables</span>
              <strong style="color: #e11d48;">₹${customer.overdueAmount.toLocaleString('en-IN', { minimumFractionDigits: 2 })}</strong>
            </div>
          </div>

          <div class="section-title">Order Purchase History</div>
          <table>
            <thead>
              <tr>
                <th>Order ID</th>
                <th>Date</th>
                <th>Status</th>
                <th style="text-align: right;">Amount</th>
              </tr>
            </thead>
            <tbody>
              ${ordersHTML}
            </tbody>
          </table>

          <div class="section-title">Ledger Payment Records</div>
          <table>
            <thead>
              <tr>
                <th>Invoice/Payment ID</th>
                <th>Date</th>
                <th>Payment Method</th>
                <th style="text-align: right;">Amount</th>
              </tr>
            </thead>
            <tbody>
              ${paymentsHTML}
            </tbody>
          </table>

          <div class="footer-note">
            Thank you for being a valued business partner. For queries, contact support@smartbiz.com.
          </div>
          
          <script>
            window.onload = function() {
              window.print();
            }
          </script>
        </body>
      </html>
    `);
    printWindow.document.close();
  };

  const getFilteredPaymentsList = (cust: CalculatedCustomer) => {
    let list = [...cust.payments];

    // 1. Search Query filter
    const norm = historySearchQuery.toLowerCase().trim();
    if (norm) {
      list = list.filter(p => {
        const order = cust.orders.find(o => o.id === p.order_id);
        const orderNum = order?.order_number || '';
        const orderId = p.order_id || '';
        const inv = p.invoice_number || '';
        const ref = p.transaction_id || '';
        
        return (
          p.id.toLowerCase().includes(norm) ||
          orderId.toLowerCase().includes(norm) ||
          orderNum.toLowerCase().includes(norm) ||
          inv.toLowerCase().includes(norm) ||
          ref.toLowerCase().includes(norm)
        );
      });
    }

    // 2. Status Filter
    if (historyStatusFilter !== 'ALL') {
      list = list.filter(p => {
        const order = p.order_id ? cust.orders.find(o => o.id === p.order_id) : null;
        let paidForOrder = 0;
        let totalAmt = 0;
        if (order) {
          totalAmt = Number(order.total_amount) || 0;
          paidForOrder = cust.payments
            .filter(pm => pm.order_id === order.id && pm.status === 'COMPLETED')
            .reduce((sum, pm) => sum + Number(pm.amount), 0);
        }

        const isOverdue = p.status !== 'COMPLETED' && p.due_date && new Date(p.due_date) < new Date();

        if (historyStatusFilter === 'PAID') {
          return p.status === 'COMPLETED';
        }
        if (historyStatusFilter === 'PENDING') {
          return p.status === 'PENDING';
        }
        if (historyStatusFilter === 'PARTIAL') {
          return p.status === 'PARTIAL' || (order && paidForOrder > 0 && paidForOrder < totalAmt);
        }
        if (historyStatusFilter === 'OVERDUE') {
          return p.status === 'OVERDUE' || isOverdue;
        }
        if (historyStatusFilter === 'FAILED') {
          return p.status === 'FAILED' || p.status === 'CANCELLED';
        }
        return true;
      });
    }

    // 3. Date Range Filter
    const today = new Date();
    today.setHours(23, 59, 59, 999);

    list = list.filter(p => {
      const pDate = new Date(p.payment_date || p.created_at);

      if (historyDateFilter === 'today') {
        const start = new Date(Date.now());
        start.setHours(0, 0, 0, 0);
        return pDate >= start && pDate <= today;
      }
      if (historyDateFilter === '7days') {
        const start = new Date(Date.now() - 7 * 24 * 60 * 60 * 1000);
        start.setHours(0, 0, 0, 0);
        return pDate >= start && pDate <= today;
      }
      if (historyDateFilter === '30days') {
        const start = new Date(Date.now() - 30 * 24 * 60 * 60 * 1000);
        start.setHours(0, 0, 0, 0);
        return pDate >= start && pDate <= today;
      }
      if (historyDateFilter === '3months') {
        const start = new Date(Date.now() - 90 * 24 * 60 * 60 * 1000);
        start.setHours(0, 0, 0, 0);
        return pDate >= start && pDate <= today;
      }
      if (historyDateFilter === 'year') {
        const start = new Date(Date.now());
        start.setMonth(0);
        start.setDate(1);
        start.setHours(0, 0, 0, 0);
        return pDate >= start && pDate <= today;
      }
      if (historyDateFilter === 'custom') {
        if (historyStartDate) {
          const sd = new Date(historyStartDate);
          sd.setHours(0, 0, 0, 0);
          if (pDate < sd) return false;
        }
        if (historyEndDate) {
          const ed = new Date(historyEndDate);
          ed.setHours(23, 59, 59, 999);
          if (pDate > ed) return false;
        }
        return true;
      }
      return true;
    });

    return list.sort((a, b) => new Date(b.payment_date || b.created_at).getTime() - new Date(a.payment_date || a.created_at).getTime());
  };

  const downloadPaymentHistoryPDF = (cust: CalculatedCustomer) => {
    const doc = new jsPDF({
      orientation: 'portrait',
      unit: 'mm',
      format: 'a4'
    });

    const primaryColor: [number, number, number] = [30, 27, 75];
    const accentColor: [number, number, number] = [79, 70, 229];
    const textColor: [number, number, number] = [55, 65, 81];
    const lightGray: [number, number, number] = [243, 244, 246];

    const margin = 15;
    let yPos = 15;

    doc.setFillColor(primaryColor[0], primaryColor[1], primaryColor[2]);
    doc.rect(0, 0, 210, 8, 'F');
    yPos += 8;

    doc.setFont('helvetica', 'bold');
    doc.setFontSize(22);
    doc.setTextColor(accentColor[0], accentColor[1], accentColor[2]);
    doc.text('SMARTBIZ', margin, yPos);
    
    doc.setFont('helvetica', 'normal');
    doc.setFontSize(9);
    doc.setTextColor(107, 114, 128);
    doc.text('CUSTOMER STATEMENT of PAYMENT HISTORY', margin, yPos + 5);

    doc.setFontSize(8);
    const currentDate = new Date().toLocaleString('en-IN', { timeZone: 'Asia/Kolkata' });
    doc.text(`Generated: ${currentDate}`, 210 - margin, yPos, { align: 'right' });
    yPos += 14;

    doc.setDrawColor(229, 231, 235);
    doc.line(margin, yPos, 210 - margin, yPos);
    yPos += 6;

    doc.setFont('helvetica', 'bold');
    doc.setFontSize(10);
    doc.setTextColor(primaryColor[0], primaryColor[1], primaryColor[2]);
    doc.text('CUSTOMER PROFILE', margin, yPos);
    yPos += 6;

    doc.setFont('helvetica', 'normal');
    doc.setFontSize(9);
    doc.setTextColor(textColor[0], textColor[1], textColor[2]);
    doc.text(`Name: ${cust.name}`, margin, yPos);
    doc.text(`Customer ID: ${cust.id}`, margin, yPos + 4.5);
    doc.text(`Phone: ${cust.phone}`, margin, yPos + 9);
    doc.text(`Email: ${cust.email}`, margin, yPos + 13.5);
    
    doc.text(`AI Risk Rating: ${cust.riskLevel} (${cust.riskScore}/100)`, 120, yPos);
    doc.text(`AI Credit Rationale: ${cust.riskReason}`, 120, yPos + 4.5, { maxWidth: 75 });
    yPos += 22;

    let filterPeriodText = 'All Time';
    if (historyDateFilter === 'today') filterPeriodText = 'Today';
    else if (historyDateFilter === '7days') filterPeriodText = 'Last 7 Days';
    else if (historyDateFilter === '30days') filterPeriodText = 'Last 30 Days';
    else if (historyDateFilter === '3months') filterPeriodText = 'Last 3 Months';
    else if (historyDateFilter === 'year') filterPeriodText = 'This Year';
    else if (historyDateFilter === 'custom') {
      filterPeriodText = `Custom (${historyStartDate || 'Start'} to ${historyEndDate || 'End'})`;
    }
    
    let filterStatusText = 'All Transactions';
    if (historyStatusFilter === 'PAID') filterStatusText = 'Paid';
    else if (historyStatusFilter === 'PENDING') filterStatusText = 'Pending';
    else if (historyStatusFilter === 'PARTIAL') filterStatusText = 'Partially Paid';
    else if (historyStatusFilter === 'OVERDUE') filterStatusText = 'Overdue';
    else if (historyStatusFilter === 'FAILED') filterStatusText = 'Failed / Cancelled';

    doc.setFont('helvetica', 'bold');
    doc.setFontSize(9);
    doc.text(`Report Period: ${filterPeriodText}`, margin, yPos);
    doc.text(`Report Filter: Status: ${filterStatusText}`, 120, yPos);
    yPos += 7;

    doc.line(margin, yPos, 210 - margin, yPos);
    yPos += 6;

    doc.setFont('helvetica', 'bold');
    doc.setFontSize(10);
    doc.setTextColor(primaryColor[0], primaryColor[1], primaryColor[2]);
    doc.text('FINANCIAL MATRIX SUMMARY', margin, yPos);
    yPos += 5;

    const totalOrders = cust.orders.length;
    const totalOrderAmount = cust.orders.reduce((sum, o) => sum + (Number(o.total_amount) || 0), 0);
    const totalPaid = cust.payments
      .filter(p => p.status === 'COMPLETED')
      .reduce((sum, p) => sum + (Number(p.amount) || 0), 0);
    const outstanding = Math.max(0, totalOrderAmount - totalPaid);
    
    const todayDate = new Date();
    const totalOverdue = cust.payments
      .filter(p => p.status === 'OVERDUE' || (p.status !== 'COMPLETED' && p.due_date && new Date(p.due_date) < todayDate))
      .reduce((sum, p) => sum + (Number(p.amount) || 0), 0);

    const boxW = 35;
    const boxH = 14;
    const boxGap = 1.25;

    const drawCard = (x: number, label: string, val: string, isAccent = false) => {
      doc.setFillColor(lightGray[0], lightGray[1], lightGray[2]);
      doc.rect(x, yPos, boxW, boxH, 'F');
      if (isAccent) {
        doc.setDrawColor(accentColor[0], accentColor[1], accentColor[2]);
        doc.rect(x, yPos, boxW, boxH, 'D');
      }
      doc.setFont('helvetica', 'normal');
      doc.setFontSize(6.5);
      doc.setTextColor(107, 114, 128);
      doc.text(label.toUpperCase(), x + 2.5, yPos + 4.5);
      doc.setFont('helvetica', 'bold');
      doc.setFontSize(9.5);
      doc.setTextColor(primaryColor[0], primaryColor[1], primaryColor[2]);
      doc.text(val, x + 2.5, yPos + 10.5);
    };

    drawCard(margin, 'Total Orders', `${totalOrders}`);
    drawCard(margin + boxW + boxGap, 'Total Purchases', `₹${totalOrderAmount.toLocaleString('en-IN')}`);
    drawCard(margin + (boxW + boxGap) * 2, 'Total Paid', `₹${totalPaid.toLocaleString('en-IN')}`);
    drawCard(margin + (boxW + boxGap) * 3, 'Outstanding', `₹${outstanding.toLocaleString('en-IN')}`, true);
    drawCard(margin + (boxW + boxGap) * 4, 'Overdue Receivables', `₹${totalOverdue.toLocaleString('en-IN')}`);
    
    yPos += boxH + 8;

    doc.line(margin, yPos, 210 - margin, yPos);
    yPos += 6;

    doc.setFont('helvetica', 'bold');
    doc.setFontSize(10);
    doc.text('STATEMENT TRANSACTIONS LEDGER', margin, yPos);
    yPos += 5;

    const filteredPmts = getFilteredPaymentsList(cust);

    if (filteredPmts.length === 0) {
      doc.setFont('helvetica', 'normal');
      doc.setFontSize(9);
      doc.setTextColor(156, 163, 175);
      doc.text('No payment history available matching the selected filters for this customer.', margin, yPos + 5);
    } else {
      const tableRows = filteredPmts.map(p => {
        const order = cust.orders.find(o => o.id === p.order_id);
        const orderDateStr = order ? new Date(order.created_at).toLocaleDateString('en-IN') : '—';
        const orderAmtStr = order ? `₹${Number(order.total_amount).toLocaleString('en-IN', { minimumFractionDigits: 2 })}` : '—';
        
        let pmtDateStr = p.payment_date ? new Date(p.payment_date).toLocaleDateString('en-IN') : new Date(p.created_at).toLocaleDateString('en-IN');
        let idStr = order ? (order.order_number || order.id.slice(0, 8).toUpperCase()) : (p.invoice_number || p.id.slice(0, 8).toUpperCase());
        
        const orderPaid = order
          ? cust.payments.filter(pm => pm.order_id === order.id && pm.status === 'COMPLETED').reduce((sum, pm) => sum + Number(pm.amount), 0)
          : 0;
        const outstandingForOrder = order ? Math.max(0, Number(order.total_amount) - orderPaid) : 0;
        const outstandingStr = order ? `₹${outstandingForOrder.toLocaleString('en-IN', { minimumFractionDigits: 2 })}` : '—';

        return [
          pmtDateStr,
          idStr,
          orderDateStr,
          orderAmtStr,
          `₹${Number(p.amount).toLocaleString('en-IN', { minimumFractionDigits: 2 })}`,
          outstandingStr,
          p.payment_method || '—',
          p.status
        ];
      });

      autoTable(doc, {
        startY: yPos,
        margin: { left: margin, right: margin },
        head: [['Payment Date', 'Invoice/Order ID', 'Order Date', 'Order Amt', 'Amt Paid', 'Outstanding', 'Method', 'Status']],
        body: tableRows,
        styles: { fontSize: 8, cellPadding: 2.5 },
        headStyles: { fillColor: primaryColor, textColor: [255, 255, 255], fontStyle: 'bold' },
        alternateRowStyles: { fillColor: lightGray },
        columnStyles: {
          0: { cellWidth: 22 },
          1: { cellWidth: 25 },
          2: { cellWidth: 22 },
          3: { cellWidth: 23, halign: 'right' },
          4: { cellWidth: 23, halign: 'right' },
          5: { cellWidth: 23, halign: 'right' },
          6: { cellWidth: 22 },
          7: { cellWidth: 20 }
        },
        didDrawPage: (data) => {
          doc.setFontSize(8);
          doc.setTextColor(156, 163, 175);
          doc.text(
            `Page ${data.pageNumber}`,
            105,
            285,
            { align: 'center' }
          );
        }
      });
    }

    const formattedName = cust.name.replace(/[^a-zA-Z0-9]/g, '_');
    const yyyymmdd = new Date().toISOString().slice(0, 10);
    const filename = `${formattedName}_Payment_History_${yyyymmdd}.pdf`;
    doc.save(filename);
  };

  const [seeding, setSeeding] = useState(false);

  const handleSeedPayments = async (customerId: string) => {
    if (!profile?.business_id) return;
    const cust = customers.find(c => c.id === customerId);
    if (!cust) return;

    try {
      setSeeding(true);
      setError(null);

      const paymentsToInsert = [];
      const methods = ['UPI / Online', 'Cash', 'Bank Transfer'];
      const baseDate = new Date();

      for (let i = 0; i < 35; i++) {
        const order = cust.orders[i % cust.orders.length] || null;
        const amount = order 
          ? Math.floor((Number(order.total_amount) / (2 + Math.floor(Math.random() * 2))) * 100) / 100
          : (500 + Math.floor(Math.random() * 2000));
        
        const statusRoll = Math.random();
        let status = 'COMPLETED';
        let paymentDate: string | null = new Date(baseDate.getTime() - (i * 2 + Math.floor(Math.random() * 3)) * 24 * 60 * 60 * 1000).toISOString();
        let dueDate: string | null = null;

        if (statusRoll < 0.25) {
          status = 'PENDING';
          paymentDate = null;
          dueDate = new Date(baseDate.getTime() + (Math.floor(Math.random() * 15) + 1) * 24 * 60 * 60 * 1000).toISOString();
        } else if (statusRoll < 0.50) {
          status = 'OVERDUE';
          paymentDate = null;
          dueDate = new Date(baseDate.getTime() - (Math.floor(Math.random() * 10) + 1) * 24 * 60 * 60 * 1000).toISOString();
        } else if (statusRoll < 0.70) {
          status = 'PARTIAL';
          paymentDate = new Date(baseDate.getTime() - (i * 2) * 24 * 60 * 60 * 1000).toISOString();
          dueDate = new Date(baseDate.getTime() + (Math.floor(Math.random() * 5) + 1) * 24 * 60 * 60 * 1000).toISOString();
        }

        paymentsToInsert.push({
          business_id: profile.business_id,
          customer_id: customerId,
          order_id: order?.id || null,
          amount,
          payment_method: methods[Math.floor(Math.random() * methods.length)],
          transaction_id: 'TXN' + Math.floor(1000000000 + Math.random() * 9000000000),
          invoice_number: `INV-2026-${cust.phone ? cust.phone.slice(-3) : '000'}${i + 10}`,
          status,
          payment_date: paymentDate,
          due_date: dueDate
        });
      }

      for (const pmt of paymentsToInsert) {
        await api.post('/payments', {
          businessId: pmt.business_id,
          customerId: pmt.customer_id,
          amount: pmt.amount,
          paymentMethod: pmt.payment_method,
          transactionId: pmt.transaction_id || undefined,
          status: pmt.status,
          dueDate: pmt.due_date || undefined,
          paymentDate: pmt.payment_date || undefined,
          invoiceNumber: pmt.invoice_number || undefined
        });
      }

      await fetchCustomerFinanceData(true);
    } catch (err: any) {
      console.error('Failed to seed sample payments:', err);
      alert('Failed to seed sample payments: ' + (err.message || err));
    } finally {
      setSeeding(false);
    }
  };

  const fetchCustomerFinanceData = async (showLoadingBar = false) => {
    try {
      if (showLoadingBar || customers.length === 0) {
        setLoading(true);
      }
      setError(null);
      if (!profile?.business_id) return;

      // 1. Fetch Core Customers
      const { data: customerRows, error: custError } = await supabase
        .from('customers')
        .select('*')
        .eq('business_id', profile.business_id);

      if (custError) {
        console.error('Customer fetch error details:', custError);
        throw new Error('CUST_ERR');
      }

      if (!customerRows || customerRows.length === 0) {
        setCustomers([]);
        setLoading(false);
        return;
      }

      // 2. Fetch Orders
      const { data: orderRows, error: orderError } = await supabase
        .from('orders')
        .select('*')
        .eq('business_id', profile.business_id);

      if (orderError) {
        console.error('Orders fetch error details:', orderError);
        throw new Error('ORDER_ERR');
      }

      // 3. Fetch Payments
      const { data: paymentRows, error: paymentError } = await supabase
        .from('customer_payments')
        .select('*')
        .eq('business_id', profile.business_id);

      if (paymentError) {
        console.error('Payments fetch error details:', paymentError);
        throw new Error('PAYMENT_ERR');
      }

      const ordersList: OrderData[] = orderRows || [];
      const paymentsList: PaymentData[] = paymentRows || [];
      const today = new Date();

      // Helper to identify overdue payments
      const isOverduePayment = (p: PaymentData) => {
        if (p.status === 'COMPLETED') return false;
        if (p.status === 'OVERDUE') return true;
        if (p.due_date) {
          return new Date(p.due_date) < today;
        }
        return false;
      };

      // 4. Map and Calculate Customer metrics
      const calculated: CalculatedCustomer[] = customerRows.map((c: any) => {
        const custOrders = ordersList.filter(o => o.customer_id === c.id && o.status !== 'CANCELLED');
        const custPayments = paymentsList.filter(p => p.customer_id === c.id);
        const completedPayments = custPayments.filter(p => p.status === 'COMPLETED');
        const pendingPayments = custPayments.filter(p => p.status !== 'COMPLETED');

        const totalPurchases = custOrders.reduce((sum, o) => sum + (Number(o.total_amount) || 0), 0);
        const totalPaid = completedPayments.reduce((sum, p) => sum + (Number(p.amount) || 0), 0);
        
        // Outstanding is dynamic: purchases minus total paid
        const outstanding = Math.max(0, totalPurchases - totalPaid);

        // Overdue details
        const overduePayments = pendingPayments.filter(p => isOverduePayment(p));
        const overdueAmount = overduePayments.reduce((sum, p) => sum + (Number(p.amount) || 0), 0);
        const overdueCount = overduePayments.length;

        // Custom Rule-Based Risk Assessment
        let riskScore = 90; // Default base credit score for healthy client
        let riskLevel: 'LOW' | 'MEDIUM' | 'HIGH' = 'LOW';
        let riskReason = 'Healthy payment record and zero outstanding dues.';

        if (custOrders.length > 0) {
          // Calculate payment recovery rate
          const recoveryRate = totalPurchases > 0 ? (totalPaid / totalPurchases) * 100 : 100;
          
          if (overdueAmount > 0) {
            // Significant deduction for active overdue dues
            riskScore -= Math.min(45, Math.floor((overdueAmount / totalPurchases) * 45));
            riskScore -= Math.min(25, overdueCount * 8);
          }
          
          // Outstanding balance ratio deduction
          if (outstanding > 0 && totalPurchases > 0) {
            const ratio = outstanding / totalPurchases;
            riskScore -= Math.floor(ratio * 20);
          }

          // Credit size penalty
          if (outstanding > 5000) {
            riskScore -= 15;
          } else if (outstanding > 2000) {
            riskScore -= 5;
          }

          // Recovery efficiency adjustments
          if (recoveryRate < 25) {
            riskScore -= 20;
          } else if (recoveryRate < 60) {
            riskScore -= 10;
          } else if (recoveryRate >= 90) {
            riskScore += 10;
          }

          // Capping bounds
          riskScore = Math.max(10, Math.min(100, riskScore));
        } else {
          riskScore = 80;
          riskReason = 'No purchase transactions recorded.';
        }

        if (riskScore < 50) {
          riskLevel = 'HIGH';
          riskReason = overdueAmount > 0 
            ? `₹${overdueAmount.toFixed(2)} overdue across ${overdueCount} ledger balance(s).`
            : `High outstanding credit dues (₹${outstanding.toFixed(2)}) with low payment rate.`;
        } else if (riskScore < 80) {
          riskLevel = 'MEDIUM';
          riskReason = outstanding > 0 
            ? `₹${outstanding.toFixed(2)} active pending balance; no overdue records.`
            : 'Minimal order history or slight payment delays.';
        } else {
          riskLevel = 'LOW';
          riskReason = 'Healthy payment record and zero outstanding dues.';
        }

        return {
          id: c.id,
          name: c.name,
          phone: c.phone || 'No phone',
          email: c.email || 'No email',
          credit_balance: Number(c.credit_balance) || 0,
          totalPurchases,
          totalPaid,
          outstanding,
          overdueAmount,
          overdueCount,
          orderCount: custOrders.length,
          riskScore,
          riskLevel,
          riskReason,
          orders: custOrders,
          payments: custPayments
        };
      });

      setCustomers(calculated);
    } catch (err) {
      console.error('Failed to load customer finance data:', err);
      setError('Unable to load customer finance data. Please try again.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (!profile?.business_id) return;
    
    fetchCustomerFinanceData(true);

    const channel = supabase.channel('customer_finance_updates')
      .on('postgres_changes', { event: '*', schema: 'public', table: 'customers' }, () => {
        fetchCustomerFinanceData(false);
      })
      .on('postgres_changes', { event: '*', schema: 'public', table: 'orders' }, () => {
        fetchCustomerFinanceData(false);
      })
      .on('postgres_changes', { event: '*', schema: 'public', table: 'customer_payments' }, () => {
        fetchCustomerFinanceData(false);
      })
      .on('postgres_changes', { event: '*', schema: 'public', table: 'payment_reminders' }, () => {
        fetchCustomerFinanceData(false);
      })
      .subscribe();

    return () => {
      supabase.removeChannel(channel);
    };
  }, [profile]);

  // Aggregate Metrics over all customers
  const totalOutstanding = customers.reduce((sum, c) => sum + c.outstanding, 0);
  const totalOverdue = customers.reduce((sum, c) => sum + c.overdueAmount, 0);
  const totalPaidSum = customers.reduce((sum, c) => sum + c.totalPaid, 0);
  const totalDueSum = totalPaidSum + totalOutstanding;
  
  const collectionEfficiency = totalDueSum > 0 
    ? (totalPaidSum / totalDueSum) * 100 
    : 100;

  const highRiskCount = customers.filter(c => c.riskLevel === 'HIGH').length;

  // Search logic
  const getFilteredCustomers = () => {
    return customers.filter(c => {
      // 1. Search Query
      const normQuery = searchQuery.toLowerCase().trim();
      const matchesSearch = 
        !normQuery ||
        c.name.toLowerCase().includes(normQuery) ||
        c.id.toLowerCase().includes(normQuery) ||
        (c.phone && c.phone.includes(normQuery)) ||
        (c.email && c.email.toLowerCase().includes(normQuery)) ||
        c.orders.some(o => o.id.toLowerCase().includes(normQuery)) ||
        c.payments.some(p => p.id.toLowerCase().includes(normQuery) || (p.invoice_number && p.invoice_number.toLowerCase().includes(normQuery)));

      if (!matchesSearch) return false;

      // 2. Status Filters
      if (statusFilter === 'PENDING') return c.outstanding > 0;
      if (statusFilter === 'OVERDUE') return c.overdueAmount > 0;
      if (statusFilter === 'PAID') return c.outstanding === 0 && c.orderCount > 0;

      return true;
    });
  };

  const filtered = getFilteredCustomers();

  // Selected customer for modal
  const selectedCustomer = customers.find(c => c.id === selectedCustomerId);

  const getRiskBadgeColor = (level: string) => {
    switch (level) {
      case 'HIGH': return 'bg-red-50 text-red-700 border-red-200';
      case 'MEDIUM': return 'bg-amber-50 text-amber-700 border-amber-200';
      default: return 'bg-emerald-50 text-emerald-700 border-emerald-200';
    }
  };

  // Compile global transaction history
  const getGlobalHistory = () => {
    const list: Array<{
      id: string;
      customerName: string;
      date: string;
      type: 'ORDER' | 'PAYMENT';
      refId: string;
      amount: number;
      status: string;
      due_date?: string | null;
    }> = [];

    customers.forEach(c => {
      // Add orders
      c.orders.forEach(o => {
        list.push({
          id: `order-${o.id}`,
          customerName: c.name,
          date: o.created_at,
          type: 'ORDER',
          refId: o.id.slice(0, 8).toUpperCase(),
          amount: o.total_amount,
          status: o.status
        });
      });

      // Add payments
      c.payments.forEach(p => {
        list.push({
          id: `pmt-${p.id}`,
          customerName: c.name,
          date: p.payment_date || p.created_at,
          type: 'PAYMENT',
          refId: (p.invoice_number || p.id).slice(0, 8).toUpperCase(),
          amount: p.amount,
          status: p.status,
          due_date: p.due_date
        });
      });
    });

    return list.sort((a, b) => new Date(b.date).getTime() - new Date(a.date).getTime());
  };

  // Compile all pending payments and unpaid orders
  const getGlobalPending = () => {
    const list: Array<{
      id: string;
      customerId: string;
      customerName: string;
      customerPhone: string;
      invoice: string;
      amount: number;
      due_date: string | null;
      created_at: string;
      outstandingAmount: number;
    }> = [];

    const today = new Date();

    customers.forEach(c => {
      // 1. Process orders to find outstanding balances
      c.orders.forEach(o => {
        const orderPmts = c.payments.filter(p => p.order_id === o.id);
        const paidAmount = orderPmts
          .filter(p => p.status === 'COMPLETED')
          .reduce((sum, p) => sum + (Number(p.amount) || 0), 0);
        
        const outstandingAmount = Math.max(0, (Number(o.total_amount) || 0) - paidAmount);

        // Find if there is an active pending/overdue payment record for this order
        const activePmt = orderPmts.find(p => p.status !== 'COMPLETED');
        const due_date = activePmt?.due_date || null;

        list.push({
          id: `order-${o.id}`,
          customerId: c.id,
          customerName: c.name,
          customerPhone: c.phone || '',
          invoice: o.order_number || o.id.slice(0, 8).toUpperCase(),
          amount: Number(o.total_amount),
          due_date,
          created_at: o.created_at,
          outstandingAmount
        });
      });

      // 2. Process payments that are standalone (no order_id) and not completed
      c.payments.forEach(p => {
        if (!p.order_id) {
          const outstandingAmount = p.status === 'COMPLETED' ? 0 : Number(p.amount);
          list.push({
            id: `pmt-${p.id}`,
            customerId: c.id,
            customerName: c.name,
            customerPhone: c.phone || '',
            invoice: p.invoice_number || p.id.slice(0, 8).toUpperCase(),
            amount: Number(p.amount),
            due_date: p.due_date,
            created_at: p.created_at,
            outstandingAmount
          });
        }
      });
    });

    // 3. Apply standard filters (statusFilter) on pending dues view
    const filteredList = list.filter(row => {
      if (statusFilter === 'PENDING') {
        return row.outstandingAmount > 0;
      }
      if (statusFilter === 'OVERDUE') {
        if (row.outstandingAmount <= 0) return false;
        if (!row.due_date) return false;
        return new Date(row.due_date) < today;
      }
      if (statusFilter === 'PAID') {
        return row.outstandingAmount <= 0;
      }
      // 'ALL' shows all finance records
      return true;
    });

    // 4. Sort by due_date (earliest first, null/no due date at the end)
    return filteredList.sort((a, b) => {
      if (!a.due_date && !b.due_date) return new Date(b.created_at).getTime() - new Date(a.created_at).getTime();
      if (!a.due_date) return 1;
      if (!b.due_date) return -1;
      return new Date(a.due_date).getTime() - new Date(b.due_date).getTime();
    });
  };

  // Helper for overdue days
  const getDaysRemainingText = (dueDateStr: string | null) => {
    if (!dueDateStr) return { text: 'No due date', overdue: false };
    const due = new Date(dueDateStr);
    const today = new Date();
    const diffTime = due.getTime() - today.getTime();
    const diffDays = Math.ceil(diffTime / (1000 * 60 * 60 * 24));

    if (diffDays < 0) {
      return { text: `${Math.abs(diffDays)} days overdue`, overdue: true };
    } else if (diffDays === 0) {
      return { text: 'Due today', overdue: true };
    } else {
      return { text: `${diffDays} days remaining`, overdue: false };
    }
  };

  if (loading && customers.length === 0) {
    return (
      <div className="flex justify-center h-64 items-center">
        <div className="flex flex-col items-center space-y-2">
          <Loader2 className="animate-spin h-8 w-8 text-indigo-600" />
          <span className="text-sm text-gray-500">Loading customer finance data...</span>
        </div>
      </div>
    );
  }

  if (error) {
    return (
      <div className="flex flex-col items-center justify-center p-8 bg-red-50 border border-red-200 rounded-xl max-w-lg mx-auto mt-12 space-y-4">
        <AlertCircle className="h-12 w-12 text-red-650" />
        <h3 className="text-lg font-semibold text-red-850">Connection Failed</h3>
        <p className="text-sm text-red-600 text-center">{error}</p>
        <button
          onClick={() => fetchCustomerFinanceData(true)}
          className="flex items-center space-x-2 px-4 py-2 bg-red-600 text-white rounded-lg hover:bg-red-700 transition"
        >
          <RefreshCw className="h-4 w-4" />
          <span>Retry Connection</span>
        </button>
      </div>
    );
  }

  // Render customer payment history view
  if (historyCustomerId) {
    const cust = customers.find(c => c.id === historyCustomerId);
    if (!cust) {
      return (
        <div className="p-8 text-center bg-white border rounded-xl shadow-sm">
          <p className="text-gray-500">Customer not found.</p>
          <button 
            onClick={() => setHistoryCustomerId(null)}
            className="mt-4 px-4 py-2 bg-indigo-600 text-white rounded-lg hover:bg-indigo-700 transition"
          >
            Go Back
          </button>
        </div>
      );
    }

    const totalOrders = cust.orders.length;
    const totalOrderAmount = cust.orders.reduce((sum, o) => sum + (Number(o.total_amount) || 0), 0);
    const totalPaid = cust.payments
      .filter(p => p.status === 'COMPLETED')
      .reduce((sum, p) => sum + (Number(p.amount) || 0), 0);
    const outstanding = Math.max(0, totalOrderAmount - totalPaid);
    
    const todayDate = new Date();
    const totalOverdue = cust.payments
      .filter(p => p.status === 'OVERDUE' || (p.status !== 'COMPLETED' && p.due_date && new Date(p.due_date) < todayDate))
      .reduce((sum, p) => sum + (Number(p.amount) || 0), 0);

    const recoveryEfficiency = totalOrderAmount > 0 
      ? (totalPaid / totalOrderAmount) * 105 
      : 100;

    const filteredHistoryPmts = getFilteredPaymentsList(cust);

    return (
      <div className="space-y-6">
        {/* Back navigation & PDF Download */}
        <div className="flex flex-col sm:flex-row justify-between items-start sm:items-center gap-4 bg-white p-4 rounded-xl border shadow-sm">
          <button
            onClick={() => {
              setHistoryCustomerId(null);
              setHistorySearchQuery('');
              setHistoryStatusFilter('ALL');
              setHistoryDateFilter('all');
              setHistoryStartDate('');
              setHistoryEndDate('');
            }}
            className="inline-flex items-center space-x-2 text-sm font-semibold text-gray-600 hover:text-indigo-600 transition"
          >
            <ArrowLeft className="h-4 w-4" />
            <span>Back to Dashboard</span>
          </button>
          
          <div className="flex space-x-3 w-full sm:w-auto">
            <button
              onClick={() => handleSeedPayments(cust.id)}
              disabled={seeding}
              className="inline-flex items-center justify-center space-x-2 px-4 py-2 bg-indigo-600 hover:bg-indigo-750 text-white rounded-lg text-sm font-semibold shadow-sm transition w-full sm:w-auto disabled:opacity-50"
            >
              {seeding ? (
                <>
                  <Loader2 className="animate-spin h-4 w-4" />
                  <span>Seeding...</span>
                </>
              ) : (
                <>
                  <RefreshCw className="h-4 w-4" />
                  <span>Seed More Payments</span>
                </>
              )}
            </button>
            
            <button
              onClick={() => downloadPaymentHistoryPDF(cust)}
              disabled={cust.payments.length === 0}
              className={`inline-flex items-center justify-center space-x-2 px-4 py-2 rounded-lg text-sm font-semibold shadow-sm transition w-full sm:w-auto ${
                cust.payments.length === 0 
                  ? 'bg-gray-100 text-gray-400 cursor-not-allowed border border-gray-200' 
                  : 'bg-indigo-600 hover:bg-indigo-700 text-white hover:shadow'
              }`}
            >
              <Download className="h-4 w-4" />
              <span>Download Payment History PDF</span>
            </button>
          </div>
        </div>

        {/* Customer Header card */}
        <div className="bg-white p-6 rounded-xl border shadow-sm grid grid-cols-1 md:grid-cols-3 gap-6">
          <div className="md:col-span-2 space-y-2">
            <div className="flex items-center space-x-3">
              <h2 className="text-xl font-bold text-gray-900">{cust.name}</h2>
              <span className={`inline-flex items-center px-2 py-0.5 rounded-full text-xs font-bold border ${getRiskBadgeColor(cust.riskLevel)}`}>
                {cust.riskLevel} RISK
              </span>
            </div>
            <p className="text-xs text-gray-400 font-mono">Customer ID: {cust.id}</p>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 text-xs text-gray-500 pt-1">
              <p className="flex items-center"><Phone className="h-3.5 w-3.5 text-gray-405 mr-1.5" /> Phone: {cust.phone}</p>
              <p className="flex items-center"><Mail className="h-3.5 w-3.5 text-gray-405 mr-1.5" /> Email: {cust.email}</p>
            </div>
          </div>
          <div className="bg-gray-50 p-4 rounded-xl border border-gray-100 flex flex-col justify-center">
            <span className="text-xxs font-bold text-gray-400 uppercase tracking-wider block">AI Risk Assessment</span>
            <div className="flex items-center space-x-2 mt-1">
              <span className="text-lg font-extrabold text-indigo-900">{cust.riskScore} / 100</span>
              <span className="text-xs text-gray-500 font-medium">(Credit Health)</span>
            </div>
            <p className="text-xxs text-gray-400 mt-1.5 leading-tight">{cust.riskReason}</p>
          </div>
        </div>

        {/* Financial KPI stats */}
        <div className="grid grid-cols-2 lg:grid-cols-5 gap-4">
          <div className="bg-white p-4 rounded-xl border shadow-sm">
            <span className="text-xxs font-bold text-gray-400 uppercase tracking-wide block">Total Purchases</span>
            <span className="text-lg font-extrabold text-gray-900 block mt-1">₹{totalOrderAmount.toLocaleString('en-IN')}</span>
            <span className="text-xxs text-gray-400 block mt-0.5">{totalOrders} Orders registered</span>
          </div>
          <div className="bg-white p-4 rounded-xl border shadow-sm">
            <span className="text-xxs font-bold text-gray-400 uppercase tracking-wide block">Paid Amount</span>
            <span className="text-lg font-extrabold text-emerald-600 block mt-1">₹{totalPaid.toLocaleString('en-IN')}</span>
            <span className="text-xxs text-emerald-500 font-medium block mt-0.5">Fully Settled</span>
          </div>
          <div className="bg-white p-4 rounded-xl border shadow-sm">
            <span className="text-xxs font-bold text-gray-400 uppercase tracking-wide block">Outstanding</span>
            <span className="text-lg font-extrabold text-indigo-600 block mt-1">₹{outstanding.toLocaleString('en-IN')}</span>
            <span className="text-xxs text-gray-400 block mt-0.5">Dynamic Balance</span>
          </div>
          <div className="bg-white p-4 rounded-xl border shadow-sm">
            <span className="text-xxs font-bold text-gray-400 uppercase tracking-wide block">Overdue Amount</span>
            <span className={`text-lg font-extrabold block mt-1 ${totalOverdue > 0 ? 'text-rose-600' : 'text-gray-400'}`}>
              ₹{totalOverdue.toLocaleString('en-IN')}
            </span>
            <span className="text-xxs text-gray-400 block mt-0.5 font-medium">Past Due Date</span>
          </div>
          <div className="bg-white p-4 rounded-xl border shadow-sm col-span-2 lg:col-span-1">
            <span className="text-xxs font-bold text-gray-400 uppercase tracking-wide block">Recovery Efficiency</span>
            <span className="text-lg font-extrabold text-emerald-700 block mt-1">{recoveryEfficiency.toFixed(1)}%</span>
            <div className="w-full bg-gray-200 rounded-full h-1 mt-1.5">
              <div className="bg-emerald-500 h-1 rounded-full" style={{ width: `${Math.min(100, recoveryEfficiency)}%` }} />
            </div>
          </div>
        </div>

        {/* Table Filters Toolbar */}
        <div className="bg-white p-4 rounded-xl border shadow-sm space-y-4">
          <div className="flex flex-col lg:flex-row gap-4 justify-between items-start lg:items-center">
            {/* Search */}
            <div className="relative max-w-sm w-full">
              <span className="absolute inset-y-0 left-0 pl-3 flex items-center pointer-events-none text-gray-400">
                <Search className="h-4 w-4" />
              </span>
              <input
                type="text"
                placeholder="Search by invoice, order, tx ref..."
                className="block w-full pl-9 pr-3 py-2 border border-gray-300 rounded-lg shadow-sm focus:outline-none focus:ring-indigo-500 focus:border-indigo-500 text-sm bg-white"
                value={historySearchQuery}
                onChange={(e) => setHistorySearchQuery(e.target.value)}
              />
            </div>

            {/* Date Filters */}
            <div className="flex flex-wrap items-center gap-3 w-full lg:w-auto">
              <div className="flex items-center space-x-2 w-full sm:w-auto">
                <Calendar className="h-4 w-4 text-gray-400 shrink-0" />
                <select
                  value={historyDateFilter}
                  onChange={(e) => setHistoryDateFilter(e.target.value as any)}
                  className="block w-full py-1.5 px-3 border border-gray-300 bg-white rounded-lg shadow-sm focus:outline-none focus:ring-indigo-500 focus:border-indigo-500 text-sm"
                >
                  <option value="all">All Dates</option>
                  <option value="today">Today</option>
                  <option value="7days">Last 7 Days</option>
                  <option value="30days">Last 30 Days</option>
                  <option value="3months">Last 3 Months</option>
                  <option value="year">This Year</option>
                  <option value="custom">Custom Date Range</option>
                </select>
              </div>

              {historyDateFilter === 'custom' && (
                <div className="flex items-center space-x-2">
                  <input
                    type="date"
                    value={historyStartDate}
                    onChange={(e) => setHistoryStartDate(e.target.value)}
                    className="block py-1.5 px-2 border border-gray-300 rounded-lg text-xs bg-white text-gray-700"
                  />
                  <span className="text-gray-400">to</span>
                  <input
                    type="date"
                    value={historyEndDate}
                    onChange={(e) => setHistoryEndDate(e.target.value)}
                    className="block py-1.5 px-2 border border-gray-300 rounded-lg text-xs bg-white text-gray-700"
                  />
                </div>
              )}
            </div>
          </div>

          {/* Status filter tabs */}
          <div className="flex overflow-x-auto pb-1 gap-2 border-t pt-3">
            {[
              { id: 'ALL', label: 'All Payments' },
              { id: 'PAID', label: 'Completed' },
              { id: 'PENDING', label: 'Pending' },
              { id: 'PARTIAL', label: 'Partially Paid' },
              { id: 'OVERDUE', label: 'Overdue' },
              { id: 'FAILED', label: 'Failed / Cancelled' }
            ].map(f => (
              <button
                key={f.id}
                onClick={() => setHistoryStatusFilter(f.id as any)}
                className={`px-3 py-1.5 text-xs font-semibold rounded-full border transition-all whitespace-nowrap ${
                  historyStatusFilter === f.id
                    ? 'bg-indigo-600 border-indigo-600 text-white shadow-sm'
                    : 'bg-white border-gray-300 text-gray-700 hover:bg-gray-50'
                }`}
              >
                {f.label}
              </button>
            ))}
          </div>
        </div>

        {/* Ledger Table */}
        <div className="bg-white border rounded-xl shadow-sm overflow-hidden">
          {cust.payments.length === 0 ? (
            <div className="flex flex-col items-center justify-center p-12 text-center">
              <FileText className="h-10 w-10 text-gray-400 mb-2" />
              <h3 className="font-semibold text-gray-700">No payment history available</h3>
              <p className="text-sm text-gray-400 mt-1 max-w-sm">
                There are no invoices, payments, or receivables recorded for this customer in the database.
              </p>
              <button
                onClick={() => handleSeedPayments(cust.id)}
                disabled={seeding}
                className="mt-4 px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg text-sm font-semibold transition shadow-sm hover:shadow disabled:opacity-50 inline-flex items-center space-x-2"
              >
                {seeding ? (
                  <>
                    <Loader2 className="animate-spin h-4 w-4" />
                    <span>Seeding...</span>
                  </>
                ) : (
                  <span>Seed Test Payments</span>
                )}
              </button>
            </div>
          ) : filteredHistoryPmts.length === 0 ? (
            <div className="flex flex-col items-center justify-center p-12 text-center">
              <Search className="h-10 w-10 text-gray-405 mb-2" />
              <h3 className="font-semibold text-gray-700">No matching payments found</h3>
              <p className="text-sm text-gray-400 mt-1">Try resetting your date ranges, status filters, or search keywords.</p>
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="min-w-full divide-y divide-gray-200">
                <thead className="bg-gray-50">
                  <tr>
                    <th className="px-5 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider">Payment Date</th>
                    <th className="px-5 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider">Invoice/Order ID</th>
                    <th className="px-5 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider">Order Date</th>
                    <th className="px-5 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider">Order Amount</th>
                    <th className="px-5 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider">Amount Paid</th>
                    <th className="px-5 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider">Outstanding</th>
                    <th className="px-5 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider">Method</th>
                    <th className="px-5 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider">Status</th>
                    <th className="px-5 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider">Reference</th>
                  </tr>
                </thead>
                <tbody className="bg-white divide-y divide-gray-200 text-sm">
                  {filteredHistoryPmts.map(p => {
                    const order = cust.orders.find(o => o.id === p.order_id);
                    const orderDateStr = order ? new Date(order.created_at).toLocaleDateString('en-IN', { dateStyle: 'medium' }) : '—';
                    const orderAmtStr = order ? `₹${Number(order.total_amount).toLocaleString('en-IN', { minimumFractionDigits: 2 })}` : '—';
                    
                    const orderPaid = order
                      ? cust.payments.filter(pm => pm.order_id === order.id && pm.status === 'COMPLETED').reduce((sum, pm) => sum + Number(pm.amount), 0)
                      : 0;
                    const outstandingForOrder = order ? Math.max(0, Number(order.total_amount) - orderPaid) : 0;
                    const outstandingStr = order ? `₹${outstandingForOrder.toLocaleString('en-IN', { minimumFractionDigits: 2 })}` : '—';

                    return (
                      <tr key={p.id} className="hover:bg-gray-50 transition duration-150">
                        <td className="px-5 py-4 whitespace-nowrap text-xs text-gray-500">
                          {p.payment_date ? new Date(p.payment_date).toLocaleDateString('en-IN', { dateStyle: 'medium' }) : new Date(p.created_at).toLocaleDateString('en-IN', { dateStyle: 'medium' })}
                        </td>
                        <td className="px-5 py-4 whitespace-nowrap font-mono text-xs font-semibold text-gray-800">
                          {order ? (order.order_number || order.id.slice(0, 8).toUpperCase()) : (p.invoice_number || p.id.slice(0, 8).toUpperCase())}
                        </td>
                        <td className="px-5 py-4 whitespace-nowrap text-xs text-gray-500">{orderDateStr}</td>
                        <td className="px-5 py-4 whitespace-nowrap text-xs font-medium text-gray-900">{orderAmtStr}</td>
                        <td className="px-5 py-4 whitespace-nowrap text-xs font-bold text-emerald-750">
                          ₹{Number(p.amount).toLocaleString('en-IN', { minimumFractionDigits: 2 })}
                        </td>
                        <td className="px-5 py-4 whitespace-nowrap text-xs font-semibold text-indigo-900">{outstandingStr}</td>
                        <td className="px-5 py-4 whitespace-nowrap text-xs text-gray-500">{p.payment_method}</td>
                        <td className="px-5 py-4 whitespace-nowrap">
                          <span className={`inline-flex px-2 py-0.5 text-xxs font-bold rounded-full ${
                            p.status === 'COMPLETED'
                              ? 'bg-green-50 text-green-700 border border-green-200'
                              : p.status === 'PENDING'
                              ? 'bg-amber-50 text-amber-700 border border-amber-200'
                              : p.status === 'PARTIAL'
                              ? 'bg-purple-50 text-purple-700 border border-purple-200'
                              : p.status === 'OVERDUE'
                              ? 'bg-rose-50 text-rose-700 border border-rose-200'
                              : 'bg-gray-100 text-gray-600 border border-gray-200'
                          }`}>
                            {p.status}
                          </span>
                        </td>
                        <td className="px-5 py-4 whitespace-nowrap font-mono text-xxs text-gray-400">
                          {p.transaction_id || '—'}
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      {/* Title Header */}
      <div className="flex flex-col sm:flex-row justify-between items-start sm:items-center space-y-4 sm:space-y-0">
        <div>
          <h1 className="text-2xl font-extrabold text-gray-900 tracking-tight">Customer Finance & AI Risk Analysis</h1>
          <p className="text-sm text-gray-500 mt-1">Real-time receivables monitoring, credit scoring, metrics audit, and transaction ledgers.</p>
        </div>
        <button
          onClick={() => fetchCustomerFinanceData(true)}
          className="inline-flex items-center space-x-2 px-4 py-2 border border-gray-300 rounded-lg bg-white hover:bg-gray-50 text-gray-700 text-sm font-medium transition shadow-sm"
        >
          <RefreshCw className="h-4 w-4 text-gray-500" />
          <span>Refresh Data</span>
        </button>
      </div>

      {/* KPI Stats Cards */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-white p-6 rounded-xl border shadow-sm flex items-center space-x-4">
          <div className="p-3 bg-indigo-50 text-indigo-600 rounded-lg">
            <Users className="h-6 w-6" />
          </div>
          <div>
            <p className="text-sm font-medium text-gray-500">Active Ledger Clients</p>
            <p className="text-2xl font-bold text-gray-900">{customers.length}</p>
          </div>
        </div>

        <div className="bg-white p-6 rounded-xl border shadow-sm flex items-center space-x-4">
          <div className="p-3 bg-red-50 text-red-600 rounded-lg">
            <ShieldAlert className="h-6 w-6" />
          </div>
          <div>
            <p className="text-sm font-medium text-gray-500">High Risk Accounts</p>
            <p className="text-2xl font-bold text-gray-900">{highRiskCount}</p>
          </div>
        </div>

        <div className="bg-white p-6 rounded-xl border shadow-sm flex items-center space-x-4">
          <div className="p-3 bg-rose-50 text-rose-600 rounded-lg">
            <Wallet className="h-6 w-6" />
          </div>
          <div className="flex-1">
            <p className="text-sm font-medium text-gray-500">Total Outstanding</p>
            <p className="text-2xl font-bold text-gray-900">₹{totalOutstanding.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}</p>
            {totalOverdue > 0 && (
              <span className="text-xs text-rose-600 font-semibold">₹{totalOverdue.toLocaleString('en-IN')} Overdue</span>
            )}
          </div>
        </div>

        <div className="bg-white p-6 rounded-xl border shadow-sm flex items-center space-x-4">
          <div className="p-3 bg-emerald-50 text-emerald-600 rounded-lg">
            <TrendingUp className="h-6 w-6" />
          </div>
          <div className="flex-1">
            <p className="text-sm font-medium text-gray-500">Recovery Efficiency</p>
            <p className="text-2xl font-bold text-gray-900">{collectionEfficiency.toFixed(1)}%</p>
            <div className="w-full bg-gray-200 rounded-full h-1.5 mt-1.5">
              <div 
                className="bg-emerald-500 h-1.5 rounded-full" 
                style={{ width: `${Math.min(100, collectionEfficiency)}%` }} 
              />
            </div>
          </div>
        </div>
      </div>

      {/* Tabs list selector */}
      <div className="border-b border-gray-200">
        <nav className="flex flex-wrap -mb-px space-x-8" aria-label="Tabs">
          {[
            { id: 'customers', label: 'Customer Profiles' },
            { id: 'history', label: 'Transaction History' },
            { id: 'pending', label: 'Pending Dues' },
            { id: 'risk', label: 'AI Risk Profiles' },
            { id: 'analytics', label: 'Ledger Analytics' }
          ].map((tab) => (
            <button
              key={tab.id}
              onClick={() => setActiveTab(tab.id as any)}
              className={`pb-4 px-1 border-b-2 font-medium text-sm transition-all whitespace-nowrap ${
                activeTab === tab.id
                  ? 'border-indigo-600 text-indigo-600'
                  : 'border-transparent text-gray-500 hover:text-gray-700 hover:border-gray-300'
              }`}
            >
              {tab.label}
            </button>
          ))}
        </nav>
      </div>

      {/* Toolbar */}
      {activeTab !== 'analytics' && (
        <div className="flex flex-col md:flex-row md:items-center md:justify-between gap-4">
          <div className="relative max-w-md w-full">
            <span className="absolute inset-y-0 left-0 pl-3 flex items-center pointer-events-none text-gray-400">
              <Search className="h-4 w-4" />
            </span>
            <input
              type="text"
              className="block w-full pl-9 pr-3 py-2 border border-gray-300 rounded-lg shadow-sm focus:outline-none focus:ring-indigo-500 focus:border-indigo-500 text-sm bg-white"
              placeholder="Search by client, ID, invoice, phone, order..."
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
            />
          </div>

          <div className="flex items-center space-x-1 overflow-x-auto py-1">
            {[
              { id: 'ALL', label: 'All Clients' },
              { id: 'PENDING', label: 'Active Pending' },
              { id: 'OVERDUE', label: 'Genuinely Overdue' },
              { id: 'PAID', label: 'Fully Settled' }
            ].map(c => (
              <button
                key={c.id}
                onClick={() => setStatusFilter(c.id as any)}
                className={`px-3 py-1.5 text-xs font-semibold rounded-full border transition-all whitespace-nowrap ${
                  statusFilter === c.id
                    ? 'bg-indigo-600 border-indigo-600 text-white shadow-sm'
                    : 'bg-white border-gray-300 text-gray-700 hover:bg-gray-50'
                }`}
              >
                {c.label}
              </button>
            ))}
          </div>
        </div>
      )}

      {/* Main Tab Content */}
      <div className="bg-white border rounded-xl shadow-sm overflow-hidden min-h-[300px]">
        {customers.length === 0 ? (
          <div className="flex flex-col items-center justify-center p-12 text-center">
            <Wallet className="h-10 w-10 text-gray-400 mb-2" />
            <h3 className="font-semibold text-gray-700">No customer finance data available</h3>
            <p className="text-sm text-gray-400 mt-1">There are no operational customers or invoices configured in your account database.</p>
          </div>
        ) : filtered.length === 0 ? (
          <div className="flex flex-col items-center justify-center p-12 text-center">
            <Search className="h-10 w-10 text-gray-400 mb-2" />
            <h3 className="font-semibold text-gray-700">No matching customers found</h3>
            <p className="text-sm text-gray-400 mt-1">Try adjusting your filters or refining your keyword searches.</p>
          </div>
        ) : (
          <>
            {/* 1. CUSTOMER PROFILES TAB */}
            {activeTab === 'customers' && (
              <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6 p-6 bg-gray-50/50">
                {filtered.map(c => (
                  <div 
                    key={c.id} 
                    onClick={() => setSelectedCustomerId(c.id)}
                    className="bg-white p-5 rounded-xl border border-gray-200 shadow-sm hover:shadow-md hover:border-indigo-200 transition duration-150 cursor-pointer flex flex-col justify-between"
                  >
                    <div>
                      <div className="flex justify-between items-start mb-3">
                        <div>
                          <h3 className="font-bold text-gray-900 text-base">{c.name}</h3>
                          <span className="text-xs text-gray-400 block mt-0.5">ID: {c.id.slice(0, 8).toUpperCase()}</span>
                        </div>
                        <span className={`inline-flex items-center px-2 py-0.5 rounded-full text-xs font-bold border ${getRiskBadgeColor(c.riskLevel)}`}>
                          {c.riskLevel} RISK
                        </span>
                      </div>
                      
                      <div className="text-xs text-gray-500 space-y-1 mb-4">
                        <div className="flex items-center"><Phone className="h-3 w-3 mr-1 text-gray-400" /> {c.phone}</div>
                        <div className="flex items-center"><Mail className="h-3 w-3 mr-1 text-gray-400" /> {c.email}</div>
                      </div>
                    </div>

                    <div className="border-t border-gray-100 pt-3 mt-2 grid grid-cols-2 gap-2 text-xs">
                      <div>
                        <span className="text-gray-400 block">Total Settled</span>
                        <span className="font-bold text-gray-900">₹{c.totalPaid.toLocaleString('en-IN')}</span>
                      </div>
                      <div>
                        <span className="text-gray-400 block">Outstanding</span>
                        <span className={`font-bold ${c.outstanding > 0 ? 'text-indigo-650' : 'text-gray-500'}`}>
                          ₹{c.outstanding.toLocaleString('en-IN')}
                        </span>
                      </div>
                      <div className="col-span-2 mt-2 pt-2 border-t border-dotted border-gray-100 flex justify-between items-center text-gray-500">
                        <div className="flex items-center space-x-1.5">
                          <span>Total Orders: <strong>{c.orderCount}</strong></span>
                          {c.overdueAmount > 0 && (
                            <span className="text-rose-600 font-semibold">(₹{c.overdueAmount.toLocaleString('en-IN')} Overdue)</span>
                          )}
                        </div>
                        <button
                          onClick={(e) => {
                            e.stopPropagation();
                            setHistoryCustomerId(c.id);
                          }}
                          className="text-indigo-600 hover:text-indigo-800 font-bold hover:underline shrink-0"
                        >
                          View History →
                        </button>
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            )}

            {/* 2. TRANSACTION HISTORY TAB */}
            {activeTab === 'history' && (
              <div className="overflow-x-auto">
                <table className="min-w-full divide-y divide-gray-200">
                  <thead className="bg-gray-50">
                    <tr>
                      <th className="px-6 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider">Customer</th>
                      <th className="px-6 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider">Date</th>
                      <th className="px-6 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider">Type</th>
                      <th className="px-6 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider">Ref ID</th>
                      <th className="px-6 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider">Amount</th>
                      <th className="px-6 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider">Status</th>
                    </tr>
                  </thead>
                  <tbody className="bg-white divide-y divide-gray-200 text-sm">
                    {getGlobalHistory()
                      .filter(row => {
                        const q = searchQuery.toLowerCase().trim();
                        if (!q) return true;
                        return (
                          row.customerName.toLowerCase().includes(q) ||
                          row.refId.toLowerCase().includes(q) ||
                          row.status.toLowerCase().includes(q)
                        );
                      })
                      .map(h => (
                        <tr key={h.id} className="hover:bg-gray-50">
                          <td className="px-6 py-4 whitespace-nowrap font-medium text-gray-900">{h.customerName}</td>
                          <td className="px-6 py-4 whitespace-nowrap text-gray-500 text-xs">
                            {new Date(h.date).toLocaleDateString('en-IN', { dateStyle: 'medium' })}
                          </td>
                          <td className="px-6 py-4 whitespace-nowrap">
                            <span className={`inline-flex items-center px-2 py-0.5 rounded text-xs font-bold ${
                              h.type === 'ORDER' ? 'bg-indigo-50 text-indigo-700' : 'bg-emerald-50 text-emerald-700'
                            }`}>
                              {h.type}
                            </span>
                          </td>
                          <td className="px-6 py-4 whitespace-nowrap font-mono text-xs text-gray-600">{h.refId}</td>
                          <td className="px-6 py-4 whitespace-nowrap font-bold text-gray-900">
                            ₹{h.amount.toLocaleString('en-IN', { minimumFractionDigits: 2 })}
                          </td>
                          <td className="px-6 py-4 whitespace-nowrap">
                            <span className={`inline-flex px-2 py-0.5 text-xs font-semibold rounded-full ${
                              h.status === 'COMPLETED' || h.status === 'DELIVERED' 
                                ? 'bg-green-100 text-green-800' 
                                : h.status === 'PENDING'
                                ? 'bg-amber-100 text-amber-800'
                                : 'bg-red-100 text-red-800'
                            }`}>
                              {h.status}
                            </span>
                          </td>
                        </tr>
                      ))}
                  </tbody>
                </table>
              </div>
            )}

            {/* 3. PENDING DUES TAB */}
            {activeTab === 'pending' && (() => {
              const pendingRows = getGlobalPending().filter(row => {
                const q = searchQuery.toLowerCase().trim();
                if (!q) return true;
                return (
                  row.customerName.toLowerCase().includes(q) ||
                  row.customerId.toLowerCase().includes(q) ||
                  row.invoice.toLowerCase().includes(q) ||
                  row.id.toLowerCase().includes(q) ||
                  row.customerPhone.toLowerCase().includes(q)
                );
              });

              if (pendingRows.length === 0) {
                return (
                  <div className="flex flex-col items-center justify-center p-12 text-center">
                    <Wallet className="h-10 w-10 text-gray-400 mb-2" />
                    <h3 className="font-semibold text-gray-700">No pending dues found</h3>
                    <p className="text-sm text-gray-400 mt-1">There are no outstanding accounts matching the current filters or search query.</p>
                  </div>
                );
              }

              return (
                <div className="overflow-x-auto">
                  <table className="min-w-full divide-y divide-gray-200">
                    <thead className="bg-gray-50">
                      <tr>
                        <th className="px-6 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider">Customer</th>
                        <th className="px-6 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider">Invoice/Order</th>
                        <th className="px-6 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider">Total Amount</th>
                        <th className="px-6 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider">Due Date</th>
                        <th className="px-6 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider">Aging Status</th>
                      </tr>
                    </thead>
                    <tbody className="bg-white divide-y divide-gray-200 text-sm">
                      {pendingRows.map(p => {
                        const aging = getDaysRemainingText(p.due_date);
                        return (
                          <tr key={p.id} className="hover:bg-gray-50">
                            <td className="px-6 py-4 whitespace-nowrap font-medium text-gray-900">{p.customerName}</td>
                            <td className="px-6 py-4 whitespace-nowrap font-mono text-xs text-gray-600">{p.invoice}</td>
                            <td className="px-6 py-4 whitespace-nowrap">
                              <div className="font-extrabold text-indigo-950">
                                ₹{p.outstandingAmount.toLocaleString('en-IN', { minimumFractionDigits: 2 })}
                              </div>
                              {p.outstandingAmount < p.amount && (
                                <span className="text-xxs text-gray-400 block">of ₹{p.amount.toLocaleString('en-IN')} total</span>
                              )}
                            </td>
                            <td className="px-6 py-4 whitespace-nowrap text-gray-500 text-xs">
                              {p.due_date ? new Date(p.due_date).toLocaleDateString('en-IN', { dateStyle: 'medium' }) : 'No due date'}
                            </td>
                            <td className="px-6 py-4 whitespace-nowrap">
                              <span className={`inline-flex px-2 py-0.5 text-xs font-bold rounded-full ${
                                aging.overdue ? 'bg-red-50 text-red-700' : 'bg-gray-100 text-gray-700'
                              }`}>
                                {aging.text}
                              </span>
                            </td>
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                </div>
              );
            })()}

            {/* 4. AI RISK PROFILES TAB */}
            {activeTab === 'risk' && (
              <div className="overflow-x-auto">
                <table className="min-w-full divide-y divide-gray-200">
                  <thead className="bg-gray-50">
                    <tr>
                      <th className="px-6 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider">Customer</th>
                      <th className="px-6 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider">Risk Level</th>
                      <th className="px-6 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider">Credit Rating</th>
                      <th className="px-6 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider">Risk assessment Reasoning</th>
                    </tr>
                  </thead>
                  <tbody className="bg-white divide-y divide-gray-200 text-sm font-medium">
                    {filtered.map(c => (
                      <tr key={c.id} className="hover:bg-gray-50">
                        <td className="px-6 py-4 whitespace-nowrap text-gray-900">{c.name}</td>
                        <td className="px-6 py-4 whitespace-nowrap">
                          <span className={`inline-flex items-center px-2 py-0.5 rounded-full text-xs font-bold border ${getRiskBadgeColor(c.riskLevel)}`}>
                            {c.riskLevel}
                          </span>
                        </td>
                        <td className="px-6 py-4 whitespace-nowrap">
                          <div className="flex items-center space-x-2">
                            <span className={`px-2 py-0.5 rounded text-xs font-extrabold ${
                              c.riskScore >= 80 ? 'text-green-600 bg-green-50' : c.riskScore >= 55 ? 'text-amber-600 bg-amber-50' : 'text-red-600 bg-red-50'
                            }`}>
                              {c.riskScore} / 100
                            </span>
                            <div className="w-16 bg-gray-200 h-1.5 rounded-full overflow-hidden">
                              <div 
                                className={`h-full ${c.riskScore >= 80 ? 'bg-green-500' : c.riskScore >= 55 ? 'bg-amber-500' : 'bg-red-500'}`} 
                                style={{ width: `${c.riskScore}%` }} 
                              />
                            </div>
                          </div>
                        </td>
                        <td className="px-6 py-4 text-gray-500 text-xs">{c.riskReason}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}

            {/* 5. LEDGER ANALYTICS TAB */}
            {activeTab === 'analytics' && (
              <div className="p-6 space-y-8">
                <div className="space-y-2">
                  <h3 className="text-sm font-semibold text-gray-700">Collections vs Accounts Receivable</h3>
                  <div className="flex h-6 rounded-lg overflow-hidden shadow-inner text-xs font-extrabold text-white">
                    {totalPaidSum > 0 && (
                      <div 
                        className="bg-emerald-500 flex items-center justify-center transition-all animate-pulse"
                        style={{ width: `${(totalPaidSum / (totalPaidSum + totalOutstanding)) * 100}%` }}
                      >
                        Paid: {(totalPaidSum / (totalPaidSum + totalOutstanding) * 100).toFixed(0)}%
                      </div>
                    )}
                    {totalOutstanding > 0 && (
                      <div 
                        className="bg-indigo-500 flex items-center justify-center transition-all animate-pulse"
                        style={{ width: `${(totalOutstanding / (totalPaidSum + totalOutstanding)) * 100}%` }}
                      >
                        Pending: {(totalOutstanding / (totalPaidSum + totalOutstanding) * 100).toFixed(0)}%
                      </div>
                    )}
                  </div>
                  <div className="flex justify-between text-xs text-gray-400 mt-1">
                    <span>Total Paid: ₹{totalPaidSum.toLocaleString('en-IN')}</span>
                    <span>Total Outstanding: ₹{totalOutstanding.toLocaleString('en-IN')}</span>
                  </div>
                </div>

                <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                  <div className="border border-gray-100 rounded-lg p-4 bg-gray-50/50">
                    <h4 className="text-xs font-bold text-gray-400 uppercase tracking-wider mb-3">Highest Outstanding Dues</h4>
                    <div className="space-y-3">
                      {[...customers]
                        .sort((a, b) => b.outstanding - a.outstanding)
                        .slice(0, 5)
                        .map((c, i) => (
                          <div key={c.id} className="flex justify-between items-center text-sm bg-white p-3 rounded-lg border border-gray-100 shadow-sm">
                            <span className="font-semibold text-gray-800">{i + 1}. {c.name}</span>
                            <span className="font-extrabold text-rose-600">₹{c.outstanding.toLocaleString('en-IN')}</span>
                          </div>
                        ))}
                    </div>
                  </div>

                  <div className="border border-gray-100 rounded-lg p-4 bg-gray-50/50">
                    <h4 className="text-xs font-bold text-gray-400 uppercase tracking-wider mb-3">Highest Collection Volume</h4>
                    <div className="space-y-3">
                      {[...customers]
                        .sort((a, b) => b.totalPaid - a.totalPaid)
                        .slice(0, 5)
                        .map((c, i) => (
                          <div key={c.id} className="flex justify-between items-center text-sm bg-white p-3 rounded-lg border border-gray-100 shadow-sm">
                            <span className="font-semibold text-gray-800">{i + 1}. {c.name}</span>
                            <span className="font-extrabold text-emerald-600">₹{c.totalPaid.toLocaleString('en-IN')}</span>
                          </div>
                        ))}
                    </div>
                  </div>
                </div>
              </div>
            )}
          </>
        )}
      </div>

      {/* Customer Ledger Detail Modal */}
      {selectedCustomerId && selectedCustomer && (
        <div className="fixed inset-0 bg-gray-805/50 backdrop-blur-sm z-50 flex justify-end">
          <div className="bg-white w-full max-w-xl h-full shadow-2xl flex flex-col justify-between p-6 overflow-y-auto">
            <div>
              <div className="flex justify-between items-start border-b border-gray-100 pb-4">
                <div>
                  <h2 className="text-xl font-bold text-gray-905">{selectedCustomer.name}</h2>
                  <span className="text-xs text-gray-400 font-mono">ID: {selectedCustomer.id}</span>
                </div>
                <button 
                  onClick={() => setSelectedCustomerId(null)}
                  className="p-1 rounded-full hover:bg-gray-100 text-gray-500 transition"
                >
                  <X className="h-6 w-6" />
                </button>
              </div>

              <div className="grid grid-cols-2 gap-4 mt-6 text-sm border-b border-gray-100 pb-6">
                <div>
                  <span className="text-gray-405 block">Phone</span>
                  <span className="font-semibold text-gray-800">{selectedCustomer.phone}</span>
                </div>
                <div>
                  <span className="text-gray-405 block">Email</span>
                  <span className="font-semibold text-gray-800">{selectedCustomer.email}</span>
                </div>
                <div>
                  <span className="text-gray-405 block">AI Credit Score</span>
                  <div className="flex items-center space-x-1.5 mt-0.5">
                    <span className={`inline-flex px-1.5 py-0.5 rounded text-xs font-bold ${
                      selectedCustomer.riskScore >= 80 ? 'text-green-600 bg-green-50' : selectedCustomer.riskScore >= 55 ? 'text-amber-600 bg-amber-50' : 'text-red-600 bg-red-50'
                    }`}>
                      {selectedCustomer.riskScore} / 100
                    </span>
                    <span className={`px-2 py-0.5 text-xxs font-extrabold uppercase rounded-full border ${getRiskBadgeColor(selectedCustomer.riskLevel)}`}>
                      {selectedCustomer.riskLevel}
                    </span>
                  </div>
                </div>
                <div>
                  <span className="text-gray-405 block">System Rationale</span>
                  <p className="text-xs text-gray-500 leading-tight mt-0.5">{selectedCustomer.riskReason}</p>
                </div>
              </div>

              <div className="mt-6 bg-gray-50 p-4 rounded-xl border border-gray-100 space-y-3">
                <h4 className="text-xs font-bold text-gray-400 uppercase tracking-wider">Financial Health Summary</h4>
                <div className="grid grid-cols-2 gap-4 text-sm font-medium">
                  <div>
                    <span className="text-gray-505 block text-xs">Total Order Purchases</span>
                    <span className="text-gray-900 font-extrabold">₹{selectedCustomer.totalPurchases.toLocaleString('en-IN')}</span>
                  </div>
                  <div>
                    <span className="text-gray-505 block text-xs">Total Payments Settled</span>
                    <span className="text-emerald-700 font-extrabold">₹{selectedCustomer.totalPaid.toLocaleString('en-IN')}</span>
                  </div>
                  <div>
                    <span className="text-gray-505 block text-xs">Total Outstanding</span>
                    <span className="text-indigo-700 font-extrabold">₹{selectedCustomer.outstanding.toLocaleString('en-IN')}</span>
                  </div>
                  <div>
                    <span className="text-gray-505 block text-xs">Overdue Receivables</span>
                    <span className={`font-extrabold ${selectedCustomer.overdueAmount > 0 ? 'text-rose-600' : 'text-gray-400'}`}>
                      ₹{selectedCustomer.overdueAmount.toLocaleString('en-IN')}
                    </span>
                  </div>
                </div>
              </div>

              <div className="mt-6 space-y-3">
                <h4 className="text-xs font-bold text-gray-400 uppercase tracking-wider flex justify-between">
                  <span>Order History</span>
                  <span className="text-gray-500 font-semibold font-sans">count: {selectedCustomer.orders.length}</span>
                </h4>
                {selectedCustomer.orders.length === 0 ? (
                  <p className="text-xs text-gray-400 bg-gray-50 p-3 rounded-lg text-center">No orders registered for this customer.</p>
                ) : (
                  <div className="max-h-[150px] overflow-y-auto border border-gray-100 rounded-lg divide-y divide-gray-50">
                    {selectedCustomer.orders.map(o => (
                      <div key={o.id} className="flex justify-between items-center p-3 text-xs bg-white hover:bg-gray-50">
                        <div>
                          <strong className="text-gray-800 font-mono">#{o.id.slice(0, 8).toUpperCase()}</strong>
                          <span className="text-gray-400 block mt-0.5">{new Date(o.created_at).toLocaleDateString('en-IN')}</span>
                        </div>
                        <div className="text-right">
                          <span className="font-bold text-gray-905 block">₹{o.total_amount.toLocaleString('en-IN')}</span>
                          <span className={`inline-block px-1.5 py-0.5 rounded text-xxs font-bold ${
                            o.status === 'COMPLETED' ? 'bg-green-50 text-green-600' : 'bg-amber-50 text-amber-600'
                          }`}>{o.status}</span>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>

              <div className="mt-6 space-y-3">
                <h4 className="text-xs font-bold text-gray-400 uppercase tracking-wider flex justify-between">
                  <span>Ledger Payments</span>
                  <span className="text-gray-505 font-semibold font-sans">count: {selectedCustomer.payments.length}</span>
                </h4>
                {selectedCustomer.payments.length === 0 ? (
                  <p className="text-xs text-gray-400 bg-gray-50 p-3 rounded-lg text-center">No payments recorded for this customer.</p>
                ) : (
                  <div className="max-h-[150px] overflow-y-auto border border-gray-100 rounded-lg divide-y divide-gray-50">
                    {selectedCustomer.payments.map(p => (
                      <div key={p.id} className="flex justify-between items-center p-3 text-xs bg-white hover:bg-gray-50">
                        <div>
                          <strong className="text-gray-800 font-mono">Invoice: {p.invoice_number || p.id.slice(0, 8).toUpperCase()}</strong>
                          <span className="text-gray-400 block mt-0.5">Method: {p.payment_method}</span>
                        </div>
                        <div className="text-right">
                          <span className="font-bold text-gray-905 block">₹{p.amount.toLocaleString('en-IN')}</span>
                          <span className={`inline-block px-1.5 py-0.5 rounded text-xxs font-bold ${
                            p.status === 'COMPLETED' ? 'bg-green-50 text-green-600' : 'bg-red-50 text-red-650'
                          }`}>{p.status}</span>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>

            <div className="mt-6 pt-4 border-t border-gray-100 space-y-3">
              <div className="grid grid-cols-2 gap-3">
                {selectedCustomer.phone !== 'No phone' ? (
                  <a 
                    href={`tel:${selectedCustomer.phone.replace(/[^0-9+]/g, '')}`}
                    onClick={() => logReminder('CALL', selectedCustomer.id)}
                    className="inline-flex justify-center items-center space-x-2 px-4 py-2.5 border border-gray-300 rounded-lg text-sm text-gray-700 bg-white hover:bg-gray-50 transition font-medium shadow-sm hover:shadow"
                  >
                    <Phone className="h-4 w-4 text-gray-400" />
                    <span>Call Phone</span>
                  </a>
                ) : (
                  <button 
                    disabled
                    className="inline-flex justify-center items-center space-x-2 px-4 py-2.5 border border-gray-200 rounded-lg text-sm text-gray-450 bg-gray-50 cursor-not-allowed font-medium"
                  >
                    <Phone className="h-4 w-4 text-gray-300" />
                    <span>No Call Spec</span>
                  </button>
                )}
                <button
                  onClick={() => downloadStatementPDF(selectedCustomer)}
                  className="inline-flex justify-center items-center space-x-2 px-4 py-2.5 border border-gray-300 rounded-lg text-sm text-gray-700 bg-white hover:bg-gray-50 transition font-medium shadow-sm hover:shadow"
                >
                  <svg className="h-4 w-4 text-gray-400" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 10v6m0 0l-3-3m3 3l3-3m2 8H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z" />
                  </svg>
                  <span>Download PDF</span>
                </button>
              </div>

              {selectedCustomer.phone !== 'No phone' && (() => {
                let cleanPhone = selectedCustomer.phone.replace(/[^0-9]/g, '');
                let waPhone = cleanPhone;
                if (waPhone.length === 10) {
                  waPhone = '91' + waPhone;
                }

                const formattedAmt = selectedCustomer.outstanding.toLocaleString('en-IN', { minimumFractionDigits: 2 });
                const messageText = `Hello ${selectedCustomer.name}, this is a friendly payment reminder from SmartBiz. You have an outstanding balance of ₹${formattedAmt} on your account. Please arrange for payment at your earliest convenience. Thank you!`;
                const encodedText = encodeURIComponent(messageText);
                const isIOS = typeof window !== 'undefined' && /iPad|iPhone|iPod/.test(navigator.userAgent);
                const smsBodyChar = isIOS ? '&body=' : '?body=';

                const handleWhatsApp = async () => {
                  try {
                    await navigator.clipboard.writeText(messageText);
                  } catch (e) {
                    console.error('Clipboard write failed:', e);
                  }
                  logReminder('WHATSAPP', selectedCustomer.id);
                };

                const handleSMS = async () => {
                  try {
                    await navigator.clipboard.writeText(messageText);
                  } catch (e) {
                    console.error('Clipboard write failed:', e);
                  }
                  logReminder('SMS', selectedCustomer.id);
                };

                return (
                  <div className="grid grid-cols-2 gap-3">
                    <a 
                      href={`https://wa.me/${waPhone}?text=${encodedText}`}
                      target="_blank"
                      rel="noopener noreferrer"
                      onClick={handleWhatsApp}
                      className="inline-flex justify-center items-center space-x-2 bg-emerald-600 hover:bg-emerald-700 text-white rounded-lg text-sm font-semibold transition py-2.5 shadow-sm hover:shadow"
                    >
                      <svg className="h-4 w-4 fill-white" viewBox="0 0 24 24">
                        <path d="M.057 24l1.687-6.163c-1.041-1.804-1.588-3.849-1.587-5.946C.063 5.321 5.388.007 11.933.007c3.17.001 6.151 1.236 8.396 3.485 2.247 2.249 3.48 5.234 3.479 8.402-.004 6.623-5.328 11.937-11.877 11.937-2.008-.002-3.982-.51-5.748-1.479L0 24zm6.59-4.846c1.6.95 3.1 1.449 4.7 1.45h.007c5.293 0 9.597-4.301 9.599-9.596.001-2.565-1.001-4.975-2.82-6.79C16.31 2.399 13.9 1.396 11.93 1.4c-5.297 0-9.602 4.304-9.605 9.6.002 2.05.541 4.05 1.56 5.82l-.99 3.65 3.75-.98.002-.001zM17.48 14.54c-.3-.15-1.78-.88-2.05-.98-.27-.1-.47-.15-.67.15-.2.3-.77.98-.95 1.18-.18.2-.35.23-.65.08-1.02-.51-1.75-.95-2.45-1.63-.58-.58-1.04-1.25-1.15-1.45-.11-.2-.01-.31.09-.41.09-.09.2-.23.3-.35.1-.12.13-.2.2-.33.07-.13.03-.25-.02-.35-.05-.1-.47-1.13-.64-1.55-.17-.4-.36-.35-.49-.35h-.41c-.13 0-.36.05-.55.25-.19.2-.73.71-.73 1.73s.74 2.01.84 2.15c.1.14 1.47 2.24 3.56 3.14 1.37.59 1.95.66 2.65.56.42-.06 1.29-.53 1.47-1.03.18-.5.18-.93.13-1.03-.05-.11-.2-.16-.5-.31z" />
                      </svg>
                      <span>WhatsApp</span>
                    </a>
                    <a 
                      href={`sms:${cleanPhone}${smsBodyChar}${encodedText}`}
                      onClick={handleSMS}
                      className="inline-flex justify-center items-center space-x-2 bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg text-sm font-semibold transition py-2.5 shadow-sm hover:shadow"
                    >
                      <svg className="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M8 12h.01M12 12h.01M16 12h.01M21 12c0 4.418-4.03 8-9 8a9.863 9.863 0 01-4.255-.949L3 20l1.395-3.72C3.512 15.042 3 13.574 3 12c0-4.418 4.03-8 9-8s9 3.582 9 8z" />
                      </svg>
                      <span>SMS Send</span>
                    </a>
                  </div>
                );
              })()}
              
              <button
                onClick={() => {
                  setHistoryCustomerId(selectedCustomer.id);
                  setSelectedCustomerId(null);
                }}
                className="w-full inline-flex justify-center items-center space-x-2 px-4 py-2.5 bg-indigo-650 hover:bg-indigo-750 text-white rounded-lg text-sm font-semibold transition shadow-sm hover:shadow mt-2"
              >
                <FileText className="h-4 w-4" />
                <span>View Complete Payment History</span>
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export default Customers;
