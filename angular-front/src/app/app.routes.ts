import { Routes } from '@angular/router';
import {Accounts} from './accounts/accounts';
import {BotUi} from './bot-ui/bot-ui';
import {Dashboard} from './dashboard/dashboard';
import {Operations} from './operations/operations';
import {Credits} from './credits/credits';
import {AdvisorCredits} from './advisor-credits/advisor-credits';
import {CreditDashboard} from './credit-dashboard/credit-dashboard';
import {Statements} from './statements/statements';

export const routes: Routes = [
  {path : "accounts", component : Accounts},
  {path : "accounts/:id/operations", component : Operations},
  {path : "dashboard", component : Dashboard},
  {path : "credits", component : Credits},
  {path : "advisor/credits", component : AdvisorCredits},
  {path : "advisor/dashboard", component : CreditDashboard},
  {path : "statements", component : Statements},
  {path : "bot", component : BotUi}
];
