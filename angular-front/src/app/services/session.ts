import {computed, Service, signal} from '@angular/core';
import Keycloak from 'keycloak-js';
import {KEYCLOAK_CONFIG} from '../keycloak.config';

export interface SessionUser {
  username: string;
  label: string;
  role: 'CLIENT' | 'CONSEILLER';
  customerId?: number;
}

/** Instance unique de Keycloak, initialisee dans main.ts avant le demarrage d'Angular. */
export const keycloak = new Keycloak(KEYCLOAK_CONFIG);

/** Lit l'utilisateur dans le jeton : roles du royaume et numero client (revendication customerId). */
export function userFromToken(token: Record<string, any> | undefined): SessionUser {
  const roles: string[] = token?.['realm_access']?.['roles'] ?? [];
  const advisor = roles.includes('CONSEILLER');
  const username: string = token?.['preferred_username'] ?? '';
  const name = [token?.['given_name'], token?.['family_name']].filter(Boolean).join(' ') || username;
  const customerId = token?.['customerId'] != null ? Number(token['customerId']) : undefined;
  return {
    username,
    label: advisor ? `${name} (conseiller)` : name,
    role: advisor ? 'CONSEILLER' : 'CLIENT',
    customerId: advisor ? undefined : customerId
  };
}

/** Utilisateur connecte avec Keycloak. Son role et son numero client viennent du jeton, signe par Keycloak. */
@Service()
export class Session {
  user = signal<SessionUser>(userFromToken(keycloak.tokenParsed));
  isAdvisor = computed(() => this.user().role === 'CONSEILLER');

  token(): string | undefined {
    return keycloak.token;
  }

  tokenExpiresSoon(): boolean {
    return !!keycloak.token && keycloak.isTokenExpired(30);
  }

  /** Renouvelle le jeton s'il expire dans moins de 30 secondes ; renvoie vers la connexion si la session est finie. */
  async refreshToken(): Promise<string | undefined> {
    try {
      await keycloak.updateToken(30);
      this.user.set(userFromToken(keycloak.tokenParsed));
    } catch {
      await keycloak.login();
    }
    return keycloak.token;
  }

  logout(): void {
    keycloak.logout({redirectUri: window.location.origin});
  }
}
