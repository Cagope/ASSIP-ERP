import { Routes } from '@angular/router';
import { permisoGuard } from '../../../../core/auth/permiso.guard';

export const NUEVOS_VENCER_ROUTES: Routes = [
  {
    path: '',
    canActivate: [permisoGuard],
    data: { permiso: 'CDAT_INFORMES_VIEW' },
    loadComponent: () => import('./cdatnuevos-vencer.component')
      .then(m => m.CdatNuevosVencerComponent)
  }
];
