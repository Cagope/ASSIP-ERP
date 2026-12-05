import { Routes } from '@angular/router';

import { permisoGuard } from '../../../../core/auth/permiso.guard';

export const PLANTA_PERSONAL_ROUTES: Routes = [
  {
    path: '',
    canActivate: [permisoGuard],
    data: { permiso: 'NOMINA_INFORMES_VIEW' },
    loadComponent: () =>
      import('./planta-personal.component')
        .then(m => m.PlantaPersonalComponent)
  }
];
