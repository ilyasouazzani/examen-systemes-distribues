import Keycloak from 'keycloak-js';

export const identity = new Keycloak({
  url: import.meta.env.VITE_KEYCLOAK_URL ?? 'http://localhost:8089',
  realm: 'examen',
  clientId: 'exam-web'
});

export function signIn() {
  return identity.init({ onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false });
}

export async function accessToken() {
  await identity.updateToken(30);
  if (!identity.token) throw new Error('Connexion requise.');
  return identity.token;
}
