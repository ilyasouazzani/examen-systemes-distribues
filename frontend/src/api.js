import {accessToken} from './auth.js';

export async function request(path, method = 'GET', payload) {
  const token = await accessToken();
  const response = await fetch('/api' + path, {
    method,
    headers: { 'Content-Type': 'application/json', Authorization: 'Bearer ' + token },
    body: payload === undefined ? undefined : JSON.stringify(payload)
  });
  if (!response.ok) {
    const error = await response.json().catch(() => ({}));
    throw new Error(error.detail ?? error.message ?? `Erreur HTTP ${response.status}`);
  }
  return response.json();
}

