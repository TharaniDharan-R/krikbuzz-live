import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { MessageSquare, Send, ShieldAlert } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { sendChatMessage } from '../api/chatApi';
import { extractErrorMessage } from '../api/client';

export default function FanChat({ matchId, messages, onOptimisticSkip }) {
  const { isAuthenticated } = useAuth();
  const [text, setText] = useState('');
  const [sending, setSending] = useState(false);
  const [error, setError] = useState('');
  const bottomRef = useRef(null);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
  }, [messages.length]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    const trimmed = text.trim();
    if (!trimmed) return;

    setError('');
    setSending(true);
    try {
      const saved = await sendChatMessage(matchId, trimmed);
      setText('');
      onOptimisticSkip?.(saved);
    } catch (err) {
      const status = err?.response?.status;
      if (status === 429) {
        setError('Slow down! Limit is 5 messages per 10 seconds.');
      } else if (status === 422) {
        setError('Message blocked by moderation. Keep chat respectful.');
      } else {
        setError(extractErrorMessage(err, 'Could not send message.'));
      }
    } finally {
      setSending(false);
    }
  };

  return (
    <section
      aria-label="Live fan chat"
      className="flex flex-col rounded-2xl border border-pitch-700/80 bg-pitch-900/90"
    >
      <div className="flex items-center justify-between border-b border-pitch-700/70 px-4 py-3">
        <div className="flex items-center gap-2">
          <MessageSquare className="h-4 w-4 text-emerald-400" aria-hidden="true" />
          <h2 className="text-sm font-bold uppercase tracking-wide text-slate-100">Fan Chat</h2>
        </div>
        <span className="text-[11px] text-slate-400">5 msgs / 10s</span>
      </div>

      <div
        className="scroll-thin h-64 space-y-2.5 overflow-y-auto px-4 py-3"
        aria-live="polite"
      >
        {messages.length === 0 ? (
          <p className="py-10 text-center text-xs text-slate-400">
            No messages yet. Start the stadium banter!
          </p>
        ) : (
          messages.map((m) => (
            <div key={m.id} className="rounded-xl bg-pitch-850 px-3 py-2 text-xs">
              <div className="flex items-center justify-between gap-2">
                <span className="font-semibold text-emerald-300">
                  {m.userName}
                  {m.userRole === 'ADMIN' && (
                    <span className="ml-1.5 rounded bg-amber-500/20 px-1 py-0.5 text-[9px] text-amber-300">
                      ADMIN
                    </span>
                  )}
                </span>
                <span className="text-[10px] text-slate-500">
                  {m.createdAt
                    ? new Date(m.createdAt).toLocaleTimeString([], {
                        hour: '2-digit',
                        minute: '2-digit',
                      })
                    : ''}
                </span>
              </div>
              <p className="mt-1 break-words text-sm text-slate-100">{m.text}</p>
            </div>
          ))
        )}
        <div ref={bottomRef} />
      </div>

      <div className="border-t border-pitch-700/70 p-3">
        {!isAuthenticated ? (
          <p className="text-center text-xs text-slate-400">
            <Link to="/login" className="font-semibold text-emerald-400 hover:underline">
              Log in
            </Link>{' '}
            to join fan chat.
          </p>
        ) : (
          <form onSubmit={handleSubmit} className="space-y-2">
            {error && (
              <div
                role="alert"
                className="flex items-center gap-1.5 rounded-lg bg-red-500/15 px-2.5 py-1.5 text-xs text-red-200"
              >
                <ShieldAlert className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
                <span>{error}</span>
              </div>
            )}
            <div className="flex gap-2">
              <input
                type="text"
                value={text}
                onChange={(e) => setText(e.target.value)}
                maxLength={300}
                placeholder="Say something about the match…"
                aria-label="Chat message"
                className="flex-1 rounded-xl border border-pitch-700 bg-pitch-850 px-3 py-2 text-sm text-white placeholder-slate-500"
              />
              <button
                type="submit"
                disabled={sending || !text.trim()}
                aria-label="Send message"
                className="inline-flex items-center justify-center rounded-xl bg-emerald-500 px-3.5 py-2 text-pitch-950 transition hover:bg-emerald-400 disabled:cursor-not-allowed disabled:opacity-50"
              >
                <Send className="h-4 w-4" aria-hidden="true" />
              </button>
            </div>
          </form>
        )}
      </div>
    </section>
  );
}
