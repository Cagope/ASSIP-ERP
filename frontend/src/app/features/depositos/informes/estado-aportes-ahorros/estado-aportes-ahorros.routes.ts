import { Routes } from '@angular/router';

// 📊 Componente standalone del informe
import { EstadoAportesAhorrosComponent } from './estado-aportes-ahorros.component';

// 🔐 Seguridad
import { permisoGuard } from '../../../../core/auth/permiso.guard';

/**
 * 📌 Rutas — Informe: Saldos a una fecha de corte
 * ------------------------------------------------------------
 * Pantalla simple: filtros, resumen y tabla de resultados.
 */
export const ESTADO_APORTES_AHORROS_ROUTES: Routes = [
  {
    path: '',
    component: EstadoAportesAhorrosComponent,
    canActivate: [permisoGuard],
    data: {
      permiso: 'DEPOSITOS_INFORMES_VIEW'
    }
  }
];
