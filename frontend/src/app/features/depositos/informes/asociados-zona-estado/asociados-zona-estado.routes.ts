import { Routes } from '@angular/router';

// 📊 Componente standalone del informe
import { AsociadosZonaEstadoComponent } from './asociados-zona-estado.component';

// 🔐 Seguridad
import { permisoGuard } from '../../../../core/auth/permiso.guard';

/**
 * 📌 Rutas — Informe: Saldos a una fecha de corte
 * ------------------------------------------------------------
 * Pantalla simple: filtros, resumen y tabla de resultados.
 */
export const ASOCIADOS_ZONA_ESTADO_ROUTES: Routes = [
  {
    path: '',
    component: AsociadosZonaEstadoComponent,
    canActivate: [permisoGuard],
    data: {
      permiso: 'DEPOSITOS_INFORMES_VIEW'
    }
  }
];
