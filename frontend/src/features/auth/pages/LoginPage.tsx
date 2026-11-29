import { Link } from 'react-router-dom';
import { Wallet } from 'lucide-react';

export function LoginPage() {
  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-50 px-4">
      <div className="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-8 shadow-sm">
        <div className="mb-6 flex items-center gap-2">
          <Wallet className="h-6 w-6 text-emerald-600" />
          <h1 className="text-xl font-semibold">Sign in to Finance Tracker</h1>
        </div>
        <p className="text-sm text-slate-600">
          Login form scaffold — ready to wire up with React Hook Form + Zod and{' '}
          <code className="rounded bg-slate-100 px-1 py-0.5 text-xs">
            POST /api/v1/auth/login
          </code>
          .
        </p>
        <p className="mt-6 text-center text-sm text-slate-500">
          Don&apos;t have an account?{' '}
          <Link
            to="/register"
            className="font-medium text-emerald-600 hover:underline"
          >
            Register
          </Link>
        </p>
      </div>
    </div>
  );
}
