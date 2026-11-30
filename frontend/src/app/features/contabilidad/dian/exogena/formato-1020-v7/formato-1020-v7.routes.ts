import { Routes } from '@angular/router';

export const FORMATO_1020_V7_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () => import('./formato-1020-v7.component').then(m => m.Formato1020V7Component)
  }
];
