import { Routes } from '@angular/router';
import { permisoGuard } from '../../../../core/auth/permiso.guard';

export const DASHBOARD_NOMINA_ROUTES: Routes = [
  {
    path: '',
    canActivate: [permisoGuard],
    data: { permiso: 'NOMINA_INFORMES_VIEW' },
    loadComponent: () => import('./dashboard-nomina.component')
      .then(m => m.DashboardNominaComponent)
  }
];
