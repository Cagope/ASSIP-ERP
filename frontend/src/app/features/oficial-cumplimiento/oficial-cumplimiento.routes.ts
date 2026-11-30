import { Routes } from '@angular/router';
import { permisoGuard } from '../../core/auth/permiso.guard';

export const OFICIAL_CUMPLIMIENTO_ROUTES: Routes = [
  {
    path: 'uiaf/productos',
    canActivate: [permisoGuard],
    data: { permiso: 'UIAF_PRODUCTOS_VIEW' },
    loadComponent: () => import('./uiaf/productos/productos-uiaf.component')
      .then(m => m.ProductosUiafComponent)
  },
  {
    path: 'uiaf/transacciones',
    canActivate: [permisoGuard],
    data: { permiso: 'UIAF_TRANSACCIONES_VIEW' },
    loadComponent: () => import('./uiaf/transacciones/transacciones-uiaf.component')
      .then(m => m.TransaccionesUiafComponent)
  },
  { path: '', pathMatch: 'full', redirectTo: 'uiaf/productos' }
];
