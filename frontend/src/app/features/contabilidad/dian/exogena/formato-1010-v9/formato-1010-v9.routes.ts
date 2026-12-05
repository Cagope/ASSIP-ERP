import { Routes } from '@angular/router';

export const FORMATO_1010_V9_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () => import('./formato-1010-v9.component').then(m => m.Formato1010V9Component)
  }
];
