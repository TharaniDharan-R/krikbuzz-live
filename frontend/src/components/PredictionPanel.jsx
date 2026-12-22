import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Target, CheckCircle2, AlertCircle } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { submitPrediction, fetchMyPredictions } from '../api/predictionApi';
import { extractErrorMessage } from '../api/client';

const BUCKETS = [
  { id: '0-5', label: '0–5 runs', hint: 'Quiet over' },
  { id: '6-10', label: '6–10 runs', hint: 'Steady over' },
  { id: '11+', label: '11+ runs', hint: 'Big over' },
];

export default function PredictionPanel({ matchId, state }) {
  const { isAuthenticated, isFan } = useAuth();
  const [selectedBucket, setSelectedBucket] = useState('6-10');
  const [submitting, setSubmitting] = useState(false);
  const [feedback, setFeedback] = useState(null);
  const [myPredictions, setMyPredictions] = useState([]);

  // Default target over is the next over that has not started yet.
  const maxOver = (state?.totalOversPerInnings ?? 5) - 1;
  const currentOver = state?.over ?? 0;
  const nextOverInInnings =
    state?.legalBalls % 6 === 0 && currentOver === 0 && (state?.legalBalls ?? 0) === 0
      ? 0
      : currentOver + 1;
  const targetInnings = nextOverInInnings <= maxOver ? state?.innings ?? 1 : state?.innings === 1 ? 2 : 1;
  const targetOver = nextOverInInnings <= maxOver ? nextOverInInnings : 0;

  useEffect(() => {
    if (!isAuthenticated || !isFan) return;
    let active = true;
    fetchMyPredictions(matchId)
      .then((list) => {
        if (active) setMyPredictions(list);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [matchId, isAuthenticated, isFan, state?.over, state?.cycle, state?.innings]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setFeedback(null);
    setSubmitting(true);
    try {
      const saved = await submitPrediction(matchId, {
        innings: targetInnings,
        over: targetOver,
        bucket: selectedBucket,
      });
      setMyPredictions((prev) => [saved, ...prev].slice(0, 8));
      setFeedback({
        type: 'success',
        text: `Locked in "${saved.bucket}" for Inn ${saved.innings}, Over ${saved.over + 1}!`,
      });
    } catch (err) {
      setFeedback({
        type: 'error',
        text: extractErrorMessage(err, 'Could not submit prediction.'),
      });
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <section
      aria-label="Next-over prediction"
      className="rounded-2xl border border-pitch-700/80 bg-pitch-900/90 p-4"
    >
      <div className="flex items-center justify-between gap-2">
        <div className="flex items-center gap-2">
          <Target className="h-4 w-4 text-emerald-400" aria-hidden="true" />
          <h2 className="text-sm font-bold uppercase tracking-wide text-slate-100">
            Predict Next Over
          </h2>
        </div>
        <span className="rounded-md bg-pitch-800 px-2 py-0.5 text-[11px] font-medium text-emerald-300">
          Inn {targetInnings} · Over {targetOver + 1}
        </span>
      </div>

      <p className="mt-1.5 text-xs text-slate-400">
        10 pts exact · 3 pts adjacent · 0 pts otherwise. Locks on the first ball of the over.
      </p>

      {!isAuthenticated ? (
        <div className="mt-4 rounded-xl border border-pitch-700 bg-pitch-850 p-3 text-center text-xs text-slate-300">
          <Link to="/login" className="font-semibold text-emerald-400 hover:underline">
            Log in as a fan
          </Link>{' '}
          to submit over predictions and climb the leaderboard.
        </div>
      ) : !isFan ? (
        <div className="mt-4 rounded-xl border border-amber-500/30 bg-amber-500/10 p-3 text-xs text-amber-200">
          Predictions are restricted to <strong>FAN</strong> accounts. You are signed in as ADMIN.
        </div>
      ) : (
        <form onSubmit={handleSubmit} className="mt-3 space-y-3">
          <fieldset className="grid grid-cols-3 gap-2">
            <legend className="sr-only">Choose total runs bucket</legend>
            {BUCKETS.map((b) => {
              const active = selectedBucket === b.id;
              return (
                <button
                  key={b.id}
                  type="button"
                  onClick={() => setSelectedBucket(b.id)}
                  aria-pressed={active}
                  className={`rounded-xl border px-2 py-2.5 text-center transition ${
                    active
                      ? 'border-emerald-400 bg-emerald-500/20 text-white'
                      : 'border-pitch-700 bg-pitch-850 text-slate-300 hover:border-pitch-600'
                  }`}
                >
                  <span className="block font-mono text-sm font-bold">{b.id}</span>
                  <span className="block text-[10px] text-slate-400">{b.hint}</span>
                </button>
              );
            })}
          </fieldset>

          <button
            type="submit"
            disabled={submitting}
            className="w-full rounded-xl bg-emerald-500 py-2 text-sm font-semibold text-pitch-950 transition hover:bg-emerald-400 disabled:cursor-not-allowed disabled:opacity-60"
          >
            {submitting
              ? 'Submitting…'
              : `Submit "${selectedBucket}" for Over ${targetOver + 1}`}
          </button>

          {feedback && (
            <div
              role="status"
              className={`flex items-start gap-2 rounded-lg p-2.5 text-xs ${
                feedback.type === 'success'
                  ? 'bg-emerald-500/15 text-emerald-200'
                  : 'bg-red-500/15 text-red-200'
              }`}
            >
              {feedback.type === 'success' ? (
                <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />
              ) : (
                <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />
              )}
              <span>{feedback.text}</span>
            </div>
          )}

          {myPredictions.length > 0 && (
            <div className="border-t border-pitch-800 pt-2.5">
              <p className="mb-1.5 text-[11px] font-semibold uppercase tracking-wide text-slate-400">
                Your recent picks
              </p>
              <ul className="space-y-1 text-xs">
                {myPredictions.slice(0, 4).map((p) => (
                  <li
                    key={p.id}
                    className="flex items-center justify-between rounded-lg bg-pitch-850 px-2.5 py-1.5"
                  >
                    <span className="text-slate-300">
                      C{p.cycle} I{p.innings} O{p.over + 1} ·{' '}
                      <strong className="font-mono text-white">{p.bucket}</strong>
                    </span>
                    <span
                      className={`font-mono font-semibold ${
                        !p.settled
                          ? 'text-slate-400'
                          : p.pointsAwarded === 10
                          ? 'text-emerald-400'
                          : p.pointsAwarded === 3
                          ? 'text-amber-300'
                          : 'text-slate-500'
                      }`}
                    >
                      {p.settled ? `+${p.pointsAwarded} pts (${p.actualRuns})` : 'Pending'}
                    </span>
                  </li>
                ))}
              </ul>
            </div>
          )}
        </form>
      )}
    </section>
  );
}
