import { CARTERA_EDADES_MORA_ROUTES } from './informes/edades-mora/cartera-edades-mora.routes';
import { CARTERA_GENERAL_ROUTES } from './informes/general/cartera-general.routes';
import {
  Routes
} from '@angular/router';

import {
  permisoGuard
} from '../../core/auth/permiso.guard';


// =========================================================
// PAGO DE CUOTAS V1
// =========================================================

import {
  PAGO_CUOTAS_V1_ROUTES
} from './pago-cuotas_v1/pago-cuotas_v1.routes';

import {
  PRORROGAS_V1_ROUTES
} from './prorrogas_v1/prorrogas_v1.routes';


// =========================================================
// CONSULTA DE CRÉDITOS
// =========================================================

import {
  CONSULTA_CREDITOS_ROUTES
} from './consulta-creditos/consulta-creditos.routes';


// =========================================================
// ORIGINACIÓN DE CARTERA
// =========================================================

import {
  ORIGINACION_ROUTES
} from './originacion/originacion.routes';


// =========================================================
// CIERRE MENSUAL
// =========================================================

import {
  CIERRE_MENSUAL_CARTERA_ROUTES
} from './cierre-mensual/cierre-mensual-cartera.routes';


// =========================================================
// EVALUACIÓN DE CARTERA
// =========================================================

import {
  EVALUACION_CARTERA_ROUTES
} from './evaluacion/evaluaciones/evaluacion-cartera.routes';


// =========================================================
// RESULTADOS CENTRAL DE RIESGOS
// =========================================================

import {
  CENTRAL_RIESGO_RESULTADO_ROUTES
} from './evaluacion/central-riesgos/resultados/central-riesgo-resultado.routes';


// =========================================================
// VECTOR DE COMPORTAMIENTO - ACTUAL
// =========================================================

import {
  VECTOR_COMPORTAMIENTO_ROUTES
} from './analisis/vector-comportamiento/actual/vector-comportamiento.routes';


// =========================================================
// VECTOR DE COMPORTAMIENTO - CORTE
// =========================================================

import {
  VECTOR_COMPORTAMIENTO_CORTE_ROUTES
} from './analisis/vector-comportamiento/corte/vector-comportamiento-corte.routes';


// =========================================================
// DASHBOARD DE CARTERA
// =========================================================


// =========================================================
// MATRIZ DE RODAMIENTO
// =========================================================

import {
  MATRIZ_RODAMIENTO_ROUTES
} from './analisis/matriz-rodamiento/matriz-rodamiento.routes';


// =========================================================
// ANÁLISIS DE COSECHAS
// =========================================================

import {
  COSECHAS_ROUTES
} from './analisis/cosechas/cosechas.routes';


// =========================================================
// ANÁLISIS DE RIESGO Y DETERIORO
// =========================================================

import {
  RIESGO_DETERIORO_ROUTES
} from './analisis/riesgo-deterioro/riesgo-deterioro.routes';


// =========================================================
// MORA TEMPRANA / CALIDAD DE ORIGINACIÓN
// =========================================================

import {
  MORA_TEMPRANA_ROUTES
} from './analisis/mora-temprana/mora-temprana.routes';


// =========================================================
// CURACIÓN Y REINCIDENCIA
// =========================================================

import {
  CURACION_REINCIDENCIA_ROUTES
} from './analisis/curacion-reincidencia/curacion-reincidencia.routes';


// =========================================================
// CONCENTRACIÓN DE CARTERA
// =========================================================

import {
  CONCENTRACION_CARTERA_ROUTES
} from './analisis/concentracion-cartera/concentracion-cartera.routes';


// =========================================================
// GARANTÍAS Y COBERTURA
// =========================================================

import {
  GARANTIAS_COBERTURA_ROUTES
} from './analisis/garantias-cobertura/garantias-cobertura.routes';


// =========================================================
// RECIPROCIDAD DE APORTES
// =========================================================

import {
  RECIPROCIDAD_APORTES_ROUTES
} from './analisis/reciprocidad-aportes/reciprocidad-aportes.routes';


// =========================================================
// CANCELACIÓN Y PREPAGO
// =========================================================

import {
  CANCELACION_PREPAGO_ROUTES
} from './analisis/cancelacion-prepago/cancelacion-prepago.routes';


// =========================================================
// ROLL FORWARD
// =========================================================

import {
  ROLL_FORWARD_ROUTES
} from './analisis/roll-forward/roll-forward.routes';


// =========================================================
// INFORME DE REVERSIÓN DE PAGOS
// =========================================================

import {
  INFORME_REVERSION_ROUTES
} from './informes/reversiones/informe-reversion.routes';


// =========================================================
// RUTAS DE CARTERA
// =========================================================

export const CARTERA_ROUTES: Routes = [

  // =======================================================
  // GESTIÓN DE COBRO - CUOTAS A VENCER
  // =======================================================

  {
    path: 'gestion-cobro/primer-aviso',
    canActivate: [permisoGuard],
    data: { permiso: 'CARTERA_GESTION_COBRO_VIEW' },
    loadComponent: () =>
      import('./gestion-cobro/primer-aviso/primer-aviso.component')
        .then(m => m.PrimerAvisoComponent)
  },
  {
    path: 'gestion-cobro/segundo-aviso',
    canActivate: [permisoGuard],
    data: { permiso: 'CARTERA_GESTION_COBRO_VIEW' },
    loadComponent: () =>
      import('./gestion-cobro/segundo-aviso/segundo-aviso.component')
        .then(m => m.SegundoAvisoComponent)
  },
  {
    path: 'gestion-cobro/abogados',
    canActivate: [permisoGuard],
    data: { permiso: 'CARTERA_ABOGADOS_ADMIN', roles: ['ADMIN', 'JEFE_CARTERA'] },
    loadComponent: () =>
      import('./gestion-cobro/abogados/abogados.component')
        .then(m => m.AbogadosComponent)
  },
  {
    path: 'gestion-cobro/informes/entre-fechas',
    canActivate: [permisoGuard],
    data: { permiso: 'CARTERA_GESTION_COBRO_INFORMES_VIEW' },
    loadComponent: () =>
      import('./gestion-cobro/informes/entre-fechas/gestiones-entre-fechas.component')
        .then(m => m.GestionesEntreFechasComponent)
  },
  {
    path: 'gestion-cobro/informes/historial',
    canActivate: [permisoGuard],
    data: { permiso: 'CARTERA_GESTION_COBRO_INFORMES_VIEW' },
    loadComponent: () =>
      import('./gestion-cobro/informes/historial/gestiones-historial.component')
        .then(m => m.GestionesHistorialComponent)
  },
  {
    path: 'gestion-cobro/informes/por-funcionario',
    canActivate: [permisoGuard],
    data: { permiso: 'CARTERA_GESTION_COBRO_INFORMES_VIEW' },
    loadComponent: () =>
      import('./gestion-cobro/informes/por-funcionario/gestiones-por-funcionario.component')
        .then(m => m.GestionesPorFuncionarioComponent)
  },
  {
    path: 'gestion-cobro/informes/resultados-llamadas',
    canActivate: [permisoGuard],
    data: { permiso: 'CARTERA_GESTION_COBRO_INFORMES_VIEW' },
    loadComponent: () =>
      import('./gestion-cobro/informes/resultados-llamadas/resultados-llamadas.component')
        .then(m => m.ResultadosLlamadasComponent)
  },
  {
    path: 'gestion-cobro/informes/cartera-abogados',
    canActivate: [permisoGuard],
    data: { permiso: 'CARTERA_GESTION_COBRO_INFORMES_VIEW' },
    loadComponent: () =>
      import('./gestion-cobro/informes/cartera-abogados/cartera-abogados.component')
        .then(m => m.CarteraAbogadosComponent)
  },
  {
    path: 'gestion-cobro/informes/seguimiento-cartas',
    canActivate: [permisoGuard],
    data: { permiso: 'CARTERA_GESTION_COBRO_INFORMES_VIEW' },
    loadComponent: () =>
      import('./gestion-cobro/informes/seguimiento-cartas/seguimiento-cartas.component')
        .then(m => m.SeguimientoCartasComponent)
  },
  {
    path: 'gestion-cobro/prejuridico',
    canActivate: [permisoGuard],
    data: { permiso: 'CARTERA_GESTION_COBRO_VIEW' },
    loadComponent: () =>
      import('./gestion-cobro/prejuridico/prejuridico.component')
        .then(m => m.PrejuridicoComponent)
  },
  {
    path: 'gestion-cobro/tercer-aviso',
    canActivate: [permisoGuard],
    data: { permiso: 'CARTERA_GESTION_COBRO_VIEW' },
    loadComponent: () =>
      import('./gestion-cobro/tercer-aviso/tercer-aviso.component')
        .then(m => m.TercerAvisoComponent)
  },

  {
    path: 'gestion-cobro/llamadas',
    canActivate: [permisoGuard],
    data: { permiso: 'CARTERA_GESTION_COBRO_VIEW' },
    loadComponent: () =>
      import('./gestion-cobro/llamadas/llamadas.component')
        .then(m => m.LlamadasComponent)
  },

  {
    path: 'gestion-cobro/preventivo',
    canActivate: [permisoGuard],
    data: {
      permiso: 'CARTERA_GESTION_COBRO_VIEW'
    },
    loadComponent: () =>
      import('./gestion-cobro/preventivo/cobro-preventivo.component')
        .then(m => m.CobroPreventivoComponent)
  },


  { path: 'informes/general', children: CARTERA_GENERAL_ROUTES },
  { path: 'informes/edades-mora', children: CARTERA_EDADES_MORA_ROUTES },

  // =======================================================
  // PAGO DE CUOTAS V1
  // =======================================================

  {
    path: 'pago-cuotas',
    canActivate: [permisoGuard],
    data: {
      permiso: 'CARTERA_PAGO_CUOTAS_VIEW'
    },
    children: PAGO_CUOTAS_V1_ROUTES
  },

  // =======================================================
  // PRÓRROGAS V1
  // =======================================================
  {
    path: 'prorrogas',
    canActivate: [permisoGuard],
    data: {
      permiso: 'CARTERA_PAGO_CUOTAS_VIEW'
    },
    children: PRORROGAS_V1_ROUTES
  },

  // =======================================================
  // ADMINISTRACIÓN DE COSTAS JUDICIALES
  // =======================================================

  {
    path: 'costas-judiciales',
    canActivate: [permisoGuard],
    data: {
      permiso: 'CARTERA_COSTAS_JUDICIALES_VIEW'
    },
    loadComponent: () =>
      import('./costas_judiciales/administracion/administracion-costas-judiciales.component')
        .then(m => m.CostasJudicialesComponent)
  },

  // =======================================================
  // PAGOS Y CORRECCIONES DE COSTAS JUDICIALES
  // =======================================================
  {
    path: 'costas-judiciales/pago-extraordinario',
    canActivate: [permisoGuard],
    data: { permiso: 'CARTERA_COSTAS_JUDICIALES_VIEW' },
    loadComponent: () =>
      import('./costas_judiciales/pagoextraordinario/pago-extraordinario-costas-judiciales.component')
        .then(m => m.PagoExtraordinarioCostasJudicialesComponent)
  },

  // =======================================================
  // REVERSIÓN DE PAGOS DE CUOTAS V1
  // =======================================================
  {
    path: 'reversion-pagos',
    canActivate: [permisoGuard],
    data: {
      permiso: 'CARTERA_PAGO_CUOTAS_REVERSION_VIEW'
    },
    loadComponent: () =>
      import(
        './reversion-pagos/reversion-pagos.component'
      ).then(
        m => m.ReversionPagosComponent
      )
  },


  // =======================================================
  // REVERSIÓN DE PRÓRROGAS V1
  // =======================================================
  {
    path: 'reversion-prorrogas',
    canActivate: [permisoGuard],
    data: {
      permiso: 'CARTERA_PAGO_CUOTAS_REVERSION_VIEW'
    },
    loadComponent: () =>
      import(
        './reversion-prorrogas/reversion-prorrogas.component'
      ).then(
        m => m.ReversionProrrogasComponent
      )
  },



  // =======================================================
  // ADMINISTRACIÓN DE SEGUROS
  // =======================================================

  {
    path: 'seguros/administracion',
    canActivate: [permisoGuard],
    data: {
      permiso: 'CARTERA_SEGUROS_ADMIN_VIEW'
    },
    loadComponent: () =>
      import('./seguros/administracion/administracion-seguros.component')
        .then(m => m.AdministracionSegurosComponent)
  },


  // =======================================================
  // CAUSACIÓN EXTRAORDINARIA DE SEGUROS
  // =======================================================

  {
    path: 'seguros/causacion-extraordinaria',
    canActivate: [permisoGuard],
    data: {
      permiso: 'CARTERA_SEGUROS_ADMIN_VIEW'
    },
    loadComponent: () =>
      import('./seguros/causacionextraordinaria/causacion-extraordinaria-seguros.component')
        .then(m => m.CausacionExtraordinariaSegurosComponent)
  },


  // =======================================================
  // PAGOS Y CORRECCIONES DE SEGUROS
  // =======================================================

  {
    path: 'seguros/pago-extraordinario',
    canActivate: [permisoGuard],
    data: {
      permiso: 'CARTERA_SEGUROS_ADMIN_VIEW'
    },
    loadComponent: () =>
      import('./seguros/pagoextraordinario/pago-extraordinario-seguros.component')
        .then(m => m.PagoExtraordinarioSegurosComponent)
  },


  // =======================================================
  // CONSULTA DE CRÉDITOS
  // =======================================================

  {
    path: 'consulta-creditos',
    children: CONSULTA_CREDITOS_ROUTES
  },


  // =======================================================
  // ORIGINACIÓN DE CARTERA
  // =======================================================

  {
    path: 'originacion',
    children: ORIGINACION_ROUTES
  },


  // =======================================================
  // CIERRE MENSUAL
  // =======================================================

  {
    path: 'cierre-mensual',
    children: CIERRE_MENSUAL_CARTERA_ROUTES
  },


  // =======================================================
  // EVALUACIÓN DE CARTERA
  // =======================================================

  {
    path: 'evaluacion/evaluaciones',
    children: EVALUACION_CARTERA_ROUTES
  },


  // =======================================================
  // RESULTADOS CENTRAL DE RIESGOS
  // =======================================================

  {
    path: 'evaluacion/central-riesgos/resultados',
    children: CENTRAL_RIESGO_RESULTADO_ROUTES
  },


  // =======================================================
  // DASHBOARD DE CARTERA
  // =======================================================

  {
    path: 'analisis/dashboard-cartera',
    canActivate: [permisoGuard],
    data: {
      permiso: 'CARTERA_DASHBOARD_VIEW'
    },
    loadComponent: () =>
      import(
        './analisis/dashboard-cartera/dashboard-cartera.component'
      ).then(
        m => m.DashboardCarteraComponent
      )
  },


  // =======================================================
  // VECTOR DE COMPORTAMIENTO - POR CORTE
  // =======================================================

  {
    path: 'analisis/vector-comportamiento/corte',
    children: VECTOR_COMPORTAMIENTO_CORTE_ROUTES
  },


  // =======================================================
  // VECTOR DE COMPORTAMIENTO - ACTUAL
  // =======================================================

  {
    path: 'analisis/vector-comportamiento',
    children: VECTOR_COMPORTAMIENTO_ROUTES
  },


  // =======================================================
  // MATRIZ DE RODAMIENTO
  // =======================================================

  {
    path: 'analisis/matriz-rodamiento',
    children: MATRIZ_RODAMIENTO_ROUTES
  },


  // =======================================================
  // ANÁLISIS DE COSECHAS
  // =======================================================

  {
    path: 'analisis/cosechas',
    children: COSECHAS_ROUTES
  },


  // =======================================================
  // ANÁLISIS DE RIESGO Y DETERIORO
  // =======================================================

  {
    path: 'analisis/riesgo-deterioro',
    children: RIESGO_DETERIORO_ROUTES
  },


  // =======================================================
  // MORA TEMPRANA / CALIDAD DE ORIGINACIÓN
  // =======================================================

  {
    path: 'analisis/mora-temprana',
    children: MORA_TEMPRANA_ROUTES
  },


  // =======================================================
  // CURACIÓN Y REINCIDENCIA
  // =======================================================

  {
    path: 'analisis/curacion-reincidencia',
    children: CURACION_REINCIDENCIA_ROUTES
  },


  // =======================================================
  // CONCENTRACIÓN DE CARTERA
  // =======================================================

  {
    path: 'analisis/concentracion-cartera',
    children: CONCENTRACION_CARTERA_ROUTES
  },


  // =======================================================
  // GARANTÍAS Y COBERTURA
  // =======================================================

  {
    path: 'analisis/garantias-cobertura',
    children: GARANTIAS_COBERTURA_ROUTES
  },


  // =======================================================
  // RECIPROCIDAD DE APORTES
  // =======================================================

  {
    path: 'analisis/reciprocidad-aportes',
    children: RECIPROCIDAD_APORTES_ROUTES
  },


  // =======================================================
  // CANCELACIÓN Y PREPAGO
  // =======================================================

  {
    path: 'analisis/cancelacion-prepago',
    children: CANCELACION_PREPAGO_ROUTES
  },


  // =======================================================
  // ROLL FORWARD
  // =======================================================

  {
    path: 'analisis/roll-forward',
    children: ROLL_FORWARD_ROUTES
  },

  // =======================================================
  // INFORMES - REVERSIÓN DE PAGOS
  // =======================================================

  {
    path: 'informes/reversiones-pagos',
    canActivate: [permisoGuard],
    data: {
      permiso: 'CARTERA_INFORMES_ESPECIALES_VIEW'
    },
    children: INFORME_REVERSION_ROUTES
  },
  {
    path: 'informes/colocacion',
    loadChildren: () => import('./informes/colocacion/cartera-colocacion.routes').then(m => m.CARTERA_COLOCACION_ROUTES)
  },
  { path: 'informes/recuperacion', loadChildren: () => import('./informes/recuperacion/cartera-recuperacion.routes').then(m => m.CARTERA_RECUPERACION_ROUTES) },
  { path: 'informes/cancelados', loadChildren: () => import('./informes/cancelados/cartera-cancelados.routes').then(m => m.CARTERA_CANCELADOS_ROUTES) },
  { path: 'informes/vencimientos', loadChildren: () => import('./informes/vencimientos/cartera-vencimientos.routes').then(m => m.CARTERA_VENCIMIENTOS_ROUTES) },
  { path: 'informes/lineas', loadChildren: () => import('./informes/lineas/cartera-lineas.routes').then(m => m.CARTERA_LINEAS_ROUTES) },
  { path: 'informes/garantias', loadChildren: () => import('./informes/garantias/cartera-garantias.routes').then(m => m.CARTERA_GARANTIAS_ROUTES) },
  { path: 'informes/prorrogas', loadChildren: () => import('./informes/prorrogas/cartera-prorrogas.routes').then(m => m.CARTERA_PRORROGAS_ROUTES) },
  { path: 'informes/seguros', loadChildren: () => import('./informes/seguros/cartera-seguros-informe.routes').then(m => m.CARTERA_SEGUROS_INFORME_ROUTES) },
  { path: 'informes/causacion-seguros', loadChildren: () => import('./informes/causacion-seguros/cartera-causacion-seguros.routes').then(m => m.CARTERA_CAUSACION_SEGUROS_ROUTES) },
  { path: 'informes/movimientos-seguros', loadChildren: () => import('./informes/movimientos-seguros/cartera-movimientos-seguros.routes').then(m => m.CARTERA_MOVIMIENTOS_SEGUROS_ROUTES) },
  { path: 'informes/costas-judiciales', loadChildren: () => import('./informes/costas-judiciales/cartera-costas-judiciales.routes').then(m => m.CARTERA_COSTAS_JUDICIALES_ROUTES) },
  { path: 'informes/movimientos-costas-judiciales', loadChildren: () => import('./informes/movimientos-costas-judiciales/cartera-movimientos-costas-judiciales.routes').then(m => m.CARTERA_MOVIMIENTOS_COSTAS_JUDICIALES_ROUTES) },
  { path: 'informes/alivios-cartera', loadChildren: () => import('./informes/alivios-cartera/cartera-alivios-cartera.routes').then(m => m.CARTERA_ALIVIOS_CARTERA_ROUTES) },
  { path: 'informes/movimientos-alivios', loadChildren: () => import('./informes/movimientos-alivios/cartera-movimientos-alivios.routes').then(m => m.CARTERA_MOVIMIENTOS_ALIVIOS_ROUTES) },
  { path: 'informes/intereses-causados', loadChildren: () => import('./informes/intereses-causados/cartera-intereses-causados-informe.routes').then(m => m.CARTERA_INTERESES_CAUSADOS_INFORME_ROUTES) },
  { path: 'informes/causacion-intereses', loadChildren: () => import('./informes/causacion-intereses/cartera-causacion-intereses.routes').then(m => m.CARTERA_CAUSACION_INTERESES_ROUTES) },
  { path: 'informes/movimientos-intereses-causados', loadChildren: () => import('./informes/movimientos-intereses-causados/cartera-movimientos-intereses-causados.routes').then(m => m.CARTERA_MOVIMIENTOS_INTERESES_CAUSADOS_ROUTES) },
  { path: 'informes/obligaciones-codeudor', loadChildren: () => import('./informes/obligaciones-codeudor/cartera-obligaciones-codeudor.routes').then(m => m.CARTERA_OBLIGACIONES_CODEUDOR_ROUTES) },
  { path: 'informes/cobro-juridico', loadChildren: () => import('./informes/cobro-juridico/cartera-cobro-juridico.routes').then(m => m.CARTERA_COBRO_JURIDICO_ROUTES) },
  { path: 'informes/zonas', loadChildren: () => import('./informes/zonas/cartera-zonas.routes').then(m => m.CARTERA_ZONAS_ROUTES) }
];
