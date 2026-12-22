package com.krikbuzz.backend.realtime;

import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

@Component
public class MatchHandshakeInterceptor implements HandshakeInterceptor {

    public static final String ATTR_MATCH_ID = "matchId";
    public static final String ATTR_SINCE = "since";

    @Override
    public boolean beforeHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Map<String, Object> attributes
    ) {
        var params = UriComponentsBuilder.fromUri(request.getURI()).build().getQueryParams();
        String matchId = params.getFirst("matchId");
        if (matchId == null || matchId.isBlank()) {
            matchId = "demo";
        }
        long since = 0;
        String sinceRaw = params.getFirst("since");
        if (sinceRaw != null && !sinceRaw.isBlank()) {
            try {
                since = Math.max(0, Long.parseLong(sinceRaw.trim()));
            } catch (NumberFormatException ignored) {
                since = 0;
            }
        }
        attributes.put(ATTR_MATCH_ID, matchId.trim());
        attributes.put(ATTR_SINCE, since);
        return true;
    }

    @Override
    public void afterHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Exception exception
    ) {
        // Nothing required after handshake.
    }
}
