import { Routes } from '@angular/router';

export const CONSULTAS_ROUTES: Routes = [
  {
    path: 'saldos-consolidados-edad',
    loadChildren: () => import('./saldos-consolidados-edad/saldos-consolidados-edad.routes').then(m => m.SALDOS_CONSOLIDADOS_EDAD_ROUTES)
  },

  {
    path: 'expediente-asociado',
    loadChildren: () =>
      import('./expediente-asociado/expediente-asociado.routes')
        .then(m => m.EXPEDIENTE_ASOCIADO_ROUTES)
  }

];
