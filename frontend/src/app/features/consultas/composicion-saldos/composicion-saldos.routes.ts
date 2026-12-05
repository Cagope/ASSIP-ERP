import { Routes } from '@angular/router';
import { permisoGuard } from '../../../core/auth/permiso.guard';

export const COMPOSICION_SALDOS_ROUTES: Routes = [{
  path: '',
  canActivate: [permisoGuard],
  data: { permiso: 'GERENCIA_COMPOSICION_SALDOS_VIEW' },
  loadComponent: () => import('./composicion-saldos.component')
    .then(m => m.ComposicionSaldosComponent)
}];
