import {computed, Service, signal} from '@angular/core';

export interface DemoUser {
  label: string;
  role: 'CLIENT' | 'CONSEILLER';
  customerId?: number;
}

export const DEMO_USERS: DemoUser[] = [
  {label: 'Client 1', role: 'CLIENT', customerId: 1},
  {label: 'Client 2', role: 'CLIENT', customerId: 2},
  {label: 'Client 3', role: 'CLIENT', customerId: 3},
  {label: 'Conseiller', role: 'CONSEILLER'}
];

/** PROVISOIRE, en attendant Keycloak : l'utilisateur est choisi dans la barre de navigation. */
@Service()
export class Session {
  user = signal<DemoUser>(DEMO_USERS[0]);
  isAdvisor = computed(() => this.user().role === 'CONSEILLER');
}
