import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { UserPlus } from 'lucide-react';
import { signupUser } from '../api/authApi';
import { extractErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';

export default function SignupPage() {
  const { saveSession } = useAuth();
  const navigate = useNavigate();
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const data = await signupUser({ name, email, password });
      saveSession(data.token, data.user);
      navigate('/matches/demo');
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not create account.'));
    } finally {
      setLoading(false);
    }
  };

  return (
    <main className="mx-auto flex max-w-md flex-col px-4 py-12">
      <div className="rounded-2xl border border-pitch-700/80 bg-pitch-900 p-6 shadow-xl sm:p-8">
        <div className="mb-6 flex items-center gap-3">
          <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-emerald-500/15 text-emerald-400">
            <UserPlus className="h-5 w-5" aria-hidden="true" />
          </span>
          <div>
            <h1 className="text-xl font-bold text-white">Join as a Fan</h1>
            <p className="text-xs text-slate-400">
              All new signups receive the <strong>FAN</strong> role automatically.
            </p>
          </div>
        </div>

        <form onSubmit={handleSubmit} className="space-y-4">
          {error && (
            <div role="alert" className="rounded-xl bg-red-500/15 p-3 text-xs text-red-200">
              {error}
            </div>
          )}

          <div>
            <label htmlFor="signup-name" className="mb-1 block text-xs font-medium text-slate-300">
              Full Name
            </label>
            <input
              id="signup-name"
              type="text"
              required
              minLength={2}
              maxLength={60}
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="Arjun Kumar"
              className="w-full rounded-xl border border-pitch-700 bg-pitch-850 px-3.5 py-2.5 text-sm text-white placeholder-slate-500"
            />
          </div>

          <div>
            <label htmlFor="signup-email" className="mb-1 block text-xs font-medium text-slate-300">
              Email
            </label>
            <input
              id="signup-email"
              type="email"
              required
              autoComplete="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="fan@example.com"
              className="w-full rounded-xl border border-pitch-700 bg-pitch-850 px-3.5 py-2.5 text-sm text-white placeholder-slate-500"
            />
          </div>

          <div>
            <label
              htmlFor="signup-password"
              className="mb-1 block text-xs font-medium text-slate-300"
            >
              Password (min 6 characters)
            </label>
            <input
              id="signup-password"
              type="password"
              required
              minLength={6}
              autoComplete="new-password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Create a strong password"
              className="w-full rounded-xl border border-pitch-700 bg-pitch-850 px-3.5 py-2.5 text-sm text-white placeholder-slate-500"
            />
          </div>

          <button
            type="submit"
            disabled={loading}
            className="w-full rounded-xl bg-emerald-500 py-2.5 text-sm font-semibold text-pitch-950 transition hover:bg-emerald-400 disabled:opacity-60"
          >
            {loading ? 'Creating account…' : 'Create account'}
          </button>
        </form>

        <p className="mt-5 text-center text-xs text-slate-400">
          Already have an account?{' '}
          <Link to="/login" className="font-semibold text-emerald-400 hover:underline">
            Log in
          </Link>
        </p>
      </div>
    </main>
  );
}
