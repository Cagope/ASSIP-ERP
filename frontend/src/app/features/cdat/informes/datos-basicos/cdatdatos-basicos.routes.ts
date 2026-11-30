import { Routes } from '@angular/router';
import { permisoGuard } from '../../../../core/auth/permiso.guard';

export const DATOS_BASICOS_ROUTES: Routes = [
  {
    path: '',
    canActivate: [permisoGuard],
    data: { permiso: 'CDAT_INFORMES_VIEW' },
    loadComponent: () => import('./cdatdatos-basicos.component')
      .then(m => m.CdatDatosBasicosComponent)
  }
];
