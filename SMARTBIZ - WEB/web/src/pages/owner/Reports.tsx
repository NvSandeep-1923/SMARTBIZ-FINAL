import { useEffect, useState } from 'react';
import { supabase } from '../../lib/supabase';
import { api } from '../../lib/api';
import { useAuth } from '../../context/AuthContext';
import { 
  Loader2, Calendar, FileText, Download, TrendingUp, TrendingDown,
  Info, Activity, ArrowRight, CheckCircle2,
  Sparkles, ShieldAlert, Award, Package, RefreshCw
} from 'lucide-react';
import { jsPDF } from 'jspdf';
import autoTable from 'jspdf-autotable';
import {
  BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer
} from 'recharts';

type DateFilterType = 'today' | '7days' | '30days' | 'this_month' | 'last_month' | 'this_year' | 'custom';

interface ProfitSummary {
  totalRevenue: number;
  totalCost: number;
  grossProfit: number;
  netProfit: number | null;
  profitMargin: number;
  averageProfitPerOrder: number;
  status: string;
}

interface ProductProfitStat {
  name: string;
  quantitySold: number;
  revenue: number;
  cost: number;
  profit: number;
  profitMargin: number;
}

interface ChartItem {
  date: string;
  name: string;
  revenue: number;
  cost: number;
  profit: number;
}

interface SalesSummary {
  todaySales: number;
  weeklySales: number;
  monthlySales: number;
  totalRevenue: number;
  totalOrders: number;
  salesGrowthPercentage: number;
}

interface HealthScoreDetails {
  score: number;
  status: string;
  reasons: string[];
  lowStockCount: number;
  totalOutstanding: number;
  totalOverdueCount: number;
}

interface ReportData {
  period: { startDate: string; endDate: string };
  profitSummary: ProfitSummary;
  comparison: {
    previousPeriodRevenue: number;
    previousPeriodProfit: number;
    profitGrowthPercentage: number;
  };
  salesSummary: SalesSummary;
  healthScoreDetails: HealthScoreDetails;
  insufficientCostData: boolean;
  insights: string[];
  recommendations: string[];
  topProfitableProducts: ProductProfitStat[];
  productsNeedingAttention: ProductProfitStat[];
  chartData: ChartItem[];
}

const Reports = () => {
  const { profile } = useAuth();
  const [data, setData] = useState<ReportData | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [activeFilter, setActiveFilter] = useState<DateFilterType>('30days');
  const [customStart, setCustomStart] = useState('');
  const [customEnd, setCustomEnd] = useState('');
  const [businessName, setBusinessName] = useState('Srinivasa Provisions');

  // Local state for statistics count
  const [inventoryStats, setInventoryStats] = useState({ totalItems: 0, lowStock: 0, totalValue: 0 });

  const getDateRange = (filterType: DateFilterType) => {
    const end = new Date();
    const start = new Date();
    
    switch (filterType) {
      case 'today':
        start.setHours(0, 0, 0, 0);
        break;
      case '7days':
        start.setDate(end.getDate() - 7);
        break;
      case '30days':
        start.setDate(end.getDate() - 30);
        break;
      case 'this_month':
        start.setDate(1);
        break;
      case 'last_month':
        start.setMonth(end.getMonth() - 1);
        start.setDate(1);
        end.setDate(0);
        break;
      case 'this_year':
        start.setMonth(0);
        start.setDate(1);
        break;
      case 'custom':
        return {
          startDate: customStart || new Date(Date.now() - 30 * 24 * 60 * 60 * 1000).toISOString().split('T')[0],
          endDate: customEnd || new Date().toISOString().split('T')[0]
        };
    }

    return {
      startDate: start.toISOString().split('T')[0],
      endDate: end.toISOString().split('T')[0]
    };
  };

  const fetchReportData = async () => {
    try {
      setLoading(true);
      setError(null);

      const { startDate, endDate } = getDateRange(activeFilter);
      let queryStr = `startDate=${startDate}&endDate=${endDate}`;
      
      const res = await api.get(`/reports/profit-analysis?${queryStr}`);
      if (res.success) {
        setData(res.data);
      } else {
        throw new Error(res.message || 'Failed to fetch report data');
      }
    } catch (err: any) {
      console.error('Error fetching profit report:', err);
      setError(err.message || 'Unable to load profit analysis. Please verify your connection.');
    } finally {
      setLoading(false);
    }
  };

  const fetchInventoryStats = async () => {
    if (!profile?.business_id) return;
    try {
      const { data: invData, error: invErr } = await supabase
        .from('inventory')
        .select('quantity, low_stock_threshold, products!inner(price)')
        .eq('products.business_id', profile.business_id);

      if (invErr) throw invErr;

      if (invData) {
        const totalItems = invData.length;
        const lowStock = invData.filter(i => i.quantity <= (i.low_stock_threshold || 10)).length;
        const totalValue = invData.reduce((sum, i) => {
          const prod = i.products as any;
          const price = Array.isArray(prod) ? prod[0]?.price : prod?.price;
          return sum + (Number(i.quantity) * Number(price || 0));
        }, 0);
        
        setInventoryStats({ totalItems, lowStock, totalValue });
      }
    } catch (err) {
      console.error('Error loading inventory analytics:', err);
    }
  };

  const fetchBusinessDetails = async () => {
    if (!profile?.business_id) return;
    try {
      const { data, error } = await supabase
        .from('businesses')
        .select('name')
        .eq('id', profile.business_id)
        .single();
      if (!error && data) {
        setBusinessName(data.name);
      }
    } catch (err) {
      console.error('Error fetching business name:', err);
    }
  };

  useEffect(() => {
    if (!profile?.business_id) return;
    fetchReportData();
    fetchInventoryStats();
    fetchBusinessDetails();

    const channel = supabase.channel('realtime_reports_sync')
      .on('postgres_changes', { event: '*', schema: 'public', table: 'orders' }, () => {
        fetchReportData();
      })
      .on('postgres_changes', { event: '*', schema: 'public', table: 'order_items' }, () => {
        fetchReportData();
      })
      .on('postgres_changes', { event: '*', schema: 'public', table: 'products' }, () => {
        fetchReportData();
        fetchInventoryStats();
      })
      .subscribe();

    return () => {
      supabase.removeChannel(channel);
    };
  }, [profile, activeFilter]);

  const handleFilterChange = (filterType: DateFilterType) => {
    setActiveFilter(filterType);
  };

  const handleCustomDateSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (customStart && customEnd) {
      fetchReportData();
    }
  };

  const getHealthScoreColor = (score: number) => {
    if (score >= 85) return { textCol: 'text-emerald-600', ring: 'border-emerald-500', bg: 'bg-emerald-50 border-emerald-200 text-emerald-700' };
    if (score >= 70) return { textCol: 'text-indigo-600', ring: 'border-indigo-500', bg: 'bg-indigo-50 border-indigo-200 text-indigo-700' };
    if (score >= 50) return { textCol: 'text-amber-600', ring: 'border-amber-500', bg: 'bg-amber-50 border-amber-200 text-amber-700' };
    return { textCol: 'text-rose-600', ring: 'border-rose-500', bg: 'bg-rose-50 border-rose-200 text-rose-700' };
  };

  const getProfitStatusColor = (status: string) => {
    switch (status) {
      case 'Excellent Profitability':
        return 'text-emerald-700 bg-emerald-100';
      case 'Healthy Profitability':
        return 'text-indigo-700 bg-indigo-100';
      case 'Moderate Profitability':
        return 'text-amber-700 bg-amber-100';
      case 'Low Profitability':
        return 'text-orange-700 bg-orange-100';
      case 'Loss / Needs Immediate Attention':
        return 'text-rose-700 bg-rose-100';
      default:
        return 'text-gray-700 bg-gray-100';
    }
  };

  // PDF Generation function
  const exportPDF = () => {
    if (!data) return;

    const doc = new jsPDF({
      orientation: 'portrait',
      unit: 'mm',
      format: 'a4'
    });

    const margin = 15;
    let yPos = 15;

    // Header Colors
    doc.setFillColor(30, 27, 75); // Deep navy Indigo
    doc.rect(0, 0, 210, 8, 'F');
    yPos += 8;

    // Logo & Type
    doc.setFont('helvetica', 'bold');
    doc.setFontSize(22);
    doc.setTextColor(79, 70, 229); // Accent Indigo
    doc.text('SMARTBIZ', margin, yPos);

    doc.setFont('helvetica', 'normal');
    doc.setFontSize(9);
    doc.setTextColor(107, 114, 128);
    doc.text('INTELLIGENT FINANCIAL & PROFIT ANALYSIS REPORT', margin, yPos + 5);

    doc.setFontSize(8);
    const currentDate = new Date().toLocaleString('en-IN', { timeZone: 'Asia/Kolkata' });
    doc.text(`Generated: ${currentDate}`, 210 - margin, yPos, { align: 'right' });
    yPos += 14;

    doc.setDrawColor(229, 231, 235);
    doc.line(margin, yPos, 210 - margin, yPos);
    yPos += 6;

    // Report Meta
    doc.setFont('helvetica', 'bold');
    doc.setFontSize(10);
    doc.setTextColor(30, 27, 75);
    doc.text('REPORT SCOPE & CORE INSTANCES', margin, yPos);
    yPos += 5;

    doc.setFont('helvetica', 'normal');
    doc.setFontSize(9);
    doc.setTextColor(55, 65, 81);
    doc.text(`Business: ${businessName}`, margin, yPos);
    doc.text(`Period Range: ${data.period.startDate} to ${data.period.endDate} (${activeFilter.toUpperCase().replace('_', ' ')})`, margin, yPos + 4.5);
    doc.text(`AI Health Rating Score: ${data.healthScoreDetails.score}/100 [Status: ${data.healthScoreDetails.status}]`, margin, yPos + 9);
    yPos += 16;

    doc.line(margin, yPos, 210 - margin, yPos);
    yPos += 6;

    // Sales Summary Section
    doc.setFont('helvetica', 'bold');
    doc.setFontSize(10);
    doc.text('SALES SUMMARY', margin, yPos);
    yPos += 5;

    doc.setFont('helvetica', 'normal');
    doc.setFontSize(9);
    doc.text(`Today's Sales: INR ${data.salesSummary.todaySales.toLocaleString('en-IN')}`, margin, yPos);
    doc.text(`Weekly Sales (7d): INR ${data.salesSummary.weeklySales.toLocaleString('en-IN')}`, margin, yPos + 4.5);
    doc.text(`Monthly Sales (30d): INR ${data.salesSummary.monthlySales.toLocaleString('en-IN')}`, margin, yPos + 9);
    doc.text(`Total Period Revenue: INR ${data.salesSummary.totalRevenue.toLocaleString('en-IN')} (Orders: ${data.salesSummary.totalOrders})`, margin, yPos + 13.5);
    yPos += 20;

    doc.line(margin, yPos, 210 - margin, yPos);
    yPos += 6;

    // Financial Stats Summary Cards
    doc.setFont('helvetica', 'bold');
    doc.setFontSize(10);
    doc.text('FINANCIAL KEY PERFORMANCE METRICS', margin, yPos);
    yPos += 5;

    const summary = data.profitSummary;
    const boxW = 35;
    const boxH = 14;
    const boxGap = 1.25;

    const drawCard = (x: number, y: number, label: string, val: string, isLight = false) => {
      doc.setFillColor(243, 244, 246);
      doc.rect(x, y, boxW, boxH, 'F');
      if (isLight) {
        doc.setDrawColor(79, 70, 229);
        doc.rect(x, y, boxW, boxH, 'D');
      }
      doc.setFont('helvetica', 'normal');
      doc.setFontSize(6.5);
      doc.setTextColor(107, 114, 128);
      doc.text(label.toUpperCase(), x + 2.5, y + 4.5);
      doc.setFont('helvetica', 'bold');
      doc.setFontSize(8.5);
      doc.setTextColor(30, 27, 75);
      doc.text(val, x + 2.5, y + 10.5);
    };

    const costVal = data.insufficientCostData ? 'Cost Data Missing' : `INR ${summary.totalCost.toLocaleString('en-IN')}`;
    const profitVal = data.insufficientCostData ? 'Cost Data Missing' : `INR ${summary.grossProfit.toLocaleString('en-IN')}`;
    const marginVal = data.insufficientCostData ? 'Cost Data Missing' : `${summary.profitMargin}%`;

    drawCard(margin, yPos, 'Revenue', `INR ${summary.totalRevenue.toLocaleString('en-IN')}`);
    drawCard(margin + boxW + boxGap, yPos, 'Cost of Goods', costVal);
    drawCard(margin + (boxW + boxGap) * 2, yPos, 'Gross Profit', profitVal, !data.insufficientCostData);
    drawCard(margin + (boxW + boxGap) * 3, yPos, 'Profit Margin', marginVal);
    drawCard(margin + (boxW + boxGap) * 4, yPos, 'Profit Status', data.insufficientCostData ? 'Cost Data Missing' : summary.status.substring(0, 18));
    yPos += boxH + 8;

    // AI Insight points
    doc.setFont('helvetica', 'bold');
    doc.setFontSize(10);
    doc.text('AI BUSINESS PERFORMANCE INSIGHTS & RECOMMENDATIONS', margin, yPos);
    yPos += 5;

    doc.setFont('helvetica', 'normal');
    doc.setFontSize(8.5);
    doc.setTextColor(79, 70, 229);
    (data.healthScoreDetails.reasons || []).slice(0, 3).forEach(ins => {
      doc.text(`* ${ins}`, margin, yPos, { maxWidth: 180 });
      yPos += 5;
    });
    yPos += 2;

    doc.setTextColor(55, 65, 81);
    (data.recommendations.slice(0, 3) || []).forEach(rec => {
      doc.text(`- Rec: ${rec}`, margin, yPos, { maxWidth: 180 });
      yPos += 5;
    });

    yPos += 4;
    doc.setDrawColor(229, 231, 235);
    doc.line(margin, yPos, 210 - margin, yPos);
    yPos += 6;

    // Table: Top Profitable Products
    if (!data.insufficientCostData && data.topProfitableProducts.length > 0) {
      doc.setFont('helvetica', 'bold');
      doc.setFontSize(10);
      doc.setTextColor(30, 27, 75);
      doc.text('TOP PROFIT CONTRIBUTING PRODUCTS', margin, yPos);
      yPos += 4;

      const topRows = data.topProfitableProducts.map(p => [
        p.name,
        p.quantitySold.toString(),
        `INR ${p.revenue.toLocaleString('en-IN')}`,
        `INR ${p.cost.toLocaleString('en-IN')}`,
        `INR ${p.profit.toLocaleString('en-IN')}`,
        `${p.profitMargin}%`
      ]);

      autoTable(doc, {
        startY: yPos,
        margin: { left: margin, right: margin },
        head: [['Product Name', 'Qty Sold', 'Revenue', 'Product Cost', 'Gross Profit', 'Margin']],
        body: topRows.slice(0, 5),
        styles: { fontSize: 7.5, cellPadding: 2 },
        headStyles: { fillColor: [30, 27, 75], textColor: [255, 255, 255] },
        alternateRowStyles: { fillColor: [249, 250, 251] }
      });
    } else {
      doc.setFont('helvetica', 'italic');
      doc.setFontSize(9);
      doc.setTextColor(156, 163, 175);
      doc.text('Product Profit details are unavailable due to insufficient business cost statistics.', margin, yPos);
    }

    // Footer page number
    const totalPages = doc.getNumberOfPages();
    for (let i = 1; i <= totalPages; i++) {
      doc.setPage(i);
      doc.setFontSize(7.5);
      doc.setTextColor(156, 163, 175);
      doc.text(`Page ${i} of ${totalPages}  |  SmartBiz Reports Service`, 105, 287, { align: 'center' });
    }

    doc.save(`SmartBiz_Profit_Analysis_${data.period.startDate}_to_${data.period.endDate}.pdf`);
  };

  if (loading && !data) {
    return (
      <div className="flex flex-col justify-center items-center h-96 space-y-4">
        <Loader2 className="animate-spin h-10 w-10 text-indigo-600" />
        <span className="text-sm font-semibold text-gray-500 tracking-wider">Loading real business data...</span>
      </div>
    );
  }

  // Error boundary state
  if (error) {
    return (
      <div className="flex flex-col justify-center items-center h-96 space-y-6 max-w-lg mx-auto text-center px-4">
        <div className="p-4 rounded-full bg-rose-50 border border-rose-100 text-rose-500 shadow-sm animate-bounce">
          <ShieldAlert className="w-10 h-10" />
        </div>
        <div className="space-y-2">
          <h2 className="text-lg font-bold text-slate-800">Database Connection Failure</h2>
          <p className="text-sm text-gray-500 leading-relaxed">{error}</p>
        </div>
        <button
          onClick={() => {
            setError(null);
            fetchReportData();
            fetchInventoryStats();
            fetchBusinessDetails();
          }}
          className="px-5 py-2.5 bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg text-sm font-semibold tracking-wide flex items-center shadow transition-all cursor-pointer"
        >
          <RefreshCw className="w-4 h-4 mr-2" />
          Retry Connection
        </button>
      </div>
    );
  }

  // Empty state guard
  const isEmpty = data && data.salesSummary.totalRevenue === 0 && data.salesSummary.totalOrders === 0;

  return (
    <div className="space-y-6 pb-12">
      {/* Scope Header */}
      <div className="flex flex-col md:flex-row md:justify-between md:items-center gap-4 bg-white p-6 rounded-xl border border-gray-100 shadow-sm">
        <div>
          <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight flex items-center col-span-3">
            Business Reports & Analytics
            <Sparkles className="w-5 h-5 text-indigo-500 ml-2 animate-pulse" />
          </h1>
          <p className="text-gray-500 text-sm mt-1">
            Real-time shop performance, AI analytics engine, and catalog profit summaries.
          </p>
        </div>

        {/* Date Filters bar */}
        <div className="flex flex-wrap gap-1.5 bg-slate-50 p-1 rounded-lg border border-slate-100">
          {(['today', '7days', '30days', 'this_month', 'last_month', 'this_year', 'custom'] as const).map(filter => (
            <button
              key={filter}
              onClick={() => handleFilterChange(filter)}
              className={`px-3 py-1.5 rounded-md text-xs font-semibold uppercase tracking-wider transition-all duration-200 cursor-pointer ${
                activeFilter === filter
                  ? 'bg-white text-indigo-600 shadow-sm border border-indigo-100'
                  : 'text-gray-500 hover:text-gray-800'
              }`}
            >
              {filter.replace('_', ' ')}
            </button>
          ))}
        </div>
      </div>

      {/* Custom Date Form (only visible if custom selected) */}
      {activeFilter === 'custom' && (
        <form onSubmit={handleCustomDateSubmit} className="bg-white p-4 rounded-xl border border-gray-100 shadow-sm flex flex-wrap gap-4 items-end animate-fadeIn">
          <div>
            <label className="block text-xs font-semibold text-gray-500 uppercase mb-1">Start Date</label>
            <div className="relative">
              <Calendar className="absolute left-3 top-2.5 h-4 w-4 text-gray-400" />
              <input
                type="date"
                required
                value={customStart}
                onChange={e => setCustomStart(e.target.value)}
                className="pl-9 pr-3 py-2 border border-gray-200 rounded-lg text-sm focus:outline-none focus:ring-1 focus:ring-indigo-500"
              />
            </div>
          </div>
          <div>
            <label className="block text-xs font-semibold text-gray-500 uppercase mb-1">End Date</label>
            <div className="relative">
              <Calendar className="absolute left-3 top-2.5 h-4 w-4 text-gray-400" />
              <input
                type="date"
                required
                value={customEnd}
                onChange={e => setCustomEnd(e.target.value)}
                className="pl-9 pr-3 py-2 border border-gray-200 rounded-lg text-sm focus:outline-none focus:ring-1 focus:ring-indigo-500"
              />
            </div>
          </div>
          <button
            type="submit"
            className="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg text-sm font-semibold tracking-wide cursor-pointer transition-colors shadow-sm"
          >
            Apply Filters
          </button>
        </form>
      )}

      {isEmpty && (
        <div className="bg-white p-12 rounded-xl border border-slate-100 text-center shadow-sm max-w-xl mx-auto space-y-4">
          <Package className="w-12 h-12 text-slate-350 mx-auto stroke-1" />
          <h3 className="text-base font-bold text-slate-800">No Business Data Available Yet</h3>
          <p className="text-xs text-gray-400 leading-relaxed max-w-sm mx-auto">
            We couldn't locate any completed sales, invoices, or transactions within this scope. Record new checkout orders on terminal to populate real analytics.
          </p>
        </div>
      )}

      {data && !isEmpty && (
        <div className="space-y-6">
          
          {/* Top Row: health score & overview card */}
          <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
            
            {/* AI Business Health Gauge */}
            <div className="bg-white p-6 rounded-xl border border-gray-100 shadow-sm flex flex-col justify-between">
              <div>
                <h3 className="text-gray-400 text-xs font-bold uppercase tracking-wider flex items-center">
                  <Activity className="w-4 h-4 text-indigo-500 mr-1.5" />
                  AI Business Health Score
                </h3>
                <h4 className={`text-sm font-extrabold mt-2 ${getHealthScoreColor(data.healthScoreDetails.score).textCol}`}>
                  {data.healthScoreDetails.score}/100 ({data.healthScoreDetails.status})
                </h4>
                
                {/* Health diagnostics reason logs */}
                <div className="mt-3.5 space-y-2">
                  {data.healthScoreDetails.reasons.map((reason, idx) => (
                    <div key={idx} className="flex items-start text-indigo-900/70 text-2xs font-medium leading-relaxed bg-slate-50/50 p-1.5 rounded">
                      <span className="w-1 h-1 rounded-full bg-slate-400 mr-2 mt-1.5 flex-shrink-0" />
                      <span>{reason}</span>
                    </div>
                  ))}
                </div>
              </div>

              <div className="flex items-center justify-center py-6">
                <div className="relative flex items-center justify-center">
                  {/* Visual gauge ring */}
                  <div className={`w-28 h-28 rounded-full border-8 ${getHealthScoreColor(data.healthScoreDetails.score).ring} flex items-center justify-center transition-all duration-300`}>
                    <span className="text-3xl font-extrabold text-slate-800">{data.healthScoreDetails.score}</span>
                    <span className="text-xs text-gray-400 absolute bottom-6 font-semibold">%</span>
                  </div>
                  <Award className="absolute -top-2 -right-2 w-6 h-6 text-yellow-500 drop-shadow-md animate-bounce" />
                </div>
              </div>

              <div className="text-[10px] text-indigo-600 bg-indigo-50 p-2 text-center rounded border border-indigo-100 border-dashed font-semibold leading-normal">
                Score dynamically updates when payments or catalog item prices change.
              </div>
            </div>

            {/* Sales performance Summary */}
            <div className="lg:col-span-2 bg-white p-6 rounded-xl border border-gray-100 shadow-sm flex flex-col justify-between">
              <div className="flex justify-between items-start">
                <div>
                  <h3 className="text-gray-400 text-xs font-bold uppercase tracking-wider flex items-center mb-2.5">
                    <TrendingUp className="w-4 h-4 text-indigo-500 mr-1.5" />
                    Sales Summary (LIVE)
                  </h3>
                  <div className="grid grid-cols-2 md:grid-cols-3 gap-6">
                    <div className="bg-slate-50/60 p-2.5 rounded-lg border border-slate-100 border-dashed">
                      <span className="block text-gray-400 text-3xs font-extrabold uppercase mb-0.5">Today's Sales</span>
                      <strong className="text-slate-800 text-sm">₹{data.salesSummary.todaySales.toLocaleString('en-IN')}</strong>
                    </div>
                    <div className="bg-slate-50/60 p-2.5 rounded-lg border border-slate-100 border-dashed">
                      <span className="block text-gray-400 text-3xs font-extrabold uppercase mb-0.5">Weekly Sales</span>
                      <strong className="text-slate-800 text-sm">₹{data.salesSummary.weeklySales.toLocaleString('en-IN')}</strong>
                    </div>
                    <div className="bg-indigo-50/20 p-2.5 rounded-lg border border-indigo-100 border-dashed">
                      <span className="block text-indigo-900/60 text-3xs font-extrabold uppercase mb-0.5">Monthly Sales</span>
                      <strong className="text-indigo-900 text-sm">₹{data.salesSummary.monthlySales.toLocaleString('en-IN')}</strong>
                    </div>
                  </div>
                </div>
                <div className="flex gap-2">
                  <div className="bg-slate-50 p-3 rounded-lg border border-slate-100 text-center min-w-16">
                    <span className="block text-gray-400 text-[9px] font-extrabold uppercase mb-0.5">Total Orders</span>
                    <strong className="text-slate-800 text-base">{data.salesSummary.totalOrders}</strong>
                  </div>
                </div>
              </div>

              {/* Progress trend */}
              <div className="border-t border-slate-100 pt-4 mt-6">
                <div className="flex items-center justify-between text-xs mb-2">
                  <span className="text-gray-500">Period Trend Growth (vs Prev Duration)</span>
                  <div className="flex items-center font-bold">
                    {data.salesSummary.salesGrowthPercentage >= 0 ? (
                      <span className="text-emerald-600 flex items-center">
                        <TrendingUp className="w-3.5 h-3.5 mr-0.5" />
                        +{data.salesSummary.salesGrowthPercentage}%
                      </span>
                    ) : (
                      <span className="text-rose-600 flex items-center">
                        <TrendingDown className="w-3.5 h-3.5 mr-0.5" />
                        {data.salesSummary.salesGrowthPercentage}%
                      </span>
                    )}
                  </div>
                </div>
                <div className="w-full bg-slate-100 h-2 rounded-full overflow-hidden">
                  <div 
                    className={`h-full rounded-full transition-all duration-500 ${data.salesSummary.salesGrowthPercentage >= 0 ? 'bg-emerald-500' : 'bg-rose-500'}`} 
                    style={{ width: `${Math.min(100, Math.max(10, Math.abs(data.salesSummary.salesGrowthPercentage)))}%` }}
                  />
                </div>
                <div className="flex justify-between text-[10px] text-gray-400 mt-2 font-medium">
                  <span>Current Scope Revenue: ₹{data.salesSummary.totalRevenue.toLocaleString('en-IN')}</span>
                  <span>Previous Scope Revenue: ₹{data.comparison.previousPeriodRevenue.toLocaleString('en-IN')}</span>
                </div>
              </div>
            </div>
          </div>

          {/* AI Profit Analysis Scorecard */}
          <div>
            <h2 className="text-lg font-bold text-slate-800 mb-4 flex items-center">
              AI Profit Analysis
            </h2>
            
            {/* Cost data missing banner */}
            {data.insufficientCostData && (
              <div className="mb-4 bg-amber-50 border-l-4 border-amber-500 p-4 rounded-r-lg flex items-start animate-fadeIn">
                <ShieldAlert className="w-5 h-5 text-amber-600 mr-3 mt-0.5 flex-shrink-0" />
                <div>
                  <h4 className="text-sm font-bold text-amber-800">Product Costs Missing</h4>
                  <p className="text-xs text-amber-700 mt-0.5 leading-relaxed">
                    We noticed that products do not contain valid purchase price values in the database. Profit margins, margins metrics, and cost statistics will be flagged as unavailable.
                  </p>
                </div>
              </div>
            )}

            <div className="grid grid-cols-2 lg:grid-cols-6 gap-4">
              
              {/* Total Sales Revenue */}
              <div className="bg-white p-4 rounded-xl border border-gray-100 shadow-sm flex flex-col justify-between">
                <span className="text-gray-400 text-xs font-semibold tracking-wider">Total Sales Revenue</span>
                <div className="mt-2.5">
                  <strong className="text-slate-800 text-lg">₹{data.profitSummary.totalRevenue.toLocaleString('en-IN')}</strong>
                  <span className="block text-gray-400 text-[10px] font-medium mt-1">Gross Invoicing</span>
                </div>
              </div>

              {/* Total Cost */}
              <div className="bg-white p-4 rounded-xl border border-gray-100 shadow-sm flex flex-col justify-between">
                <span className="text-gray-400 text-xs font-semibold tracking-wider">Total Cost</span>
                <div className="mt-2.5">
                  {data.insufficientCostData ? (
                    <span className="text-2xs text-amber-600 font-bold block leading-snug bg-amber-50 p-1.5 rounded border border-amber-100">
                      Insufficient business cost data available to calculate this metric
                    </span>
                  ) : (
                    <strong className="text-slate-800 text-lg">₹{data.profitSummary.totalCost.toLocaleString('en-IN')}</strong>
                  )}
                  <span className="block text-gray-400 text-[10px] font-medium mt-1">Cost of Goods Sold (COGS)</span>
                </div>
              </div>

              {/* Gross Profit */}
              <div className="bg-white p-4 rounded-xl border border-indigo-200 shadow-sm flex flex-col justify-between bg-indigo-50/20">
                <span className="text-indigo-900/60 text-xs font-semibold tracking-wider">Gross Profit</span>
                <div className="mt-2.5">
                  {data.insufficientCostData ? (
                    <span className="text-2xs text-amber-600 font-bold block leading-snug bg-amber-50 p-1.5 rounded border border-amber-100">
                      Insufficient business cost data available to calculate this metric
                    </span>
                  ) : (
                    <strong className="text-indigo-900 text-lg">₹{data.profitSummary.grossProfit.toLocaleString('en-IN')}</strong>
                  )}
                  <span className="block text-indigo-900/60 text-[10px] font-medium mt-1">Revenue - Cost</span>
                </div>
              </div>

              {/* Net Profit */}
              <div className="bg-white p-4 rounded-xl border border-gray-100 shadow-sm flex flex-col justify-between relative group">
                <span className="text-gray-400 text-xs font-semibold tracking-wider flex items-center">
                  Net Profit
                  <Info className="w-3.5 h-3.5 text-gray-400 ml-1 cursor-help" />
                </span>
                <div className="mt-2.5">
                  <strong className="text-gray-400 text-lg">N/A</strong>
                  <span className="block text-gray-400 text-[10px] font-medium mt-1 uppercase tracking-tight">Expenses Not Recorded</span>
                </div>
                
                {/* Floating tooltip */}
                <div className="absolute bottom-12 left-2 right-2 bg-slate-900 text-white text-[10px] p-2 rounded shadow-md opacity-0 group-hover:opacity-100 pointer-events-none transition-opacity duration-200 z-10">
                  Net profit requires active operational ledgers for rent, wages, etc., which are currently offline.
                </div>
              </div>

              {/* Profit Margin */}
              <div className="bg-white p-4 rounded-xl border border-gray-100 shadow-sm flex flex-col justify-between">
                <span className="text-gray-400 text-xs font-semibold tracking-wider">Profit Margin</span>
                <div className="mt-2.5">
                  {data.insufficientCostData ? (
                    <span className="text-2xs text-amber-600 font-bold block leading-snug bg-amber-50 p-1.5 rounded border border-amber-100">
                      Insufficient business cost data available to calculate this metric
                    </span>
                  ) : (
                    <strong className="text-slate-800 text-lg">{data.profitSummary.profitMargin}%</strong>
                  )}
                  <span className="block text-gray-400 text-[10px] font-medium mt-1">Average profitability</span>
                </div>
              </div>

              {/* AI Profit Status */}
              <div className="bg-white p-4 rounded-xl border border-gray-100 shadow-sm flex flex-col justify-between">
                <span className="text-gray-400 text-xs font-semibold tracking-wider">AI Profit Status</span>
                <div className="mt-2.5">
                  {data.insufficientCostData ? (
                    <span className="inline-block px-1.5 py-0.5 bg-amber-100 text-amber-800 rounded text-2xs font-extrabold uppercase">
                      UNAVAILABLE
                    </span>
                  ) : (
                    <span className={`inline-block px-2 py-1 rounded text-2xs font-bold uppercase ${getProfitStatusColor(data.profitSummary.status)}`}>
                      {data.profitSummary.status.replace('Profitability', '')}
                    </span>
                  )}
                  <span className="block text-gray-400 text-[10px] font-medium mt-1">AI classification</span>
                </div>
              </div>

            </div>
          </div>

          {/* Profit Performance Chart */}
          <div className="bg-white p-6 rounded-xl border border-gray-100 shadow-sm">
            <h3 className="text-slate-800 font-bold text-sm mb-4">Profit Performance Chart</h3>
            <div className="h-80 w-full animate-fadeIn">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart
                  data={data.chartData}
                  margin={{ top: 10, right: 10, left: -20, bottom: 0 }}
                >
                  <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#f1f5f9" />
                  <XAxis dataKey="name" tick={{ fontSize: 9 }} stroke="#94a3b8" />
                  <YAxis tick={{ fontSize: 9 }} stroke="#94a3b8" />
                  <Tooltip 
                    contentStyle={{ borderRadius: '8px', border: '1px solid #e2e8f0', fontSize: '11px' }} 
                    formatter={(value) => [`₹${(Number(value)).toLocaleString('en-IN')}`]}
                  />
                  <Legend verticalAlign="top" height={36} iconType="circle" wrapperStyle={{ fontSize: '11px' }} />
                  <Bar dataKey="revenue" fill="#6366f1" name="Sales Revenue" radius={[4, 4, 0, 0]} />
                  
                  {/* Render cost & gross profit bars only if sufficient cost data exists */}
                  {!data.insufficientCostData && <Bar dataKey="cost" fill="#f43f5e" name="Product Cost" radius={[4, 4, 0, 0]} />}
                  {!data.insufficientCostData && <Bar dataKey="profit" fill="#10b981" name="Gross Profit" radius={[4, 4, 0, 0]} />}
                </BarChart>
              </ResponsiveContainer>
            </div>
            {data.insufficientCostData && (
              <p className="text-[10px] text-gray-450 italic mt-2 text-center text-amber-600 bg-amber-50/20 p-2 border border-dashed rounded">
                Product Cost and Gross Profit trends are hidden because purchase price is not set for catalog inventory.
              </p>
            )}
          </div>

          {/* AI Profit Insights & Recommendations panels */}
          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            
            {/* Insights */}
            <div className="bg-white p-6 rounded-xl border border-gray-100 shadow-sm flex flex-col justify-between">
              <div>
                <h3 className="text-indigo-900 font-bold text-sm mb-4 flex items-center">
                  <Sparkles className="w-4 h-4 text-indigo-500 mr-2" />
                  AI Profit Insights
                </h3>
                <ul className="space-y-3.5">
                  {(data.insights || []).map((insight, idx) => (
                    <li key={idx} className="text-xs text-gray-600 flex items-start">
                      <span className="w-1.5 h-1.5 rounded-full bg-indigo-500 mt-1.5 mr-2.5 flex-shrink-0" />
                      <span>{insight}</span>
                    </li>
                  ))}
                </ul>
              </div>
            </div>

            {/* Recommendations */}
            <div className="bg-white p-6 rounded-xl border border-gray-100 shadow-sm flex flex-col justify-between bg-gradient-to-tr from-slate-50 to-white">
              <div>
                <h3 className="text-slate-800 font-bold text-sm mb-4 flex items-center">
                  <CheckCircle2 className="w-4 h-4 text-emerald-500 mr-2" />
                  AI Actionable Recommendations
                </h3>
                <ul className="space-y-3.5">
                  {(data.recommendations || []).map((rec, idx) => (
                    <li key={idx} className="text-xs text-gray-700 flex items-start">
                      <ArrowRight className="w-4 h-4 text-indigo-500 mt-0.5 mr-2 flex-shrink-0" />
                      <span>{rec}</span>
                    </li>
                  ))}
                </ul>
              </div>
            </div>

          </div>

          {/* Top Profitable Products */}
          <div className="bg-white rounded-xl border border-gray-100 shadow-sm overflow-hidden">
            <div className="p-6 border-b border-slate-50 flex justify-between items-center">
              <h3 className="text-slate-800 font-bold text-sm flex items-center">
                <Package className="w-4.5 h-4.5 text-indigo-500 mr-2" />
                Top Profitable Catalog Products
              </h3>
              <span className="text-2xs font-semibold px-2 py-1 bg-slate-100 text-slate-600 rounded">
                Sorted by net profit contribution
              </span>
            </div>
            
            <div className="overflow-x-auto">
              <table className="w-full text-slate-800 text-xs">
                <thead>
                  <tr className="bg-slate-50 border-b border-slate-100 font-semibold text-gray-500 text-left">
                    <th className="px-6 py-3.5">Product Name</th>
                    <th className="px-4 py-3.5 text-center">Quantity Sold</th>
                    <th className="px-4 py-3.5 text-right">Revenue</th>
                    <th className="px-4 py-3.5 text-right">Estimated Cost</th>
                    <th className="px-4 py-3.5 text-right">Gross Profit</th>
                    <th className="px-6 py-3.5 text-right">Profit Margin</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 font-medium">
                  {data.insufficientCostData ? (
                    <tr>
                      <td colSpan={6} className="px-6 py-10 text-center text-amber-600 bg-amber-50/10 font-semibold">
                        Insufficient product cost data available to calculate profitability rankings
                      </td>
                    </tr>
                  ) : data.topProfitableProducts.length === 0 ? (
                    <tr>
                      <td colSpan={6} className="px-6 py-12 text-center text-gray-400">
                        No transactions registered in selected filter scope.
                      </td>
                    </tr>
                  ) : (
                    data.topProfitableProducts.map((p, idx) => (
                      <tr key={idx} className="hover:bg-slate-50/50 transition-colors">
                        <td className="px-6 py-4 font-semibold text-slate-900">{p.name}</td>
                        <td className="px-4 py-4 text-center text-slate-500">{p.quantitySold}</td>
                        <td className="px-4 py-4 text-right text-gray-500">₹{p.revenue.toLocaleString('en-IN')}</td>
                        <td className="px-4 py-4 text-right text-gray-500">₹{p.cost.toLocaleString('en-IN')}</td>
                        <td className="px-4 py-4 text-right text-emerald-600 font-semibold">₹{p.profit.toLocaleString('en-IN')}</td>
                        <td className="px-6 py-4 text-right">
                          <span className={`inline-block px-1.5 py-0.5 rounded text-2xs font-extrabold ${p.profitMargin > 30 ? 'text-emerald-700 bg-emerald-50' : p.profitMargin > 15 ? 'text-indigo-700 bg-indigo-50' : 'text-amber-700 bg-amber-50'}`}>
                            {p.profitMargin}%
                          </span>
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>

          {/* Underperforming Products / Products needing attention */}
          {!data.insufficientCostData && data.productsNeedingAttention && data.productsNeedingAttention.length > 0 && (
            <div className="bg-white rounded-xl border border-rose-100 shadow-sm overflow-hidden animate-fadeIn">
              <div className="p-6 border-b border-rose-50 flex justify-between items-center bg-rose-50/10">
                <h3 className="text-rose-900 font-bold text-sm flex items-center">
                  <ShieldAlert className="w-4.5 h-4.5 text-rose-500 mr-2" />
                  Inventory Profit Review Dues
                </h3>
                <span className="text-2xs font-semibold px-2 py-1 bg-rose-50 text-rose-600 rounded">
                  Low margins or loss leakages
                </span>
              </div>
              
              <div className="overflow-x-auto">
                <table className="w-full text-slate-800 text-xs">
                  <thead>
                    <tr className="bg-rose-50/5 border-b border-rose-100 font-semibold text-rose-700/60 text-left">
                      <th className="px-6 py-3.5">Product Name</th>
                      <th className="px-4 py-3.5 text-center">Quantity Sold</th>
                      <th className="px-4 py-3.5 text-right">Revenue</th>
                      <th className="px-4 py-3.5 text-right">COGS</th>
                      <th className="px-4 py-3.5 text-right">Net Return</th>
                      <th className="px-6 py-3.5 text-right">Estimated Margin</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-rose-50 font-medium">
                    {data.productsNeedingAttention.map((p, idx) => (
                      <tr key={idx} className="hover:bg-rose-50/5 transition-colors">
                        <td className="px-6 py-4 font-semibold text-rose-950">{p.name}</td>
                        <td className="px-4 py-4 text-center text-rose-900/60">{p.quantitySold}</td>
                        <td className="px-4 py-4 text-right text-rose-900/60">₹{p.revenue.toLocaleString('en-IN')}</td>
                        <td className="px-4 py-4 text-right text-rose-900/60">₹{p.cost.toLocaleString('en-IN')}</td>
                        <td className={`px-4 py-4 text-right ${p.profit < 0 ? 'text-rose-600 font-extrabold' : 'text-rose-700'}`}>₹{p.profit.toLocaleString('en-IN')}</td>
                        <td className="px-6 py-4 text-right">
                          <span className="inline-block px-1.5 py-0.5 rounded text-2xs font-extrabold text-rose-700 bg-rose-50">
                            {p.profitMargin}%
                          </span>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          {/* Bottom Row Details: Existing Inventory / Business Analytics & PDF Export */}
          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            
            {/* Inventory Analytics */}
            <div className="md:col-span-2 bg-white p-6 rounded-xl border border-gray-100 shadow-sm flex flex-col justify-between">
              <div>
                <h3 className="text-slate-800 font-bold text-sm mb-4 flex items-center">
                  <Package className="w-4 h-4 text-indigo-500 mr-1.5" />
                  Existing Inventory & Customer Finance stats
                </h3>
                <div className="grid grid-cols-2 lg:grid-cols-4 gap-4 py-2">
                  <div className="bg-slate-50 p-4 rounded-lg border border-slate-100 text-center">
                    <span className="block text-gray-400 text-2xs font-bold uppercase mb-1">Catalog Size</span>
                    <strong className="text-slate-800 text-lg">{inventoryStats.totalItems}</strong>
                    <span className="block text-gray-400 text-10px mt-0.5">Active Products</span>
                  </div>
                  <div className="bg-slate-50 p-4 rounded-lg border border-slate-100 text-center">
                    <span className="block text-gray-400 text-2xs font-bold uppercase mb-1">Stock Valuation</span>
                    <strong className="text-slate-800 text-lg">₹{inventoryStats.totalValue.toLocaleString('en-IN', { maximumFractionDigits: 0 })}</strong>
                    <span className="block text-gray-400 text-10px mt-0.5">Asset Inventory</span>
                  </div>
                  
                  {/* Customer outstanding debt collection */}
                  <div className="bg-slate-50 p-4 rounded-lg border border-slate-100 text-center">
                    <span className="block text-gray-400 text-2xs font-bold uppercase mb-1">Outstanding dues</span>
                    <strong className="text-slate-800 text-base">₹{data.healthScoreDetails.totalOutstanding.toLocaleString('en-IN')}</strong>
                    <span className="block text-gray-450 text-[10px] mt-0.5">Debtor balances</span>
                  </div>
                  
                  {/* Overdue counts */}
                  <div className="bg-rose-50/40 p-4 rounded-lg border border-rose-100 text-center">
                    <span className="block text-rose-900/60 text-2xs font-bold uppercase mb-1 font-bold">Overdue Invoices</span>
                    <strong className="text-rose-700 text-lg">{data.healthScoreDetails.totalOverdueCount}</strong>
                    <span className="block text-rose-905/60 text-10px mt-0.5 font-bold">Pending recovery</span>
                  </div>
                </div>
              </div>
            </div>

            {/* Export and Action Panel */}
            <div className="bg-gradient-to-tr from-indigo-900 to-indigo-950 p-6 rounded-xl text-white flex flex-col justify-between shadow-md">
              <div>
                <h3 className="font-extrabold text-sm mb-2 flex items-center">
                  <FileText className="w-5 h-5 text-indigo-300 mr-2" />
                  Financial Records Export
                </h3>
                <p className="text-indigo-200 text-xs leading-relaxed">
                  Export complete business report containing sales summaries, profit indicators, health scores, and AI recommendations into a PDF document.
                </p>
              </div>

              <div className="mt-6">
                <button
                  onClick={exportPDF}
                  className="w-full py-2.5 px-4 bg-white text-indigo-900 rounded-lg text-xs font-bold uppercase tracking-wider flex items-center justify-center cursor-pointer hover:bg-slate-100 active:bg-indigo-100 transition-all duration-150 shadow-sm"
                >
                  <Download className="w-4 h-4 mr-2 text-indigo-800" />
                  Export Business Report (PDF)
                </button>
              </div>
            </div>

          </div>

        </div>
      )}
    </div>
  );
};

export default Reports;
