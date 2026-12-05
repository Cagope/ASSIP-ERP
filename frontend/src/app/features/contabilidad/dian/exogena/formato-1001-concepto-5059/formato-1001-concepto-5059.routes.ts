import { Routes } from '@angular/router';

export const FORMATO_1001_CONCEPTO_5059_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () => import('./formato-1001-concepto-5059.component').then(m => m.Formato1001Concepto5059Component)
  }
];
