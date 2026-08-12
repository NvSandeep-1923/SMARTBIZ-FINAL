import React from 'react';
import { AlertTriangle, Terminal } from 'lucide-react';

export const SupabaseConfigError: React.FC = () => {
  return (
    <div className="min-h-screen bg-gray-50 flex flex-col justify-center py-12 sm:px-6 lg:px-8">
      <div className="sm:mx-auto sm:w-full sm:max-w-md">
        <div className="flex justify-center">
          <div className="rounded-full bg-amber-100 p-3">
            <AlertTriangle className="h-10 w-10 text-amber-600" />
          </div>
        </div>
        <h2 className="mt-4 text-center text-2xl font-bold tracking-tight text-gray-900">
          Supabase Configuration Required
        </h2>
        <p className="mt-2 text-center text-sm text-gray-600">
          The SMARTBIZ web application is missing required Supabase environment variables.
        </p>
      </div>

      <div className="mt-8 sm:mx-auto sm:w-full sm:max-w-xl">
        <div className="bg-white py-8 px-6 shadow sm:rounded-lg sm:px-10 border border-gray-200">
          <h3 className="text-base font-semibold text-gray-900 mb-4 flex items-center gap-2">
            <Terminal className="h-5 w-5 text-indigo-600" />
            Setup Instructions
          </h3>

          <div className="space-y-4 text-sm text-gray-700">
            <div className="rounded-md bg-amber-50 p-4 border border-amber-200">
              <p className="font-medium text-amber-800">For Local Development:</p>
              <p className="mt-1 text-amber-700">
                Create a <code className="bg-amber-100 px-1 py-0.5 rounded text-amber-900 font-mono">.env.local</code> file inside <code className="bg-amber-100 px-1 py-0.5 rounded text-amber-900 font-mono">SMARTBIZ - WEB/web/</code> with:
              </p>
              <pre className="mt-2 p-2 bg-gray-900 text-green-400 rounded text-xs overflow-x-auto font-mono">
{`VITE_SUPABASE_URL=https://your-project-id.supabase.co
VITE_SUPABASE_ANON_KEY=your-anon-key-here`}
              </pre>
            </div>

            <div className="rounded-md bg-blue-50 p-4 border border-blue-200">
              <p className="font-medium text-blue-800">For GitHub Pages Production Deployment:</p>
              <p className="mt-1 text-blue-700">
                Configure repository Secrets in GitHub Settings under <code className="bg-blue-100 px-1 py-0.5 rounded text-blue-900 font-mono">Settings &gt; Secrets &amp; variables &gt; Actions</code>:
              </p>
              <ul className="mt-2 space-y-1 text-xs list-disc list-inside font-mono text-blue-900">
                <li><span className="font-bold">VITE_SUPABASE_URL</span></li>
                <li><span className="font-bold">VITE_SUPABASE_ANON_KEY</span></li>
              </ul>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};
