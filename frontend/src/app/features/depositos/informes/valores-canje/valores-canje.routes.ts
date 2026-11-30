import { Routes } from '@angular/router';

// 📊 Componente standalone del informe
import { ValoresCanjeComponent } from './valores-canje.component';

// 🔐 Seguridad
import { permisoGuard } from '../../../../core/auth/permiso.guard';

/**
 * 📌 Rutas — Informe: Valores en canje
 * ------------------------------------------------------------
 * Pantalla simple: filtros, resumen y tabla de resultados.
 */
export const VALORES_CANJE_ROUTES: Routes = [
  {
    path: '',
    component: ValoresCanjeComponent,
    canActivate: [permisoGuard],
    data: {
      permiso: 'DEPOSITOS_INFORMES_VIEW'
    }
  }
];
