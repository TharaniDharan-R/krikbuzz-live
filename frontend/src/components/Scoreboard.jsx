import { Activity, Wifi, WifiOff } from 'lucide-react';

function StatusBadge({ wsStatus, matchPaused }) {
  if (matchPaused) {
    return (
      <span className="inline-flex items-center gap-1.5 rounded-full bg-amber-500/15 px-2.5 py-1 text-xs font-semibold text-amber-300 ring-1 ring-amber-500/30">
        <Activity className="h-3.5 w-3.5" aria-hidden="true" />
        PAUSED
      </span>
    );
  }
  if (wsStatus === 'live') {
    return (
      <span className="inline-flex items-center gap-1.5 rounded-full bg-red-500/15 px-2.5 py-1 text-xs font-semibold text-red-300 ring-1 ring-red-500/40">
        <span className="h-2 w-2 animate-pulse rounded-full bg-red-500" aria-hidden="true" />
        LIVE
      </span>
    );
  }
  return (
    <span className="inline-flex items-center gap-1.5 rounded-full bg-pitch-800 px-2.5 py-1 text-xs font-medium text-slate-300 ring-1 ring-pitch-700">
      {wsStatus === 'reconnecting' ? (
        <WifiOff className="h-3.5 w-3.5 text-amber-400" aria-hidden="true" />
      ) : (
        <Wifi className="h-3.5 w-3.5 text-emerald-400" aria-hidden="true" />
      )}
      {wsStatus === 'reconnecting' ? 'RECONNECTING…' : 'CONNECTING…'}
    </span>
  );
}

export default function Scoreboard({ state, wsStatus }) {
  if (!state) return null;

  const strikerStat = state.battingStats?.[state.striker];
  const nonStrikerStat = state.battingStats?.[state.nonStriker];
  const bowlerStat = state.bowlingStats?.[state.bowler];

  const formatBowlerOvers = (balls = 0) => `${Math.floor(balls / 6)}.${balls % 6}`;

  return (
    <section
      aria-label="Live scoreboard"
      aria-live="polite"
      className="overflow-hidden rounded-2xl border border-pitch-700/80 bg-gradient-to-br from-pitch-850 via-pitch-900 to-pitch-950 shadow-xl"
    >
      <div className="flex flex-wrap items-center justify-between gap-2 border-b border-pitch-700/70 bg-pitch-850/70 px-4 py-3 sm:px-6">
        <div>
          <h1 className="text-base font-bold text-white sm:text-lg">{state.title}</h1>
          <p className="text-xs text-slate-400">
            Innings {state.innings} of 2 · {state.totalOversPerInnings} Overs · Cycle #{state.cycle} · Seq #{state.lastSeq}
          </p>
        </div>
        <StatusBadge wsStatus={wsStatus} matchPaused={state.paused} />
      </div>

      <div className="grid gap-5 p-4 sm:grid-cols-12 sm:p-6">
        <div className="sm:col-span-7">
          <p className="text-xs font-semibold uppercase tracking-wider text-emerald-400">
            {state.battingTeam} Batting
          </p>
          <div className="mt-1 flex flex-wrap items-baseline gap-x-4 gap-y-1">
            <span className="font-mono text-4xl font-bold tracking-tight text-white tabular-nums sm:text-5xl">
              {state.runs}/{state.wickets}
            </span>
            <span className="font-mono text-lg text-slate-300 tabular-nums sm:text-xl">
              ({state.oversDisplay} / {state.totalOversPerInnings}.0 ov)
            </span>
          </div>

          <div className="mt-3 flex flex-wrap gap-2 text-xs">
            <span className="rounded-lg bg-pitch-800 px-2.5 py-1 text-slate-200">
              CRR:{' '}
              <strong className="font-mono text-emerald-300 tabular-nums">
                {Number(state.runRate ?? 0).toFixed(2)}
              </strong>
            </span>
            <span className="rounded-lg bg-pitch-800 px-2.5 py-1 text-slate-200">
              Legal balls:{' '}
              <strong className="font-mono text-white tabular-nums">{state.legalBalls}</strong>
            </span>
            {state.target != null && (
              <span className="rounded-lg bg-blue-500/15 px-2.5 py-1 text-blue-200 ring-1 ring-blue-500/30">
                Target:{' '}
                <strong className="font-mono tabular-nums">{state.target}</strong> · RRR{' '}
                <strong className="font-mono tabular-nums">
                  {Number(state.requiredRunRate ?? 0).toFixed(2)}
                </strong>
              </span>
            )}
            {state.innings === 2 && (
              <span className="rounded-lg bg-pitch-800 px-2.5 py-1 text-slate-300">
                1st Inn: {state.firstInningsRuns}/{state.firstInningsWickets}
              </span>
            )}
          </div>

          {state.lastBallText && (
            <p className="mt-3 text-xs text-slate-400">
              Latest: <span className="font-medium text-slate-200">{state.lastBallText}</span>
            </p>
          )}
        </div>

        <div className="grid gap-2.5 sm:col-span-5">
          <div className="rounded-xl border border-pitch-700/60 bg-pitch-850/70 p-3">
            <p className="mb-1.5 text-[11px] font-semibold uppercase tracking-wide text-slate-400">
              Batters at the crease
            </p>
            <div className="space-y-1.5 text-sm">
              <div className="flex items-center justify-between gap-2">
                <span className="truncate font-semibold text-white">{state.striker || '—'} *</span>
                <span className="font-mono text-xs text-emerald-300 tabular-nums">
                  {strikerStat ? `${strikerStat.runs} (${strikerStat.balls})` : '0 (0)'}
                </span>
              </div>
              <div className="flex items-center justify-between gap-2">
                <span className="truncate text-slate-300">{state.nonStriker || '—'}</span>
                <span className="font-mono text-xs text-slate-300 tabular-nums">
                  {nonStrikerStat ? `${nonStrikerStat.runs} (${nonStrikerStat.balls})` : '0 (0)'}
                </span>
              </div>
            </div>
          </div>

          <div className="rounded-xl border border-pitch-700/60 bg-pitch-850/70 p-3">
            <p className="mb-1 text-[11px] font-semibold uppercase tracking-wide text-slate-400">
              Current bowler
            </p>
            <div className="flex items-center justify-between gap-2 text-sm">
              <span className="truncate font-medium text-white">{state.bowler || '—'}</span>
              <span className="font-mono text-xs text-amber-300 tabular-nums">
                {bowlerStat
                  ? `${bowlerStat.wickets}/${bowlerStat.runsConceded} (${formatBowlerOvers(bowlerStat.legalBalls)})`
                  : '0/0 (0.0)'}
              </span>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
