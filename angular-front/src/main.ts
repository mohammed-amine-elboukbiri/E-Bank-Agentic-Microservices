import { bootstrapApplication } from '@angular/platform-browser';
import { appConfig } from './app/app.config';
import { App } from './app/app';
import { keycloak } from './app/services/session';

// Connexion Keycloak obligatoire avant d'afficher l'application (Authorization Code + PKCE)
keycloak.init({onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false})
  .then(() => bootstrapApplication(App, appConfig))
  .catch((err) => {
    console.error(err);
    document.body.innerHTML =
      '<p style="font-family:sans-serif;margin:2rem">Keycloak ne répond pas sur http://localhost:8080. ' +
      'Démarrez-le (docker compose up -d keycloak), puis rechargez la page.</p>';
  });
