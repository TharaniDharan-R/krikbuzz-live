import { Link, useLocation } from 'react-router-dom';
import { Radio, LogOut, Shield, User } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export default function Navbar() {
  const { user, isAuthenticated, isAdmin, logout } = useAuth();
  const location = useLocation();

  return (
    <header className="sticky top-0 z-30 border-b border-pitch-700/80 bg-pitch-900/90 backdrop-blur">
      <nav
        className="mx-auto flex max-w-7xl items-center justify-between px-4 py-3 sm:px-6"
        aria-label="Main navigation"
      >
        <Link to="/" className="flex items-center gap-2.5">
          <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-emerald-500/20 text-emerald-400 ring-1 ring-emerald-500/40">
            <Radio className="h-5 w-5" aria-hidden="true" />
          </span>
          <div className="leading-tight">
            <span className="block text-base font-extrabold tracking-tight text-white">
              Krikbuzz <span className="text-emerald-400">Live</span>
            </span>
            <span className="hidden text-[11px] text-slate-400 sm:block">
              Real-Time Match Centre
            </span>
          </div>
        </Link>

        <div className="flex items-center gap-2 sm:gap-3">
          <Link
            to="/matches/demo"
            className={`hidden rounded-lg px-3 py-1.5 text-sm font-medium transition sm:inline-flex ${
              location.pathname === '/matches/demo'
                ? 'bg-emerald-500/15 text-emerald-300 ring-1 ring-emerald-500/30'
                : 'text-slate-300 hover:bg-pitch-800 hover:text-white'
            }`}
          >
            Demo Match
          </Link>

          {isAuthenticated ? (
            <div className="flex items-center gap-2">
              <div className="flex items-center gap-2 rounded-lg bg-pitch-800 px-2.5 py-1.5 text-xs sm:text-sm">
                {isAdmin ? (
                  <Shield className="h-4 w-4 text-amber-400" aria-hidden="true" />
                ) : (
                  <User className="h-4 w-4 text-emerald-400" aria-hidden="true" />
                )}
                <span className="max-w-[110px] truncate font-medium text-slate-100 sm:max-w-[160px]">
                  {user?.name}
                </span>
                <span
                  className={`rounded px-1.5 py-0.5 text-[10px] font-bold uppercase tracking-wide ${
                    isAdmin
                      ? 'bg-amber-500/20 text-amber-300'
                      : 'bg-emerald-500/20 text-emerald-300'
                  }`}
                >
                  {user?.role}
                </span>
              </div>
              <button
                type="button"
                onClick={logout}
                className="inline-flex items-center gap-1.5 rounded-lg border border-pitch-700 bg-pitch-850 px-2.5 py-1.5 text-xs font-medium text-slate-300 transition hover:border-red-500/50 hover:text-red-300 sm:text-sm"
                aria-label="Log out"
              >
                <LogOut className="h-4 w-4" aria-hidden="true" />
                <span className="hidden sm:inline">Logout</span>
              </button>
            </div>
          ) : (
            <div className="flex items-center gap-2">
              <Link
                to="/login"
                className="rounded-lg px-3 py-1.5 text-sm font-medium text-slate-200 transition hover:bg-pitch-800"
              >
                Log in
              </Link>
              <Link
                to="/signup"
                className="rounded-lg bg-emerald-500 px-3 py-1.5 text-sm font-semibold text-pitch-950 transition hover:bg-emerald-400"
              >
                Sign up
              </Link>
            </div>
          )}
        </div>
      </nav>
    </header>
  );
}
