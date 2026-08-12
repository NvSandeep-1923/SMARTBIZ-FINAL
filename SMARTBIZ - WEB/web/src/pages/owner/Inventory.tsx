import { useEffect, useState } from 'react';
import { supabase } from '../../lib/supabase';
import { Product, Inventory as InventoryType } from '../../types';
import { Loader2, AlertTriangle } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';

const Inventory = () => {
  const { profile } = useAuth();
  const [items, setItems] = useState<{ product: Product, inventory: InventoryType }[]>([]);
  const [loading, setLoading] = useState(true);

  const fetchInventory = async () => {
    try {
      setLoading(true);
      const { data: products, error: prodError } = await supabase
        .from('products')
        .select('*')
        .eq('business_id', profile?.business_id);

      if (prodError) throw prodError;

      if (products && products.length > 0) {
        const { data: inventoryData, error: invError } = await supabase
          .from('inventory')
          .select('*')
          .in('product_id', products.map(p => p.id));

        if (invError) throw invError;

        const combined = products.map(p => ({
          product: p as Product,
          inventory: inventoryData?.find(i => i.product_id === p.id) as InventoryType
        })).filter(item => item.inventory !== undefined);

        setItems(combined);
      }
    } catch (err) {
      console.error('Failed to load inventory', err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (profile?.business_id) fetchInventory();
    
    const channel = supabase.channel('owner_inventory_changes')
      .on('postgres_changes', { event: '*', schema: 'public', table: 'inventory' }, () => {
        fetchInventory();
      })
      .subscribe();

    return () => {
      supabase.removeChannel(channel);
    };
  }, [profile]);

  const updateQuantity = async (id: string, newQty: number) => {
    if (newQty < 0) return;
    try {
      await supabase.from('inventory').update({ quantity: newQty, last_updated: new Date().toISOString() }).eq('id', id);
      fetchInventory();
    } catch (err) {
      console.error('Failed to update inventory', err);
    }
  };

  if (loading && items.length === 0) {
    return (
      <div className="flex justify-center h-64 items-center">
        <Loader2 className="animate-spin h-8 w-8 text-indigo-600" />
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex justify-between items-center">
        <h1 className="text-2xl font-bold text-gray-900">Inventory Management</h1>
      </div>

      <div className="bg-white shadow overflow-hidden sm:rounded-lg">
        <table className="min-w-full divide-y divide-gray-200">
          <thead className="bg-gray-50">
            <tr>
              <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Product</th>
              <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Status</th>
              <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Quantity</th>
              <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Low Stock Threshold</th>
            </tr>
          </thead>
          <tbody className="bg-white divide-y divide-gray-200">
            {items.map((item) => {
              const isLowStock = item.inventory.quantity <= item.inventory.low_stock_threshold;
              
              return (
                <tr key={item.inventory.id}>
                  <td className="px-6 py-4 whitespace-nowrap">
                    <div className="text-sm font-medium text-gray-900">{item.product.name}</div>
                    <div className="text-xs text-gray-500">{item.product.category}</div>
                  </td>
                  <td className="px-6 py-4 whitespace-nowrap">
                    {isLowStock ? (
                      <span className="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium bg-red-100 text-red-800">
                        <AlertTriangle className="w-3 h-3 mr-1" />
                        Low Stock
                      </span>
                    ) : (
                      <span className="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium bg-green-100 text-green-800">
                        In Stock
                      </span>
                    )}
                  </td>
                  <td className="px-6 py-4 whitespace-nowrap">
                    <div className="flex items-center space-x-2">
                      <button 
                        onClick={() => updateQuantity(item.inventory.id, item.inventory.quantity - 1)}
                        className="p-1 rounded-md bg-gray-100 text-gray-600 hover:bg-gray-200"
                      >-</button>
                      <span className="w-8 text-center text-sm font-medium text-gray-900">{item.inventory.quantity}</span>
                      <button 
                        onClick={() => updateQuantity(item.inventory.id, item.inventory.quantity + 1)}
                        className="p-1 rounded-md bg-gray-100 text-gray-600 hover:bg-gray-200"
                      >+</button>
                    </div>
                  </td>
                  <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-500">
                    {item.inventory.low_stock_threshold}
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
    </div>
  );
};

export default Inventory;
