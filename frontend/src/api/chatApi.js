import { apiClient } from './client';

export async function fetchChatHistory(matchId) {
  const { data } = await apiClient.get(`/api/matches/${encodeURIComponent(matchId)}/chat`);
  return data.messages || [];
}

export async function sendChatMessage(matchId, text) {
  const { data } = await apiClient.post(`/api/matches/${encodeURIComponent(matchId)}/chat`, { text });
  return data;
}
