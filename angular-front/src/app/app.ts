import { Component, inject, signal } from '@angular/core';
import {RouterLink, RouterOutlet} from '@angular/router';
import {Session} from './services/session';

@Component({
  imports: [RouterOutlet, RouterLink],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  protected readonly title = signal('angular-front');
  protected readonly session = inject(Session);
}
