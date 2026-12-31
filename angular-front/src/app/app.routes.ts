import { Routes } from '@angular/router';
import {Accounts} from './accounts/accounts';
import {BotUi} from './bot-ui/bot-ui';
import {Dashboard} from './dashboard/dashboard';
import {Operations} from './operations/operations';

export const routes: Routes = [
  {path : "accounts", component : Accounts},
  {path : "accounts/:id/operations", component : Operations},
  {path : "dashboard", component : Dashboard},
  {path : "bot", component : BotUi}
];
