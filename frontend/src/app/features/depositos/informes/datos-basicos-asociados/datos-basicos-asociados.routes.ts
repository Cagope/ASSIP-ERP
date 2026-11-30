import { Routes } from '@angular/router';

// 📊 Componente standalone del informe
import { DatosBasicosAsociadosComponent } from './datos-basicos-asociados.component';

// 🔐 Seguridad
import { permisoGuard } from '../../../../core/auth/permiso.guard';

/**
 * 📌 Rutas — Informe: Saldos a una fecha de corte
 * ------------------------------------------------------------
 * Pantalla simple: filtros, resumen y tabla de resultados.
 */
export const DATOS_BASICOS_ASOCIADOS_ROUTES: Routes = [
  {
    path: '',
    component: DatosBasicosAsociadosComponent,
    canActivate: [permisoGuard],
    data: {
      permiso: 'DEPOSITOS_INFORMES_VIEW'
    }
  }
];
