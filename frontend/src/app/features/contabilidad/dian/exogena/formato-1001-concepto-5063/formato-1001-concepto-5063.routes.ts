import { Routes } from '@angular/router';

export const FORMATO_1001_CONCEPTO_5063_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () => import('./formato-1001-concepto-5063.component').then(m => m.Formato1001Concepto5063Component)
  }
];
