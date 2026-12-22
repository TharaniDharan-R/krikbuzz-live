import { useState } from 'react';
import { Link } from 'react-router-dom';
import { Bot, Send } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { askMatchQuestion } from '../api/aiApi';
import { extractErrorMessage } from '../api/client';

const QUICK_QUESTIONS = [
  'Who is the top scorer?',
  'What is the current run rate?',
  'How many wickets have fallen?',
  'Who has the most wickets?',
];

export default function AskMatchPanel({ matchId }) {
  const { isAuthenticated } = useAuth();
  const [question, setQuestion] = useState('');
  const [loading, setLoading] = useState(false);
  const [history, setHistory] = useState([]);
  const [error, setError] = useState('');

  const submitQuestion = async (rawQ) => {
    const q = rawQ.trim();
    if (!q) return;
    setError('');
    setLoading(true);
    try {
      const answer = await askMatchQuestion(matchId, q);
      setHistory((prev) => [{ q, a: answer, id: Date.now() }, ...prev].slice(0, 6));
      setQuestion('');
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not answer right now.'));
    } finally {
      setLoading(false);
    }
  };

  return (
    <section
      aria-label="Ask the Match AI assistant"
      className="rounded-2xl border border-pitch-700/80 bg-pitch-900/90 p-4"
    >
      <div className="flex items-center gap-2">
        <Bot className="h-4 w-4 text-emerald-400" aria-hidden="true" />
        <h2 className="text-sm font-bold uppercase tracking-wide text-slate-100">
          Ask the Match (AI)
        </h2>
      </div>
      <p className="mt-1 text-xs text-slate-400">
        Answers are strictly grounded in live MongoDB stats — no invented scores.
      </p>

      {!isAuthenticated ? (
        <div className="mt-3 rounded-xl border border-pitch-700 bg-pitch-850 p-3 text-center text-xs text-slate-300">
          <Link to="/login" className="font-semibold text-emerald-400 hover:underline">
            Log in
          </Link>{' '}
          to ask the AI assistant about live match stats.
        </div>
      ) : (
        <>
          <div className="mt-3 flex flex-wrap gap-1.5">
            {QUICK_QUESTIONS.map((q) => (
              <button
                key={q}
                type="button"
                disabled={loading}
                onClick={() => submitQuestion(q)}
                className="rounded-full border border-pitch-700 bg-pitch-850 px-2.5 py-1 text-[11px] text-slate-300 transition hover:border-emerald-500/50 hover:text-emerald-200 disabled:opacity-50"
              >
                {q}
              </button>
            ))}
          </div>

          <form
            onSubmit={(e) => {
              e.preventDefault();
              submitQuestion(question);
            }}
            className="mt-3 flex gap-2"
          >
            <input
              type="text"
              value={question}
              onChange={(e) => setQuestion(e.target.value)}
              maxLength={300}
              placeholder="Ask about score, run rate, or a player…"
              aria-label="Ask a match question"
              className="flex-1 rounded-xl border border-pitch-700 bg-pitch-850 px-3 py-2 text-sm text-white placeholder-slate-500"
            />
            <button
              type="submit"
              disabled={loading || !question.trim()}
              aria-label="Ask AI"
              className="inline-flex items-center justify-center rounded-xl bg-emerald-500 px-3.5 py-2 text-pitch-950 transition hover:bg-emerald-400 disabled:opacity-50"
            >
              <Send className="h-4 w-4" aria-hidden="true" />
            </button>
          </form>

          {error && (
            <p role="alert" className="mt-2 text-xs text-red-300">
              {error}
            </p>
          )}

          {loading && (
            <p className="mt-2.5 text-xs text-emerald-300">Checking verified match data…</p>
          )}

          {history.length > 0 && (
            <ul className="mt-3 space-y-2">
              {history.map((item) => (
                <li
                  key={item.id}
                  className="rounded-xl border border-pitch-700/60 bg-pitch-850 p-3 text-xs"
                >
                  <p className="font-semibold text-slate-300">Q: {item.q}</p>
                  <p className="mt-1 text-sm leading-snug text-emerald-200">{item.a}</p>
                </li>
              ))}
            </ul>
          )}
        </>
      )}
    </section>
  );
}
