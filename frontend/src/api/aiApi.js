import { apiClient } from './client';

export async function askMatchQuestion(matchId, question) {
  const { data } = await apiClient.post(`/api/matches/${encodeURIComponent(matchId)}/ask`, { question });
  return data.answer;
}
