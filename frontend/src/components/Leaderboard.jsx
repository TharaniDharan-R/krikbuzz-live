import { Trophy } from 'lucide-react';

export default function Leaderboard({ entries }) {
  return (
    <section
      aria-label="Prediction leaderboard"
      className="rounded-2xl border border-pitch-700/80 bg-pitch-900/90 p-4"
    >
      <div className="flex items-center gap-2">
        <Trophy className="h-4 w-4 text-amber-400" aria-hidden="true" />
        <h2 className="text-sm font-bold uppercase tracking-wide text-slate-100">
          Leaderboard
        </h2>
      </div>

      {entries.length === 0 ? (
        <p className="mt-3 text-xs text-slate-400">
          No settled predictions yet. Predict the next over to appear here!
        </p>
      ) : (
        <ol className="mt-3 space-y-1.5">
          {entries.slice(0, 10).map((entry) => (
            <li
              key={entry.userId}
              className="flex items-center justify-between rounded-xl bg-pitch-850 px-3 py-2 text-xs"
            >
              <div className="flex min-w-0 items-center gap-2.5">
                <span
                  className={`flex h-6 w-6 shrink-0 items-center justify-center rounded-full font-mono text-[11px] font-bold ${
                    entry.rank === 1
                      ? 'bg-amber-500/25 text-amber-300'
                      : entry.rank === 2
                      ? 'bg-slate-400/25 text-slate-200'
                      : entry.rank === 3
                      ? 'bg-orange-500/25 text-orange-300'
                      : 'bg-pitch-800 text-slate-400'
                  }`}
                >
                  {entry.rank}
                </span>
                <div className="min-w-0">
                  <p className="truncate font-semibold text-white">{entry.name}</p>
                  <p className="text-[10px] text-slate-400">
                    {entry.predictionsSettled} settled · {entry.exactHits} exact
                  </p>
                </div>
              </div>
              <span className="font-mono text-sm font-bold text-emerald-400 tabular-nums">
                {entry.points}
              </span>
            </li>
          ))}
        </ol>
      )}
    </section>
  );
}
