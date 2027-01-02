import {KeycloakConfig} from 'keycloak-js';

/** Royaume Keycloak de E-Bank (fichier keycloak/ebank-realm.json, importe au demarrage de Keycloak). */
export const KEYCLOAK_CONFIG: KeycloakConfig = {
  url: 'http://localhost:8080',
  realm: 'ebank-realm',
  clientId: 'ebank-front'
};

/** Seules les requetes vers la Gateway recoivent le jeton. */
export const GATEWAY_URL = 'http://localhost:9999';
