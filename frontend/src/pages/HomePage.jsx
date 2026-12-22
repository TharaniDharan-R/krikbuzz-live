import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Radio, ArrowRight, RefreshCw, Trophy, MessageSquare, Bot } from 'lucide-react';
import { fetchMatches } from '../api/matchApi';
import { extractErrorMessage } from '../api/client';

export default function HomePage() {
  const [matches, setMatches] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadMatches = async () => {
    setError('');
    setLoading(true);
    try {
      const data = await fetchMatches();
      setMatches(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(extractErrorMessage(err, 'Unable to load matches. Is the backend running?'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadMatches();
  }, []);

  return (
    <main className="mx-auto max-w-6xl px-4 py-8 sm:px-6 sm:py-12">
      <section className="mb-10 rounded-3xl border border-pitch-700/70 bg-gradient-to-br from-pitch-850 via-pitch-900 to-pitch-950 p-6 sm:p-10">
        <div className="inline-flex items-center gap-2 rounded-full bg-emerald-500/15 px-3 py-1 text-xs font-semibold text-emerald-300 ring-1 ring-emerald-500/30">
          <Radio className="h-3.5 w-3.5" aria-hidden="true" />
          Live WebSocket Match Centre
        </div>
        <h1 className="mt-4 text-3xl font-extrabold tracking-tight text-white sm:text-4xl">
          Every ball, prediction, and AI insight — <span className="text-emerald-400">live</span>.
        </h1>
        <p className="mt-3 max-w-2xl text-sm leading-relaxed text-slate-300 sm:text-base">
          Watch the continuous 2.5-second cricket simulator with ordered WebSocket replay,
          predict next-over runs for leaderboard points, chat with fans, and ask grounded AI
          questions backed directly by MongoDB match stats.
        </p>

        <div className="mt-6 grid gap-3 sm:grid-cols-3">
          <div className="flex items-center gap-2.5 rounded-xl bg-pitch-900/70 p-3 text-xs text-slate-300 ring-1 ring-pitch-700/60">
            <Trophy className="h-4 w-4 shrink-0 text-amber-400" aria-hidden="true" />
            <span>Next-over predictions & live leaderboard</span>
          </div>
          <div className="flex items-center gap-2.5 rounded-xl bg-pitch-900/70 p-3 text-xs text-slate-300 ring-1 ring-pitch-700/60">
            <MessageSquare className="h-4 w-4 shrink-0 text-emerald-400" aria-hidden="true" />
            <span>Moderated fan chat (5 msgs / 10s)</span>
          </div>
          <div className="flex items-center gap-2.5 rounded-xl bg-pitch-900/70 p-3 text-xs text-slate-300 ring-1 ring-pitch-700/60">
            <Bot className="h-4 w-4 shrink-0 text-blue-400" aria-hidden="true" />
            <span>Async AI commentary & grounded Q&A</span>
          </div>
        </div>
      </section>

      <section aria-label="Available matches">
        <div className="mb-4 flex items-center justify-between">
          <h2 className="text-lg font-bold text-white">Live & Demo Matches</h2>
          <button
            type="button"
            onClick={loadMatches}
            className="inline-flex items-center gap-1.5 rounded-lg border border-pitch-700 bg-pitch-900 px-3 py-1.5 text-xs font-medium text-slate-300 hover:bg-pitch-800"
          >
            <RefreshCw className="h-3.5 w-3.5" aria-hidden="true" />
            Refresh
          </button>
        </div>

        {loading ? (
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="h-40 animate-pulse rounded-2xl border border-pitch-800 bg-pitch-900" />
          </div>
        ) : error ? (
          <div
            role="alert"
            className="rounded-2xl border border-red-500/40 bg-red-500/10 p-6 text-center text-sm text-red-200"
          >
            <p>{error}</p>
            <button
              type="button"
              onClick={loadMatches}
              className="mt-3 rounded-lg bg-red-500 px-4 py-1.5 text-xs font-semibold text-white hover:bg-red-400"
            >
              Retry
            </button>
          </div>
        ) : matches.length === 0 ? (
          <div className="rounded-2xl border border-pitch-700 bg-pitch-900 p-8 text-center text-sm text-slate-400">
            No matches found yet. Start the backend to initialize the <code>demo</code> match.
          </div>
        ) : (
          <div className="grid gap-4 sm:grid-cols-2">
            {matches.map((m) => (
              <Link
                key={m.matchId}
                to={`/matches/${m.matchId}`}
                className="group block rounded-2xl border border-pitch-700/80 bg-pitch-900 p-5 transition hover:border-emerald-500/60 hover:bg-pitch-850"
              >
                <div className="flex items-center justify-between gap-2">
                  <span className="inline-flex items-center gap-1.5 rounded-full bg-red-500/15 px-2.5 py-0.5 text-[11px] font-semibold text-red-300 ring-1 ring-red-500/30">
                    <span className="h-1.5 w-1.5 animate-pulse rounded-full bg-red-500" />
                    {m.paused ? 'PAUSED' : m.status || 'LIVE'}
                  </span>
                  <span className="font-mono text-xs text-slate-400">
                    ID: {m.matchId} · C{m.cycle}
                  </span>
                </div>

                <h3 className="mt-3 text-lg font-bold text-white group-hover:text-emerald-300">
                  {m.title}
                </h3>

                <div className="mt-3 flex items-baseline justify-between gap-2">
                  <div>
                    <p className="text-xs text-slate-400">{m.battingTeam} batting</p>
                    <p className="font-mono text-2xl font-bold text-white tabular-nums">
                      {m.runs}/{m.wickets}{' '}
                      <span className="text-sm font-normal text-slate-400">
                        ({m.oversDisplay} ov)
                      </span>
                    </p>
                  </div>
                  <div className="text-right">
                    <p className="text-xs text-slate-400">Run Rate</p>
                    <p className="font-mono text-lg font-bold text-emerald-400 tabular-nums">
                      {Number(m.runRate ?? 0).toFixed(2)}
                    </p>
                  </div>
                </div>

                <div className="mt-4 flex items-center justify-between border-t border-pitch-800 pt-3 text-xs font-semibold text-emerald-400">
                  <span>Open Live Match Centre</span>
                  <ArrowRight
                    className="h-4 w-4 transition group-hover:translate-x-1"
                    aria-hidden="true"
                  />
                </div>
              </Link>
            ))}
          </div>
        )}
      </section>
    </main>
  );
}
