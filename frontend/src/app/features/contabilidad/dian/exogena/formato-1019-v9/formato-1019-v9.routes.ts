import { Routes } from '@angular/router';

export const FORMATO_1019_V9_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () => import('./formato-1019-v9.component').then(m => m.Formato1019V9Component)
  }
];
