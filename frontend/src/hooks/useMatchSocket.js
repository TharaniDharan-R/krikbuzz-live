import { useEffect, useRef, useState } from 'react';

function buildWsUrl(matchId, since) {
  const configured = import.meta.env.VITE_WS_BASE_URL;
  let base;
  if (configured) {
    base = configured.replace(/\/$/, '');
  } else {
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    base = `${protocol}//${window.location.host}`;
  }
  return `${base}/ws?matchId=${encodeURIComponent(matchId)}&since=${encodeURIComponent(since)}`;
}

/**
 * Manages the raw WebSocket lifecycle with:
 * - State-first initialization (`enabled` turns true after initial REST state load)
 * - `since=<lastSeq>` replay on every reconnect
 * - Exponential backoff reconnect
 * - Client-side duplicate & out-of-order guard
 */
export function useMatchSocket({
  matchId,
  enabled,
  initialSince,
  onBall,
  onCommentary,
  onState,
  onChat,
  onLeaderboard,
}) {
  const [status, setStatus] = useState('connecting');
  const lastSeqRef = useRef(initialSince || 0);
  const seenSeqsRef = useRef(new Set());
  const callbacksRef = useRef({ onBall, onCommentary, onState, onChat, onLeaderboard });

  useEffect(() => {
    callbacksRef.current = { onBall, onCommentary, onState, onChat, onLeaderboard };
  }, [onBall, onCommentary, onState, onChat, onLeaderboard]);

  useEffect(() => {
    if (initialSince > lastSeqRef.current) {
      lastSeqRef.current = initialSince;
    }
  }, [initialSince]);

  useEffect(() => {
    if (!enabled || !matchId) return;

    let socket = null;
    let reconnectTimer = null;
    let cancelled = false;
    let attempt = 0;

    const connect = () => {
      if (cancelled) return;
      setStatus(attempt === 0 ? 'connecting' : 'reconnecting');

      const url = buildWsUrl(matchId, lastSeqRef.current);
      socket = new WebSocket(url);

      socket.onopen = () => {
        attempt = 0;
        setStatus('live');
      };

      socket.onmessage = (event) => {
        let data;
        try {
          data = JSON.parse(event.data);
        } catch {
          return;
        }

        const cb = callbacksRef.current;

        if (data.type === 'ball') {
          const seq = Number(data.seq);
          if (!Number.isFinite(seq)) return;
          // Duplicate & out-of-order defense-in-depth
          if (seq <= lastSeqRef.current || seenSeqsRef.current.has(seq)) {
            return;
          }
          seenSeqsRef.current.add(seq);
          lastSeqRef.current = seq;
          // Bound memory on long-running sessions
          if (seenSeqsRef.current.size > 500) {
            const min = Math.min(...seenSeqsRef.current);
            seenSeqsRef.current.delete(min);
          }
          cb.onBall?.(data);
        } else if (data.type === 'commentary') {
          cb.onCommentary?.(data);
        } else if (data.type === 'state' && data.state) {
          cb.onState?.(data.state);
        } else if (data.type === 'chat' && data.message) {
          cb.onChat?.(data.message);
        } else if (data.type === 'leaderboard' && Array.isArray(data.leaderboard)) {
          cb.onLeaderboard?.(data.leaderboard);
        }
      };

      socket.onclose = () => {
        if (cancelled) return;
        setStatus('reconnecting');
        const delayMs = Math.min(10000, 1000 * Math.pow(1.6, attempt));
        attempt += 1;
        reconnectTimer = window.setTimeout(connect, delayMs);
      };

      socket.onerror = () => {
        socket?.close();
      };
    };

    connect();

    return () => {
      cancelled = true;
      if (reconnectTimer) window.clearTimeout(reconnectTimer);
      if (socket) socket.close();
    };
  }, [matchId, enabled]);

  return { status, lastSeqRef };
}
