import { Routes } from '@angular/router';

// 📊 Componente standalone del informe
import { AhorrosSinAportesComponent } from './ahorros-sin-aportes.component';

// 🔐 Seguridad
import { permisoGuard } from '../../../../core/auth/permiso.guard';

/**
 * 📌 Rutas — Informe: Saldos a una fecha de corte
 * ------------------------------------------------------------
 * Pantalla simple: filtros, resumen y tabla de resultados.
 */
export const AHORROS_SIN_APORTES_ROUTES: Routes = [
  {
    path: '',
    component: AhorrosSinAportesComponent,
    canActivate: [permisoGuard],
    data: {
      permiso: 'DEPOSITOS_INFORMES_VIEW'
    }
  }
];
