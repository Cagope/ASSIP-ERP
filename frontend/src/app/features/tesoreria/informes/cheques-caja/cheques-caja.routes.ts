import { Routes } from '@angular/router';

// 📊 Componente standalone del informe
import { ChequesCajaComponent } from './cheques-caja.component';

// 🔐 Seguridad
import { permisoGuard } from '../../../../core/auth/permiso.guard';

/**
 * 📌 Rutas — Informe: Cheques en caja
 * ------------------------------------------------------------
 * Pantalla simple: filtros, resumen y tabla de resultados.
 */
export const CHEQUES_CAJA_ROUTES: Routes = [
  {
    path: '',
    component: ChequesCajaComponent,
    canActivate: [permisoGuard],
    data: {
      permiso: 'TESORERIA_MOVIMIENTOS_FONDOS_VIEW'
    }
  }
];
