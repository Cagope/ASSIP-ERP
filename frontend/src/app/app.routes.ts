import { Routes } from '@angular/router';
import { authGuard } from './core/auth/auth.guard';

export const routes: Routes = [

  {
    path: 'login',
    loadComponent: () =>
      import('./core/auth/login/login.component')
        .then(m => m.LoginComponent)
  },

  {
    path: 'cambiar-password',
    loadComponent: () =>
      import('./core/auth/cambiar-password/cambiar-password.component')
        .then(m => m.CambiarPasswordComponent),
    canActivate: [authGuard]
  },

  {
    path: '',
    loadComponent: () =>
      import('./layout/main-layout.component')
        .then(m => m.MainLayoutComponent),
    canActivate: [authGuard],

    children: [

      // === PANTALLA PRINCIPAL ===
      {
        path: '',
        pathMatch: 'full',
        loadComponent: () =>
          import('./features/inicio/inicio.component')
            .then(m => m.InicioComponent)
      },

      // === GENERAL ===
      {
        path: 'general',
        loadChildren: () =>
          import('./features/general/general.routes')
            .then(m => m.GENERAL_ROUTES)
      },

      // === HOJA DE VIDA ===
      {
        path: 'hoja-vida',
        loadChildren: () =>
          import('./features/hoja-vida/hoja-vida.routes')
            .then(m => m.HOJA_VIDA_ROUTES)
      },

      // === DEPÓSITOS ===
      {
        path: 'depositos',
        loadChildren: () =>
          import('./features/depositos/depositos.routes')
            .then(m => m.DEPOSITOS_ROUTES)
      },

      // === CARTERA ===
      {
        path: 'cartera',
        loadChildren: () =>
          import('./features/cartera/cartera.routes')
            .then(m => m.CARTERA_ROUTES)
      },

      // === CDAT ===
      {
        path: 'cdat',
        loadChildren: () =>
          import('./features/cdat/cdat.routes')
            .then(m => m.CDAT_ROUTES)
      },

      // === CONSULTAS ===
      {
        path: 'consultas',
        loadChildren: () =>
          import('./features/consultas/consultas.routes')
            .then(m => m.CONSULTAS_ROUTES)
      },

      // === CAJAS ===
      {
        path: 'cajas',
        loadChildren: () =>
          import('./features/cajas/cajas.routes')
            .then(m => m.CAJAS_ROUTES)
      },

      // === TESORERÍA ===
      {
        path: 'tesoreria',
        loadChildren: () =>
          import('./features/tesoreria/tesoreria.routes')
            .then(m => m.TESORERIA_ROUTES)
      },

      // === SARLAFT ===
      {
        path: 'sarlaft',
        loadChildren: () =>
          import('./features/sarlaft/sarlaft.routes')
            .then(m => m.SARLAFT_ROUTES)
      },

      // === OFICIAL DE CUMPLIMIENTO (INDEPENDIENTE DE SARLAFT) ===
      {
        path: 'oficial-cumplimiento',
        loadChildren: () =>
          import('./features/oficial-cumplimiento/oficial-cumplimiento.routes')
            .then(m => m.OFICIAL_CUMPLIMIENTO_ROUTES)
      },

      // === SEGURIDAD ===
      {
        path: 'seguridad',
        loadChildren: () =>
          import('./features/seguridad/seguridad.routes')
            .then(m => m.SEGURIDAD_ROUTES)
      },

      // === CONTABILIDAD ===
      {
        path: 'contabilidad',
        loadChildren: () =>
          import('./features/contabilidad/contabilidad.routes')
            .then(m => m.CONTABILIDAD_ROUTES)
      },

      // === ACTIVOS FIJOS ===
      {
        path: 'activos-fijos',
        loadChildren: () =>
          import('./features/activos-fijos/activos-fijos.routes')
            .then(m => m.ACTIVOS_FIJOS_ROUTES)
      },

      // === NÓMINA ===
      {
        path: 'nomina',
        loadChildren: () =>
          import('./features/nomina/nomina.routes')
            .then(m => m.NOMINA_ROUTES)
      },

      // === SUPERINTENDENCIA SES ===
      {
        path: 'ses',
        loadChildren: () =>
          import('./features/ses/ses.routes')
            .then(m => m.sesRoutes)
      }

    ]
  },

  {
    path: '**',
    redirectTo: ''
  }

];
