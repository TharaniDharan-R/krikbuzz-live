import { apiClient } from './client';

export async function fetchMatches() {
  const { data } = await apiClient.get('/api/matches');
  return data;
}

export async function fetchMatchState(matchId) {
  const { data } = await apiClient.get(`/api/matches/${encodeURIComponent(matchId)}/state`);
  return data;
}

export async function fetchBallsSince(matchId, since = 0) {
  const { data } = await apiClient.get(`/api/matches/${encodeURIComponent(matchId)}/balls`, {
    params: { since },
  });
  return data.balls || [];
}

export async function triggerSimulate(matchId, payload = { action: 'tick', count: 1 }) {
  const { data } = await apiClient.post(`/api/matches/${encodeURIComponent(matchId)}/simulate`, payload);
  return data;
}
