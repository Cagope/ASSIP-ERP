import { Routes } from '@angular/router';

export const CONSULTAS_ROUTES: Routes = [
  {
    path: 'composicion-saldos',
    loadChildren: () => import('./composicion-saldos/composicion-saldos.routes')
      .then(m => m.COMPOSICION_SALDOS_ROUTES)
  },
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
