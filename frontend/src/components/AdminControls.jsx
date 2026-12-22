import { useState } from 'react';
import { Shield, Play, Pause, FastForward, RotateCcw } from 'lucide-react';
import { triggerSimulate } from '../api/matchApi';
import { extractErrorMessage } from '../api/client';

export default function AdminControls({ matchId, paused }) {
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState('');

  const runAction = async (action, count = 1) => {
    setBusy(true);
    setMessage('');
    try {
      const res = await triggerSimulate(matchId, { action, count });
      setMessage(res.message || 'Done');
    } catch (err) {
      setMessage(extractErrorMessage(err, 'Simulator action failed.'));
    } finally {
      setBusy(false);
    }
  };

  return (
    <section
      aria-label="Admin simulator controls"
      className="rounded-2xl border border-amber-500/40 bg-amber-500/5 p-4"
    >
      <div className="flex items-center gap-2 text-amber-300">
        <Shield className="h-4 w-4" aria-hidden="true" />
        <h2 className="text-sm font-bold uppercase tracking-wide">Admin Simulator Controls</h2>
      </div>
      <div className="mt-3 grid grid-cols-2 gap-2 sm:grid-cols-4">
        <button
          type="button"
          disabled={busy}
          onClick={() => runAction('tick', 1)}
          className="inline-flex items-center justify-center gap-1.5 rounded-lg bg-amber-500 px-3 py-2 text-xs font-semibold text-pitch-950 transition hover:bg-amber-400 disabled:opacity-50"
        >
          <FastForward className="h-3.5 w-3.5" aria-hidden="true" />
          Bowl +1
        </button>
        <button
          type="button"
          disabled={busy}
          onClick={() => runAction('tick', 6)}
          className="inline-flex items-center justify-center gap-1.5 rounded-lg border border-amber-500/40 bg-pitch-850 px-3 py-2 text-xs font-semibold text-amber-200 transition hover:bg-amber-500/15 disabled:opacity-50"
        >
          <FastForward className="h-3.5 w-3.5" aria-hidden="true" />
          Bowl Over
        </button>
        <button
          type="button"
          disabled={busy}
          onClick={() => runAction(paused ? 'resume' : 'pause')}
          className="inline-flex items-center justify-center gap-1.5 rounded-lg border border-pitch-600 bg-pitch-850 px-3 py-2 text-xs font-semibold text-slate-200 transition hover:bg-pitch-800 disabled:opacity-50"
        >
          {paused ? (
            <>
              <Play className="h-3.5 w-3.5" aria-hidden="true" />
              Resume
            </>
          ) : (
            <>
              <Pause className="h-3.5 w-3.5" aria-hidden="true" />
              Pause
            </>
          )}
        </button>
        <button
          type="button"
          disabled={busy}
          onClick={() => runAction('restart')}
          className="inline-flex items-center justify-center gap-1.5 rounded-lg border border-red-500/40 bg-pitch-850 px-3 py-2 text-xs font-semibold text-red-300 transition hover:bg-red-500/15 disabled:opacity-50"
        >
          <RotateCcw className="h-3.5 w-3.5" aria-hidden="true" />
          New Cycle
        </button>
      </div>
      {message && (
        <p role="status" className="mt-2 text-xs text-amber-200">
          {message}
        </p>
      )}
    </section>
  );
}
