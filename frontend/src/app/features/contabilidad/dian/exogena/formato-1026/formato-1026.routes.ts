import { Routes } from '@angular/router';

export const FORMATO_1026_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () => import('./formato-1026.component').then(m => m.Formato1026Component)
  }
];
