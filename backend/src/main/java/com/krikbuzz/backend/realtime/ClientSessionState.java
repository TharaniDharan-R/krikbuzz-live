package com.krikbuzz.backend.realtime;

import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Tracks a single WebSocket client's replay state (BUFFERING -> LIVE) and
 * deduplicates deliveries by sequence number under the instance monitor lock.
 */
public class ClientSessionState {

    public static final int MAX_BUFFER_SIZE = 500;

    public record BufferedEvent(long seq, String payload) {
    }

    private final String matchId;
    private final WebSocketSession session;
    private boolean buffering = true;
    private long lastSentSeq;
    private final Deque<BufferedEvent> buffer = new ArrayDeque<>();

    public ClientSessionState(String matchId, WebSocketSession session, long sinceSeq) {
        this.matchId = matchId;
        this.session = session;
        this.lastSentSeq = Math.max(0, sinceSeq);
    }

    public String getId() {
        return session.getId();
    }

    public String getMatchId() {
        return matchId;
    }

    public WebSocketSession getSession() {
        return session;
    }

    public synchronized boolean isBuffering() {
        return buffering;
    }

    public synchronized long getLastSentSeq() {
        return lastSentSeq;
    }

    public synchronized void onBallEvent(long seq, String payload) throws IOException {
        if (!session.isOpen()) {
            return;
        }
        if (buffering) {
            if (buffer.size() >= MAX_BUFFER_SIZE) {
                buffer.pollFirst();
            }
            buffer.addLast(new BufferedEvent(seq, payload));
            return;
        }
        if (seq > lastSentSeq) {
            session.sendMessage(new TextMessage(payload));
            lastSentSeq = seq;
        }
    }

    public synchronized void sendReplayedBall(long seq, String payload) throws IOException {
        if (!session.isOpen()) {
            return;
        }
        if (seq > lastSentSeq) {
            session.sendMessage(new TextMessage(payload));
            lastSentSeq = seq;
        }
    }

    public synchronized void flushBufferAndGoLive() throws IOException {
        while (!buffer.isEmpty() && session.isOpen()) {
            BufferedEvent ev = buffer.pollFirst();
            if (ev.seq() > lastSentSeq) {
                session.sendMessage(new TextMessage(ev.payload()));
                lastSentSeq = ev.seq();
            }
        }
        buffering = false;
    }

    public synchronized void sendLiveAuxiliary(String payload) throws IOException {
        if (session.isOpen() && !buffering) {
            session.sendMessage(new TextMessage(payload));
        }
    }
}
