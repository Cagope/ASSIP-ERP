import { Routes } from '@angular/router';
import { permisoGuard } from '../../../../core/auth/permiso.guard';
export const CARTERA_VENCIMIENTOS_ROUTES: Routes = [{
  path: '', canActivate: [permisoGuard], data: {permiso: 'CARTERA_INFORMES_GENERALES_VIEW'},
  loadComponent: () => import('./cartera-vencimientos.component').then(m => m.CarteraVencimientosComponent)
}];
