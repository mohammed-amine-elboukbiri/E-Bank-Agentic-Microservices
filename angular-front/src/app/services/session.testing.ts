import {Session, SessionUser} from './session';

export const TEST_CLIENT_1: SessionUser = {username: 'client1', label: 'Amine', role: 'CLIENT', customerId: 1};
export const TEST_ADVISOR: SessionUser = {username: 'conseiller', label: 'Conseiller (conseiller)', role: 'CONSEILLER'};

/** Session de test : un utilisateur fixe et un faux jeton, sans serveur Keycloak. */
export function fakeSession(user: SessionUser = TEST_CLIENT_1): Session {
  const session = new Session();
  session.user.set(user);
  session.token = () => 'test-token';
  session.tokenExpiresSoon = () => false;
  return session;
}
