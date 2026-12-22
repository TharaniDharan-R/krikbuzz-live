import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft } from 'lucide-react';
import { fetchBallsSince, fetchMatchState } from '../api/matchApi';
import { fetchLeaderboard } from '../api/predictionApi';
import { fetchChatHistory } from '../api/chatApi';
import { extractErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useMatchSocket } from '../hooks/useMatchSocket';
import Scoreboard from '../components/Scoreboard';
import BallFeed from '../components/BallFeed';
import PredictionPanel from '../components/PredictionPanel';
import Leaderboard from '../components/Leaderboard';
import FanChat from '../components/FanChat';
import AskMatchPanel from '../components/AskMatchPanel';
import AdminControls from '../components/AdminControls';

export default function MatchPage() {
  const { id: matchId = 'demo' } = useParams();
  const { isAdmin } = useAuth();

  const [state, setState] = useState(null);
  const [balls, setBalls] = useState([]);
  const [leaderboard, setLeaderboard] = useState([]);
  const [chatMessages, setChatMessages] = useState([]);
  const [initialSince, setInitialSince] = useState(0);
  const [readyForWs, setReadyForWs] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Step 1: Load authoritative REST state BEFORE opening WebSocket.
  useEffect(() => {
    let active = true;
    setLoading(true);
    setReadyForWs(false);
    setError('');

    Promise.all([
      fetchMatchState(matchId),
      fetchBallsSince(matchId, 0),
      fetchLeaderboard(matchId),
      fetchChatHistory(matchId),
    ])
      .then(([matchState, initialBalls, board, chat]) => {
        if (!active) return;
        const descending = [...initialBalls].sort((a, b) => b.seq - a.seq).slice(0, 120);
        const maxBallSeq = descending.length > 0 ? descending[0].seq : 0;
        const latestSeq = Math.max(matchState?.lastSeq ?? 0, maxBallSeq);

        setState(matchState);
        setBalls(descending);
        setLeaderboard(board);
        setChatMessages(chat);
        setInitialSince(latestSeq);
        setReadyForWs(true);
      })
      .catch((err) => {
        if (!active) return;
        setError(extractErrorMessage(err, 'Failed to load match details.'));
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [matchId]);

  const handleBall = useCallback((ball) => {
    setBalls((prev) => {
      if (prev.some((b) => b.seq === ball.seq)) return prev;
      return [ball, ...prev].slice(0, 120);
    });
    setState((prev) => {
      if (!prev) return prev;
      return {
        ...prev,
        cycle: ball.cycle ?? prev.cycle,
        innings: ball.innings ?? prev.innings,
        over: ball.over ?? prev.over,
        runs: ball.totalRuns ?? prev.runs,
        wickets: ball.totalWickets ?? prev.wickets,
        legalBalls: ball.legalBallsInInnings ?? prev.legalBalls,
        oversDisplay: ball.oversDisplay ?? prev.oversDisplay,
        runRate: ball.runRate ?? prev.runRate,
        lastSeq: Math.max(prev.lastSeq ?? 0, ball.seq),
      };
    });
  }, []);

  const handleCommentary = useCallback(({ seq, text }) => {
    setBalls((prev) =>
      prev.map((b) => (b.seq === seq ? { ...b, commentary: text } : b))
    );
  }, []);

  const handleState = useCallback((nextState) => {
    setState(nextState);
  }, []);

  const appendChatUnique = useCallback((msg) => {
    if (!msg?.id) return;
    setChatMessages((prev) => {
      if (prev.some((m) => m.id === msg.id)) return prev;
      return [...prev, msg].slice(-80);
    });
  }, []);

  const handleLeaderboard = useCallback((nextBoard) => {
    setLeaderboard(nextBoard);
  }, []);

  // Step 2: Connect raw WebSocket strictly AFTER initial REST load.
  const { status: wsStatus } = useMatchSocket({
    matchId,
    enabled: readyForWs,
    initialSince,
    onBall: handleBall,
    onCommentary: handleCommentary,
    onState: handleState,
    onChat: appendChatUnique,
    onLeaderboard: handleLeaderboard,
  });

  if (loading) {
    return (
      <main className="mx-auto max-w-7xl px-4 py-8 sm:px-6">
        <div className="space-y-4">
          <div className="h-48 animate-pulse rounded-2xl border border-pitch-800 bg-pitch-900" />
          <div className="grid gap-4 lg:grid-cols-12">
            <div className="h-96 animate-pulse rounded-2xl border border-pitch-800 bg-pitch-900 lg:col-span-7" />
            <div className="h-96 animate-pulse rounded-2xl border border-pitch-800 bg-pitch-900 lg:col-span-5" />
          </div>
        </div>
      </main>
    );
  }

  if (error || !state) {
    return (
      <main className="mx-auto max-w-3xl px-4 py-12">
        <div
          role="alert"
          className="rounded-2xl border border-red-500/40 bg-red-500/10 p-6 text-center text-sm text-red-200"
        >
          <p>{error || 'Match not found.'}</p>
          <Link
            to="/"
            className="mt-4 inline-flex items-center gap-1.5 rounded-lg bg-pitch-800 px-4 py-2 text-xs font-semibold text-white hover:bg-pitch-700"
          >
            <ArrowLeft className="h-3.5 w-3.5" aria-hidden="true" />
            Back to Matches
          </Link>
        </div>
      </main>
    );
  }

  return (
    <main className="mx-auto max-w-7xl space-y-5 px-4 py-5 sm:px-6 sm:py-6">
      <div className="flex items-center justify-between gap-2">
        <Link
          to="/"
          className="inline-flex items-center gap-1.5 text-xs font-medium text-slate-400 transition hover:text-emerald-300"
        >
          <ArrowLeft className="h-3.5 w-3.5" aria-hidden="true" />
          All Matches
        </Link>
        <span className="font-mono text-[11px] text-slate-500">
          WS: {wsStatus} · Last Seq #{state.lastSeq}
        </span>
      </div>

      <Scoreboard state={state} wsStatus={wsStatus} />

      {isAdmin && <AdminControls matchId={matchId} paused={state.paused} />}

      <div className="grid gap-5 lg:grid-cols-12">
        <div className="space-y-5 lg:col-span-7">
          <BallFeed balls={balls} />
          <AskMatchPanel matchId={matchId} />
        </div>

        <div className="space-y-5 lg:col-span-5">
          <PredictionPanel matchId={matchId} state={state} />
          <Leaderboard entries={leaderboard} />
          <FanChat
            matchId={matchId}
            messages={chatMessages}
            onOptimisticSkip={appendChatUnique}
          />
        </div>
      </div>
    </main>
  );
}
