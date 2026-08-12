import { useEffect, useState } from 'react';
import { supabase } from '../../lib/supabase';
import { Product, Inventory } from '../../types';
import { Search, ShoppingCart, Loader2 } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { useNavigate } from 'react-router-dom';

const CustomerDashboard = () => {
  const [products, setProducts] = useState<Product[]>([]);
  const [inventory, setInventory] = useState<Record<string, Inventory>>({});
  const [loading, setLoading] = useState(true);
  const [searchQuery, setSearchQuery] = useState('');
  const [category, setCategory] = useState<string | null>(null);
  const [cart, setCart] = useState<Record<string, number>>({});
  
  const { } = useAuth();
  const navigate = useNavigate();

  useEffect(() => {
    const fetchCatalog = async () => {
      try {
        // Find default business like Android app
        const { data: businesses, error: bizError } = await supabase
          .from('businesses')
          .select('*')
          .limit(1);

        if (bizError) throw bizError;

        if (businesses && businesses.length > 0) {
          const defaultBusinessId = businesses[0].id;

          const { data: prods, error: prodError } = await supabase
            .from('products')
            .select('*')
            .eq('business_id', defaultBusinessId)
            .eq('status', 'ACTIVE');
          
          if (prodError) throw prodError;
          setProducts(prods as Product[]);

          const { data: invs, error: invError } = await supabase
            .from('inventory')
            .select('*')
            .in('product_id', prods?.map(p => p.id) || []);
            
          if (invError) throw invError;
          
          const invMap: Record<string, Inventory> = {};
          invs?.forEach((inv) => {
            invMap[inv.product_id] = inv as Inventory;
          });
          setInventory(invMap);
        }
      } catch (err) {
        console.error('Failed to load catalog', err);
      } finally {
        setLoading(false);
      }
    };

    fetchCatalog();

    const channel = supabase.channel('inventory_changes')
      .on('postgres_changes', { event: '*', schema: 'public', table: 'inventory' }, () => {
        // For simplicity, refetch everything or just update specific items
        fetchCatalog();
      })
      .subscribe();

    return () => {
      supabase.removeChannel(channel);
    };
  }, []);

  const filteredProducts = products.filter(p => {
    const matchesSearch = p.name.toLowerCase().includes(searchQuery.toLowerCase()) || 
                          p.category?.toLowerCase().includes(searchQuery.toLowerCase());
    const matchesCategory = category ? p.category === category : true;
    return matchesSearch && matchesCategory;
  });

  const categories = Array.from(new Set(products.map(p => p.category).filter(Boolean)));

  const addToCart = (productId: string) => {
    setCart(prev => ({ ...prev, [productId]: (prev[productId] || 0) + 1 }));
  };

  const removeFromCart = (productId: string) => {
    setCart(prev => {
      const current = prev[productId] || 0;
      if (current <= 1) {
        const { [productId]: _, ...rest } = prev;
        return rest;
      }
      return { ...prev, [productId]: current - 1 };
    });
  };

  const cartItemCount = Object.values(cart).reduce((a, b) => a + b, 0);

  if (loading) {
    return (
      <div className="flex items-center justify-center h-64">
        <Loader2 className="animate-spin h-8 w-8 text-indigo-600" />
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
        <h1 className="text-2xl font-bold text-gray-900">Products</h1>
        <div className="flex items-center gap-4">
          <div className="relative flex-1 md:w-64">
            <div className="absolute inset-y-0 left-0 pl-3 flex items-center pointer-events-none">
              <Search className="h-5 w-5 text-gray-400" />
            </div>
            <input
              type="text"
              placeholder="Search products..."
              className="block w-full pl-10 pr-3 py-2 border border-gray-300 rounded-md leading-5 bg-white placeholder-gray-500 focus:outline-none focus:placeholder-gray-400 focus:ring-1 focus:ring-indigo-500 focus:border-indigo-500 sm:text-sm transition duration-150 ease-in-out"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
            />
          </div>
          <button 
            onClick={() => navigate('/customer/cart', { state: { cart, products } })}
            className="relative p-2 text-gray-400 hover:text-gray-500 bg-white border rounded-md shadow-sm"
          >
            <ShoppingCart className="h-5 w-5" />
            {cartItemCount > 0 && (
              <span className="absolute top-0 right-0 inline-flex items-center justify-center px-2 py-1 text-xs font-bold leading-none text-white transform translate-x-1/2 -translate-y-1/2 bg-indigo-600 rounded-full">
                {cartItemCount}
              </span>
            )}
          </button>
        </div>
      </div>

      {categories.length > 0 && (
        <div className="flex gap-2 overflow-x-auto pb-2">
          <button
            onClick={() => setCategory(null)}
            className={`px-4 py-1 rounded-full text-sm font-medium whitespace-nowrap transition-colors ${!category ? 'bg-indigo-600 text-white' : 'bg-white text-gray-700 hover:bg-gray-50 border'}`}
          >
            All
          </button>
          {categories.map(cat => (
            <button
              key={cat as string}
              onClick={() => setCategory(cat as string)}
              className={`px-4 py-1 rounded-full text-sm font-medium whitespace-nowrap transition-colors ${category === cat ? 'bg-indigo-600 text-white' : 'bg-white text-gray-700 hover:bg-gray-50 border'}`}
            >
              {cat}
            </button>
          ))}
        </div>
      )}

      {filteredProducts.length === 0 ? (
        <div className="text-center py-12 bg-white rounded-lg border border-dashed border-gray-300">
          <ShoppingCart className="mx-auto h-12 w-12 text-gray-400" />
          <h3 className="mt-2 text-sm font-medium text-gray-900">No products found</h3>
          <p className="mt-1 text-sm text-gray-500">
            {searchQuery ? 'Try adjusting your search or filters.' : 'There are currently no products available.'}
          </p>
        </div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-6">
          {filteredProducts.map((product) => {
            const currentInv = inventory[product.id];
            const stock = currentInv?.quantity || 0;
            const inCart = cart[product.id] || 0;

            return (
              <div key={product.id} className="bg-white rounded-xl shadow-sm border overflow-hidden flex flex-col hover:shadow-md transition-shadow">
                <div className="aspect-w-3 aspect-h-2 bg-gray-100 flex items-center justify-center p-6 text-gray-400">
                  {/* Placeholder for image */}
                  <span className="text-4xl font-bold opacity-20">{product.name.charAt(0)}</span>
                </div>
                <div className="p-4 flex-1 flex flex-col">
                  <div className="flex justify-between items-start mb-2">
                    <h3 className="text-lg font-medium text-gray-900 truncate pr-2" title={product.name}>
                      {product.name}
                    </h3>
                    <span className="text-lg font-bold text-indigo-600">₹{product.price.toFixed(2)}</span>
                  </div>
                  <p className="text-sm text-gray-500 line-clamp-2 mb-4 flex-1">{product.description || 'No description available.'}</p>
                  
                  <div className="flex items-center justify-between mt-auto">
                    <span className={`text-xs font-medium px-2 py-1 rounded-full ${stock > 0 ? 'bg-green-100 text-green-800' : 'bg-red-100 text-red-800'}`}>
                      {stock > 0 ? `${stock} in stock` : 'Out of stock'}
                    </span>
                    
                    {inCart > 0 ? (
                      <div className="flex items-center gap-2">
                        <button onClick={() => removeFromCart(product.id)} className="w-8 h-8 flex items-center justify-center rounded-full bg-gray-100 text-gray-700 hover:bg-gray-200">-</button>
                        <span className="font-medium text-gray-900 w-4 text-center">{inCart}</span>
                        <button 
                          onClick={() => addToCart(product.id)} 
                          disabled={inCart >= stock}
                          className="w-8 h-8 flex items-center justify-center rounded-full bg-gray-100 text-gray-700 hover:bg-gray-200 disabled:opacity-50"
                        >
                          +
                        </button>
                      </div>
                    ) : (
                      <button
                        onClick={() => addToCart(product.id)}
                        disabled={stock <= 0}
                        className="px-4 py-2 bg-indigo-600 text-white text-sm font-medium rounded-md hover:bg-indigo-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-indigo-500 disabled:opacity-50 disabled:cursor-not-allowed transition-colors"
                      >
                        Add to Cart
                      </button>
                    )}
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};

export default CustomerDashboard;
