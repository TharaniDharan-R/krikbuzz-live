import { Sparkles } from 'lucide-react';

function badgeStyle(ball) {
  if (ball.wicket) return 'bg-red-500 text-white ring-red-400/60';
  if (ball.extraType === 'WIDE' || ball.extraType === 'NO_BALL') {
    return 'bg-purple-500/25 text-purple-200 ring-purple-400/40';
  }
  if (ball.batRuns === 6) return 'bg-amber-500 text-pitch-950 ring-amber-300/60';
  if (ball.batRuns === 4) return 'bg-blue-500 text-white ring-blue-300/60';
  if (ball.runs === 0) return 'bg-pitch-800 text-slate-300 ring-pitch-600/60';
  return 'bg-emerald-500/20 text-emerald-200 ring-emerald-400/40';
}

export default function BallFeed({ balls }) {
  return (
    <section
      aria-label="Ball-by-ball feed"
      className="flex flex-col rounded-2xl border border-pitch-700/80 bg-pitch-900/90"
    >
      <div className="flex items-center justify-between border-b border-pitch-700/70 px-4 py-3">
        <h2 className="text-sm font-bold uppercase tracking-wide text-slate-100">
          Ball-by-Ball & AI Commentary
        </h2>
        <span className="text-xs text-slate-400 tabular-nums">{balls.length} deliveries</span>
      </div>

      {balls.length === 0 ? (
        <div className="p-8 text-center text-sm text-slate-400">
          Waiting for the first delivery… the simulator bowls every 2.5 seconds.
        </div>
      ) : (
        <ul className="scroll-thin max-h-[430px] divide-y divide-pitch-800 overflow-y-auto px-4">
          {balls.map((b) => (
            <li key={b.seq} className="flex gap-3 py-3">
              <div className="flex shrink-0 flex-col items-center gap-1 pt-0.5">
                <span
                  className={`flex h-9 w-11 items-center justify-center rounded-lg font-mono text-xs font-bold ring-1 ${badgeStyle(
                    b
                  )}`}
                >
                  {b.eventLabel || (b.wicket ? 'W' : b.runs)}
                </span>
                <span className="font-mono text-[10px] text-slate-400 tabular-nums">
                  {b.over}.{b.ball}
                </span>
              </div>

              <div className="min-w-0 flex-1">
                <div className="flex flex-wrap items-center justify-between gap-1 text-xs">
                  <span className="font-semibold text-slate-200">
                    {b.bowler} to {b.batsman}
                  </span>
                  <span className="font-mono text-[11px] text-slate-400 tabular-nums">
                    C{b.cycle} · I{b.innings} · #{b.seq}
                  </span>
                </div>

                {b.commentary ? (
                  <p className="mt-1 flex items-start gap-1.5 text-sm leading-snug text-slate-200">
                    <Sparkles
                      className="mt-0.5 h-3.5 w-3.5 shrink-0 text-emerald-400"
                      aria-hidden="true"
                    />
                    <span>{b.commentary}</span>
                  </p>
                ) : (
                  <p className="mt-1 text-xs italic text-slate-500">
                    Generating AI commentary…
                  </p>
                )}

                <p className="mt-1 text-[11px] text-slate-400 tabular-nums">
                  Score: {b.totalRuns}/{b.totalWickets} ({b.oversDisplay} ov) · RR{' '}
                  {Number(b.runRate ?? 0).toFixed(2)}
                  {!b.legal && ' · Extra (re-bowl)'}
                </p>
              </div>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
