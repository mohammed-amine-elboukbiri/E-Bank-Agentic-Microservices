import {HttpInterceptorFn} from '@angular/common/http';
import {inject} from '@angular/core';
import {Session} from '../services/session';

/** PROVISOIRE, en attendant Keycloak : remplacer ces en-tetes par le jeton JWT. */
export const demoUserInterceptor: HttpInterceptorFn = (req, next) => {
  if (!req.url.includes('/CREDIT-SERVICE/') && !req.url.includes('/RELEVES-SERVICE/')) return next(req);
  const user = inject(Session).user();
  const headers: Record<string, string> = {'X-Demo-Role': user.role};
  if (user.customerId) headers['X-Demo-Customer-Id'] = String(user.customerId);
  return next(req.clone({setHeaders: headers}));
};
