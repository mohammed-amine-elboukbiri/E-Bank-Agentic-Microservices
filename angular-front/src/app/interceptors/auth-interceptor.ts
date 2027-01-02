import {HttpInterceptorFn, HttpRequest} from '@angular/common/http';
import {inject} from '@angular/core';
import {from, switchMap} from 'rxjs';
import {Session} from '../services/session';
import {GATEWAY_URL} from '../keycloak.config';

const withToken = (req: HttpRequest<unknown>, token: string | undefined) =>
  token ? req.clone({setHeaders: {Authorization: `Bearer ${token}`}}) : req;

/** Ajoute le jeton Keycloak (Authorization: Bearer ...) a chaque appel de la Gateway, en le renouvelant si besoin. */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  if (!req.url.startsWith(GATEWAY_URL)) return next(req);
  const session = inject(Session);
  if (!session.tokenExpiresSoon()) return next(withToken(req, session.token()));
  return from(session.refreshToken()).pipe(switchMap(token => next(withToken(req, token))));
};
