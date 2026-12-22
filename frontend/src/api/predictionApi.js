import { apiClient } from './client';

export async function submitPrediction(matchId, { innings, over, bucket }) {
  const { data } = await apiClient.post(`/api/matches/${encodeURIComponent(matchId)}/predictions`, {
    innings,
    over,
    bucket,
  });
  return data;
}

export async function fetchLeaderboard(matchId) {
  const { data } = await apiClient.get(`/api/matches/${encodeURIComponent(matchId)}/leaderboard`);
  return data.leaderboard || [];
}

export async function fetchMyPredictions(matchId) {
  const { data } = await apiClient.get(`/api/matches/${encodeURIComponent(matchId)}/predictions/me`);
  return data || [];
}
