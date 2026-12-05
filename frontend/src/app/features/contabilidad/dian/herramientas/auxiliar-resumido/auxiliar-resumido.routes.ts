import { Routes } from '@angular/router';

export const AUXILIAR_RESUMIDO_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./auxiliar-resumido.component')
        .then(m => m.AuxiliarResumidoComponent)
  }
];
