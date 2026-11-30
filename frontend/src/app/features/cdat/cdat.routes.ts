import { Routes } from '@angular/router';
import { permisoGuard } from '../../core/auth/permiso.guard';

// =============================
// CDAT CRUD
// =============================
import { CDATS_ROUTES } from './cdats/cdats.routes';

// =============================
// CONSULTAS
// =============================
import { CONSULTA_CDATS_ROUTES } from './informes/consulta-cdats/consulta-cdats.routes';

// =============================
// CIERRE MENSUAL CDAT
// =============================
import { CIERRE_MENSUAL_CDAT_ROUTES } from './cierre_mensual_cdat/cierre-mensual-cdat.routes';

// =============================
// CAUSACIÓN MENSUAL CDAT
// =============================
import { CAUSACION_MENSUAL_CDAT_ROUTES } from './causacion_mensual_cdat/causacion-mensual-cdat.routes';

// =============================
// ESTADÍSTICOS CDAT
// =============================
import { ESTADISTICOS_CDAT_ROUTES } from './informes/estadisticos-cdat/estadisticos-cdat.routes';

// =============================
// FECHAS CDAT
// =============================

// =============================
// ANÁLISIS - CONCENTRACIÓN CDAT
// =============================
import { CONCENTRACION_CDAT_ROUTES } from './analisis/concentracion/concentracion-cdat.routes';

// =============================
// ANÁLISIS - TASAS Y CONDICIONES CDAT
// =============================
import { TASAS_CONDICIONES_CDAT_ROUTES } from './analisis/tasas-condiciones/tasas-condiciones-cdat.routes';


export const CDAT_ROUTES: Routes = [
  {
    path: 'cruce-contabilidad',
    canActivate: [permisoGuard],
    data: { permiso: 'CDAT_INFORMES_VIEW' },
    loadComponent: () => import('./cruce-contabilidad/cdat-cruce-contabilidad.component')
      .then(m => m.CdatCruceContabilidadComponent)
  },

  {
    path: 'informes/datos-basicos',
    canActivate: [permisoGuard],
    data: { permiso: 'CDAT_INFORMES_VIEW' },
    loadChildren: () => import('./informes/datos-basicos/cdatdatos-basicos.routes')
      .then(m => m.DATOS_BASICOS_ROUTES)
  },

  // =============================
  // CAUSACIÓN MENSUAL DE INTERESES - INFORME
  // =============================
  {
    path: 'informes/causacion-mensual-intereses',
    canActivate: [permisoGuard],
    data: { permiso: 'CDAT_INFORMES_VIEW' },
    loadChildren: () =>
      import('./informes/causacion-mensual-intereses/cdatcausacion-mensual-intereses.routes')
        .then(m => m.CAUSACION_MENSUAL_INTERESES_ROUTES)
  },

  // =============================
  // MOVIMIENTOS POR VALOR CDAT
  // =============================
  {
    path: 'informes/movimientos-por-valor',
    canActivate: [permisoGuard],
    data: { permiso: 'CDAT_INFORMES_VIEW' },
    loadChildren: () =>
      import('./informes/movimientos-por-valor/cdatmovimientos-por-valor.routes')
        .then(m => m.MOVIMIENTOS_POR_VALOR_ROUTES)
  },

  // =============================
  // POR TIPO DE MOVIMIENTO CDAT
  // =============================
  {
    path: 'informes/por-tipo-movimiento',
    canActivate: [permisoGuard],
    data: { permiso: 'CDAT_INFORMES_VIEW' },
    loadChildren: () =>
      import('./informes/por-tipo-movimiento/cdatpor-tipo-movimiento.routes')
        .then(m => m.POR_TIPO_MOVIMIENTO_ROUTES)
  },

  // =============================
  // INTERESES Y RETENCIÓN CDAT
  // =============================
  {
    path: 'informes/intereses-retencion',
    canActivate: [permisoGuard],
    data: { permiso: 'CDAT_INFORMES_VIEW' },
    loadChildren: () =>
      import('./informes/intereses-retencion/cdatintereses-retencion.routes')
        .then(m => m.INTERESES_RETENCION_ROUTES)
  },

  // =============================
  // MOVIMIENTOS DIARIOS CDAT
  // =============================
  {
    path: 'informes/movimientos-diarios',
    canActivate: [permisoGuard],
    data: { permiso: 'CDAT_INFORMES_VIEW' },
    loadChildren: () =>
      import('./informes/movimientos-diarios/cdatmovimientos-diarios.routes')
        .then(m => m.MOVIMIENTOS_DIARIOS_ROUTES)
  },

  // =============================
  // INCLUSIÓN / APERTURA
  // =============================
  {
    path: 'cdats',
    canActivate: [permisoGuard],
    data: { permiso: 'CDAT_APERTURA_CREATE' },
    children: CDATS_ROUTES
  },

  // =============================
  // CANCELACIÓN / RENOVACIÓN
  // =============================
  {
    path: 'cancelacion',
    canActivate: [permisoGuard],
    data: { permiso: 'CDAT_CANCELACION_EXECUTE' },
    loadComponent: () =>
      import('./cancelacion/cdat-cancelacion.component')
        .then(m => m.CdatCancelacionComponent)
  },

  // =============================
  // LIQUIDACIÓN DIARIA
  // =============================
  {
    path: 'liquidacion-diaria',
    canActivate: [permisoGuard],
    data: { permiso: 'CDAT_LIQUIDACION_DIARIA_EXECUTE' },
    loadComponent: () =>
      import('./liquidacion-diaria/cdat-liquidacion-diaria.component')
        .then(m => m.CdatLiquidacionDiariaComponent)
  },

  // =============================
  // CIERRE MENSUAL CDAT
  // =============================
  {
    path: 'cierre-mensual-cdat',
    canActivate: [permisoGuard],
    data: { permiso: 'CDAT_CIERRE_MENSUAL_EXECUTE' },
    children: CIERRE_MENSUAL_CDAT_ROUTES
  },

  // =============================
  // CAUSACIÓN MENSUAL CDAT
  // =============================
  {
    path: 'causacion-mensual-cdat',
    canActivate: [permisoGuard],
    data: { permiso: 'CDAT_CAUSACION_MENSUAL_EXECUTE' },
    children: CAUSACION_MENSUAL_CDAT_ROUTES
  },

  // =============================
  // CONSULTA CDATS
  // =============================
  {
    path: 'informes/consulta-cdats',
    canActivate: [permisoGuard],
    data: { permiso: 'CDAT_CONSULTA_INFORME_VIEW' },
    children: CONSULTA_CDATS_ROUTES
  },

  // =============================
  // SIMULADOR CDAT
  // =============================
  {
    path: 'informes/simulador-cdat',
    canActivate: [permisoGuard],
    data: { permiso: 'CDAT_SIMULADOR_VIEW' },
    loadChildren: () =>
      import('./informes/simulador-cdat/simulador-cdat.routes')
        .then(m => m.SIMULADOR_CDAT_ROUTES)
  },

  // =============================
  // ESTADÍSTICOS CDAT
  // =============================
  {
    path: 'informes/estadisticos-cdat',
    canActivate: [permisoGuard],
    data: { permiso: 'CDAT_ESTADISTICOS_VIEW' },
    children: ESTADISTICOS_CDAT_ROUTES
  },

  // =============================
  // FECHAS CDAT
  // =============================
  {
    path: 'informes/nuevos-vencer',
    canActivate: [permisoGuard],
    data: { permiso: 'CDAT_INFORMES_VIEW' },
    loadChildren: () => import('./informes/nuevos-vencer/cdatnuevos-vencer.routes')
      .then(m => m.NUEVOS_VENCER_ROUTES)
  },

  // =============================
  // DASHBOARD CDAT
  // =============================
  {
    path: 'analisis/dashboard-cdat',
    canActivate: [permisoGuard],
    data: { permiso: 'CDAT_DASHBOARD_VIEW' },
    loadComponent: () =>
      import('./analisis/dashboard-cdat/dashboard-cdat.component')
        .then(m => m.DashboardCdatComponent)
  },

  // =============================
  // ANÁLISIS - CONCENTRACIÓN CDAT
  // =============================
  {
    path: 'analisis/concentracion',
    canActivate: [permisoGuard],
    data: { permiso: 'CDAT_ANALISIS_VIEW' },
    children: CONCENTRACION_CDAT_ROUTES
  },

  // =============================
  // ANÁLISIS - TASAS Y CONDICIONES CDAT
  // =============================
  {
    path: 'analisis/tasas-condiciones',
    canActivate: [permisoGuard],
    data: { permiso: 'CDAT_ANALISIS_VIEW' },
    children: TASAS_CONDICIONES_CDAT_ROUTES
  }

];
