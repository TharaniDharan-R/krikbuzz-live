import { apiClient } from './client';

export async function signupUser({ name, email, password }) {
  const { data } = await apiClient.post('/api/auth/signup', { name, email, password });
  return data;
}

export async function loginUser({ email, password }) {
  const { data } = await apiClient.post('/api/auth/login', { email, password });
  return data;
}
