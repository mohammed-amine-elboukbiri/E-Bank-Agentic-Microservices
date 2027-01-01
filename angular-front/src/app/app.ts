import { Component, inject, signal } from '@angular/core';
import {FormsModule} from '@angular/forms';
import {Router, RouterLink, RouterOutlet} from '@angular/router';
import {DEMO_USERS, DemoUser, Session} from './services/session';

@Component({
  imports: [RouterOutlet, RouterLink, FormsModule],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  protected readonly title = signal('angular-front');
  protected readonly session = inject(Session);
  protected readonly users = DEMO_USERS;
  private router = inject(Router);

  protected changeUser(user: DemoUser) {
    this.session.user.set(user);
    // Un ecran reserve a l'autre role n'a plus de sens
    if (/^\/(credits|advisor)/.test(this.router.url)) {
      this.router.navigateByUrl(this.session.isAdvisor() ? '/advisor/credits' : '/credits');
    }
  }
}
