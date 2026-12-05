import { Routes } from '@angular/router';
import { permisoGuard } from '../../core/auth/permiso.guard';

export const TESORERIA_ROUTES: Routes = [

  {
    path: 'sobrantes-faltantes',
    canActivate: [permisoGuard],
    data: { permiso: 'TESORERIA_SOBRANTES_FALTANTES_VIEW' },
    loadComponent: () =>
      import('./sobrantes-faltantes/sobrantes-faltantes.component')
        .then(m => m.SobrantesFaltantesComponent)
  },

  // =========================================================
  // MOVIMIENTOS DE FONDOS
  // Consignaciones, retiros y traslados
  // =========================================================
  {
    path: 'movimientos-fondos',
    canActivate: [permisoGuard],
    data: { permiso: 'TESORERIA_MOVIMIENTOS_FONDOS_VIEW' },
    loadComponent: () =>
      import('./movimientos-fondos/movimientos-fondos')
        .then(m => m.MovimientosFondosComponent)
  },

  // =========================================================
  // OPERACIONES PENDIENTES
  // Obligaciones, distribución y ejecución de pagos
  // =========================================================
  {
    path: 'operaciones-pendientes',
    canActivate: [permisoGuard],
    data: { permiso: 'TESORERIA_OPERACIONES_PENDIENTES_VIEW' },
    loadComponent: () =>
      import('./operaciones-pendientes/operaciones-pendientes.component')
        .then(m => m.OperacionesPendientesComponent)
  },

  // =========================================================
  // AUTORIZACIÓN DE COMPROBANTES
  // Consulta, autorización, rechazo y anulación
  // =========================================================
  {
    path: 'autorizacion-comprobantes',
    canActivate: [permisoGuard],
    data: { permiso: 'TESORERIA_AUTORIZACION_COMPROBANTES_VIEW' },
    loadComponent: () =>
      import('./autorizacion-comprobantes/autorizacion-comprobantes')
        .then(m => m.AutorizacionComprobantesComponent)
  },

  // =========================================================
  // INFORMES - CHEQUES DE CAJA
  // =========================================================
  {
    path: 'informes/cheques-caja',
    loadChildren: () =>
      import('./informes/cheques-caja/cheques-caja.routes')
        .then(m => m.CHEQUES_CAJA_ROUTES)
  },

  // =========================================================
  // INFORMES - DISPONIBILIDAD DE RECURSOS
  // Saldos de cajas, bancos, equivalentes y efectivo restringido
  // =========================================================
  {
    path: 'informes/disponibilidad',
    canActivate: [permisoGuard],
    data: { permiso: 'TESORERIA_INFORMES_DISPONIBILIDAD_VIEW' },
    loadComponent: () =>
      import('./informes/disponibilidad/disponibilidad-recursos.component')
        .then(m => m.DisponibilidadRecursosComponent)
  },

  // INFORMES - SALDOS PROMEDIOS DIARIOS
  {
    path: 'informes/saldos-promedios',
    canActivate: [permisoGuard],
    data: { permiso: 'TESORERIA_INFORMES_SALDOS_PROMEDIOS_VIEW' },
    loadComponent: () =>
      import('./informes/saldos-promedios/saldos-promedios.component')
        .then(m => m.SaldosPromediosComponent)
  },

  // INFORMES - CUENTAS COMPENSATORIAS
  {
    path: 'informes/cuentas-compensatorias',
    canActivate: [permisoGuard],
    data: { permiso: 'TESORERIA_INFORMES_CUENTAS_COMPENSATORIAS_VIEW' },
    loadComponent: () =>
      import('./informes/cuentas-compensatorias/cuentas-compensatorias.component')
        .then(m => m.CuentasCompensatoriasComponent)
  },

  // INFORMES - FONDO DE LIQUIDEZ
  {
    path: 'informes/fondo-liquidez',
    canActivate: [permisoGuard],
    data: { permiso: 'TESORERIA_INFORMES_FONDO_LIQUIDEZ_VIEW' },
    loadComponent: () =>
      import('./informes/fondo-liquidez/fondo-liquidez.component')
        .then(m => m.FondoLiquidezComponent)
  },

  // INFORMES - SOBRANTES Y FALTANTES DE CAJA
  {
    path: 'informes/sobrantes-faltantes',
    canActivate: [permisoGuard],
    data: { permiso: 'TESORERIA_MOVIMIENTOS_FONDOS_VIEW' },
    loadComponent: () =>
      import('./informes/sobrantes-faltantes/sobrantes-faltantes.component')
        .then(m => m.SobrantesFaltantesInformeComponent)
  },

  // INFORMES - CONTROL DE LÍMITES DE EFECTIVO
  {
    path: 'informes/limites-efectivo',
    canActivate: [permisoGuard],
    data: { permiso: 'TESORERIA_MOVIMIENTOS_FONDOS_VIEW' },
    loadComponent: () =>
      import('./informes/limites-efectivo/limites-efectivo.component')
        .then(m => m.LimitesEfectivoComponent)
  },

  // INFORMES - CONTROL DE OPERACIONES PENDIENTES
  {
    path: 'informes/operaciones-pendientes',
    canActivate: [permisoGuard],
    data: { permiso: 'TESORERIA_OPERACIONES_PENDIENTES_VIEW' },
    loadComponent: () =>
      import('./informes/operaciones-pendientes/operaciones-pendientes.component')
        .then(m => m.OperacionesPendientesInformeComponent)
  },

  // INFORMES - CONCENTRACIÓN BANCARIA
  {
    path: 'informes/concentracion-bancaria',
    canActivate: [permisoGuard],
    data: { permiso: 'TESORERIA_INFORMES_CONCENTRACION_BANCARIA_VIEW' },
    loadComponent: () =>
      import('./informes/concentracion-bancaria/concentracion-bancaria.component')
        .then(m => m.ConcentracionBancariaComponent)
  },

  // =========================================================
  // ANÁLISIS - DASHBOARD DE TESORERÍA
  // =========================================================
  {
    path: 'analisis/dashboard',
    canActivate: [permisoGuard],
    data: { permiso: 'TESORERIA_ANALISIS_DASHBOARD_VIEW' },
    loadComponent: () =>
      import('./analisis/dashboard/dashboard-tesoreria.component')
        .then(m => m.DashboardTesoreriaComponent)
  }

];
