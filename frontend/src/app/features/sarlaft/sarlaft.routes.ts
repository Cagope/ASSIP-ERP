
import { Routes } from '@angular/router';
import { permisoGuard } from '../../core/auth/permiso.guard';

export const SARLAFT_ROUTES: Routes = [

  // Personas Desactualizadas
  {
    path: 'actualizacion',
    canActivate: [permisoGuard],
    data: { permiso: 'SARLAFT_INFORMES_VIEW' },
    loadComponent: () =>
      import('./informes/actualizacion/actualizacion-list.component')
        .then(m => m.ActualizacionListComponent),
  },

  // Asociados desactualizados en cartera
  {
    path: 'informes/asociados-desactualizados-cartera',
    canActivate: [permisoGuard],
    data: { permiso: 'SARLAFT_INFORMES_VIEW' },
    loadComponent: () =>
      import('./informes/asociados-desactualizados-cartera/asociados-desactualizados-cartera.component')
        .then(m => m.AsociadosDesactualizadosCarteraComponent),
  },

  // Pagos de cartera con datos desactualizados
  {
    path: 'informes/pagos-cartera-desactualizados',
    canActivate: [permisoGuard],
    data: { permiso: 'SARLAFT_INFORMES_VIEW' },
    loadComponent: () =>
      import('./informes/pagos-cartera-desactualizados/pagos-cartera-desactualizados.component')
        .then(m => m.PagosCarteraDesactualizadosComponent),
  },

  // Fechas de actualización de asociados al cierre mensual
  {
    path: 'informes/fechas-actualizacion-asociados',
    canActivate: [permisoGuard],
    data: { permiso: 'SARLAFT_INFORMES_VIEW' },
    loadComponent: () =>
      import('./informes/fechas-actualizacion-asociados/fechas-actualizacion-asociados.component')
        .then(m => m.FechasActualizacionAsociadosComponent),
  },

  // Titulares desactualizados con CDAT vigentes
  {
    path: 'informes/titulares-desactualizados-cdat',
    canActivate: [permisoGuard],
    data: { permiso: 'SARLAFT_INFORMES_VIEW' },
    loadComponent: () =>
      import('./informes/titulares-desactualizados-cdat/titulares-desactualizados-cdat.component')
        .then(m => m.TitularesDesactualizadosCdatComponent),
  },

  // Aperturas de CDAT con datos desactualizados
  {
    path: 'informes/aperturas-cdat-desactualizados',
    canActivate: [permisoGuard],
    data: { permiso: 'SARLAFT_INFORMES_VIEW' },
    loadComponent: () =>
      import('./informes/aperturas-cdat-desactualizados/aperturas-cdat-desactualizados.component')
        .then(m => m.AperturasCdatDesactualizadosComponent),
  },

  // Cancelaciones de CDAT con datos desactualizados
  {
    path: 'informes/cancelaciones-cdat-desactualizados',
    canActivate: [permisoGuard],
    data: { permiso: 'SARLAFT_INFORMES_VIEW' },
    loadComponent: () =>
      import('./informes/cancelaciones-cdat-desactualizados/cancelaciones-cdat-desactualizados.component')
        .then(m => m.CancelacionesCdatDesactualizadosComponent),
  },

  // Informe para consulta masiva
  {
    path: 'informes/consulta-masiva',
    canActivate: [permisoGuard],
    data: { permiso: 'SARLAFT_INFORMES_VIEW' },
    loadComponent: () =>
      import('./informes/consulta-masiva/consulta-masiva.component')
        .then(m => m.ConsultaMasivaComponent),
  },

  // Datos Demográficos
  {
    path: 'demograficos',
    canActivate: [permisoGuard],
    data: { permiso: 'SARLAFT_INFORMES_VIEW' },
    loadComponent: () =>
      import('./informes/demograficos/demograficos-list.component')
        .then(m => m.DemograficosListComponent),
  },

  // Movimientos Inusuales
  {
    path: 'movimientos-inusuales',
    canActivate: [permisoGuard],
    data: { permiso: 'SARLAFT_INFORMES_VIEW' },
    loadComponent: () =>
      import('./informes/movimientos-inusuales/movimientos-inusuales-list.component')
        .then(m => m.MovimientosInusualesListComponent),
  },

  // Regla 002 — Documento vs Edad
  {
    path: 'regla-002',
    canActivate: [permisoGuard],
    data: { permiso: 'SARLAFT_REGLAS_VIEW' },
    loadComponent: () =>
      import('./informes/regla002/regla002-list.component')
        .then(m => m.Regla002ListComponent),
  },

  // Regla 003 — Forma 03 Prohibida
  {
    path: 'regla-003',
    canActivate: [permisoGuard],
    data: { permiso: 'SARLAFT_REGLAS_VIEW' },
    loadComponent: () =>
      import('./informes/regla003/regla003-list.component')
        .then(m => m.Regla003ListComponent),
  },

  // PARA ASESORES EXTERNOS — Datos asociados
  {
    path: 'asesores/datos-asociados',
    canActivate: [permisoGuard],
    data: { permiso: 'SARLAFT_INFORMES_VIEW' },
    loadComponent: () =>
      import('./asesores/datos_asociados/datos-asociados.component')
        .then(m => m.DatosAsociadosComponent),
  },

  // PARA ASESORES EXTERNOS — Movimientos
  {
    path: 'asesores/movimientos',
    canActivate: [permisoGuard],
    data: { permiso: 'SARLAFT_INFORMES_VIEW' },
    loadComponent: () =>
      import('./asesores/movimientos/movimientos.component')
        .then(m => m.MovimientosComponent),
  },

  // PARA ASESORES EXTERNOS — Movimientos Nuevo Asesor
  {
    path: 'asesores/movimientos-nuevo-asesor',
    canActivate: [permisoGuard],
    data: { permiso: 'SARLAFT_INFORMES_VIEW' },
    loadComponent: () =>
      import('./asesores/movimientos_nuevo_asesor/movimientos-nuevo-asesor.component')
        .then(m => m.MovimientosNuevoAsesorComponent),
  },

  // Redirección inicial
  {
    path: '',
    redirectTo: 'actualizacion',
    pathMatch: 'full',
  },

];
