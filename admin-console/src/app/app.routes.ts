import { Routes } from '@angular/router';
import { DashboardPageComponent } from './pages/dashboard-page.component';
import { LinksPageComponent } from './pages/links-page.component';

export const routes: Routes = [
  { path: '', component: DashboardPageComponent },
  { path: 'links', component: LinksPageComponent },
  { path: '**', redirectTo: '' },
];
