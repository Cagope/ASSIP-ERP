/**
 * ASSIP ERP - Gestión Gerencial.
 * Centraliza enlaces de consulta existentes sin duplicar componentes ni rutas.
 * Cada opción conserva el permiso VIEW de su módulo de origen.
 */
export const consultasMenu = {
  title: 'Gestión Gerencial',
  items: [
    {
      label: 'Informes',
      children: [
        {
          label: 'Control de operaciones pendientes',
          route: '/tesoreria/informes/operaciones-pendientes',
          permiso: 'TESORERIA_OPERACIONES_PENDIENTES_VIEW'
        }
      ]
    },
    {
      label: 'Consultas',
      children: [
        {
          label: 'Saldos consolidados por edad',
          route: '/consultas/saldos-consolidados-edad',
          permiso: 'GERENCIA_SALDOS_CONSOLIDADOS_EDAD_VIEW'
        },
        {
          label: 'Expediente Integral del Asociado',
          route: '/consultas/expediente-asociado',
          permiso: 'EXPEDIENTE_ASOCIADO_VIEW'
        },
        {
          label: 'Composición de saldos por perfil del asociado',
          route: '/consultas/composicion-saldos',
          permiso: 'GERENCIA_COMPOSICION_SALDOS_VIEW'
        },
        {
          label: 'Cartera',
          children: [
            {
              label: 'Actual',
              route: '/cartera/analisis/vector-comportamiento',
              permiso: 'CARTERA_ANALISIS_VIEW'
            },
            {
              label: 'Por Corte',
              route: '/cartera/analisis/vector-comportamiento/corte',
              permiso: 'CARTERA_ANALISIS_VIEW'
            },
            {
              label: 'Mora Temprana',
              route: '/cartera/analisis/mora-temprana',
              permiso: 'CARTERA_ANALISIS_VIEW'
            },
            {
              label: 'Riesgo y Deterioro',
              route: '/cartera/analisis/riesgo-deterioro',
              permiso: 'CARTERA_ANALISIS_VIEW'
            },
            {
              label: 'Concentración de Cartera',
              route: '/cartera/analisis/concentracion-cartera',
              permiso: 'CARTERA_ANALISIS_VIEW'
            },
            {
              label: 'Garantías y Cobertura',
              route: '/cartera/analisis/garantias-cobertura',
              permiso: 'CARTERA_ANALISIS_VIEW'
            },
            {
              label: 'Reciprocidad de Aportes',
              route: '/cartera/analisis/reciprocidad-aportes',
              permiso: 'CARTERA_ANALISIS_VIEW'
            },
            {
              label: 'Matriz de Rodamiento',
              route: '/cartera/analisis/matriz-rodamiento',
              permiso: 'CARTERA_ANALISIS_VIEW'
            },
            {
              label: 'Análisis de Cosechas',
              route: '/cartera/analisis/cosechas',
              permiso: 'CARTERA_ANALISIS_VIEW'
            },
            {
              label: 'Curación y Reincidencia',
              route: '/cartera/analisis/curacion-reincidencia',
              permiso: 'CARTERA_ANALISIS_VIEW'
            },
            {
              label: 'Cancelación y Prepago',
              route: '/cartera/analisis/cancelacion-prepago',
              permiso: 'CARTERA_ANALISIS_VIEW'
            },
            {
              label: 'Roll Forward',
              route: '/cartera/analisis/roll-forward',
              permiso: 'CARTERA_ANALISIS_VIEW'
            },
            {
              label: 'Reversiones de Pagos',
              route: '/cartera/informes/reversiones-pagos',
              permiso: 'CARTERA_INFORMES_ESPECIALES_VIEW'
            }
          ]
        },
        {
          label: 'Depósitos',
          children: [
            {
              label: 'Concentración de captaciones',
              route: '/depositos/analisis/concentracion',
              permiso: 'DEPOSITOS_ANALISIS_VIEW'
            },
            {
              label: 'Saldos a corte',
              route: '/depositos/informes/saldos-corte',
              permiso: 'DEPOSITOS_INFORMES_VIEW'
            },
            {
              label: 'Extracto de cuenta',
              route: '/depositos/informes/extracto-cuenta',
              permiso: 'DEPOSITOS_EXTRACTO_CUENTA_VIEW'
            },
            {
              label: 'Entradas y salidas',
              route: '/depositos/informes/entradas-salidas',
              permiso: 'DEPOSITOS_INFORMES_VIEW'
            },
            {
              label: 'Movimientos por meses',
              route: '/depositos/informes/movimientos-por-meses',
              permiso: 'DEPOSITOS_MOVIMIENTOS_MESES_VIEW'
            },
            {
              label: 'Movimientos diarios',
              route: '/depositos/informes/movimientos-diarios',
              permiso: 'DEPOSITOS_MOVIMIENTOS_DIARIOS_VIEW'
            },
            {
              label: 'Resumen tipo movimiento',
              route: '/depositos/informes/resumen-tipo-movimiento',
              permiso: 'DEPOSITOS_INFORMES_VIEW'
            },
            {
              label: 'Extracto por valor',
              route: '/depositos/informes/extracto-por-valor',
              permiso: 'DEPOSITOS_INFORMES_VIEW'
            },
            {
              label: 'Extracto asociado',
              route: '/depositos/informes/extracto-asociado',
              permiso: 'DEPOSITOS_EXTRACTO_ASOCIADO_VIEW'
            },
            {
              label: 'Intereses y retención',
              route: '/depositos/informes/intereses-retencion',
              permiso: 'DEPOSITOS_INTERESES_RETENCION_VIEW'
            },
            {
              label: 'Asociados sin movimientos',
              route: '/depositos/informes/asociados-sin-movimientos',
              permiso: 'DEPOSITOS_INFORMES_VIEW'
            },
            {
              label: 'Cuentas nuevas o retiradas',
              route: '/depositos/informes/cuentas-nr',
              permiso: 'DEPOSITOS_INFORMES_VIEW'
            },
            {
              label: 'Informe por rangos',
              route: '/depositos/informes/rangos',
              permiso: 'DEPOSITOS_INFORMES_VIEW'
            },
            {
              label: 'Inconsistencias de saldos',
              route: '/depositos/informes/inconsistencias',
              permiso: 'DEPOSITOS_INFORMES_VIEW'
            },
            {
              label: 'Saldos menores',
              route: '/depositos/informes/saldos-menores',
              permiso: 'DEPOSITOS_INFORMES_VIEW'
            },
            {
              label: 'De promedios',
              route: '/depositos/informes/promedios',
              permiso: 'DEPOSITOS_INFORMES_VIEW'
            },
            {
              label: 'Antigüedad de asociados',
              route: '/depositos/informes/antiguedad-asociados',
              permiso: 'DEPOSITOS_INFORMES_VIEW'
            },
            {
              label: 'Cumpleaños de asociados',
              route: '/depositos/informes/cumpleanios-asociados',
              permiso: 'DEPOSITOS_INFORMES_VIEW'
            },
            {
              label: 'Saldos por rangos de edad',
              route: '/depositos/informes/saldos-rangos-edad',
              permiso: 'DEPOSITOS_INFORMES_VIEW'
            },
            {
              label: 'Estadísticos de asociados',
              route: '/depositos/informes/estadisticos-asociados',
              permiso: 'DEPOSITOS_INFORMES_VIEW'
            },
            {
              label: 'Documentos soporte',
              route: '/depositos/informes/documentos-soporte',
              permiso: 'DEPOSITOS_INFORMES_VIEW'
            },
            {
              label: 'GMF semanal',
              route: '/depositos/informes/gmf-semanal',
              permiso: 'DEPOSITOS_INFORMES_VIEW'
            }
          ]
        },
        {
          label: 'CDAT',
          children: [
            {
              label: 'Concentración CDAT',
              route: '/cdat/analisis/concentracion',
              permiso: 'CDAT_ANALISIS_VIEW'
            },
            {
              label: 'Tasas y condiciones CDAT',
              route: '/cdat/analisis/tasas-condiciones',
              permiso: 'CDAT_ANALISIS_VIEW'
            },
            {
              label: 'Consulta de CDATs',
              route: '/cdat/informes/consulta-cdats',
              permiso: 'CDAT_CONSULTA_INFORME_VIEW'
            },
            {
              label: 'Estadísticos CDAT',
              route: '/cdat/informes/estadisticos-cdat',
              permiso: 'CDAT_ESTADISTICOS_VIEW'
            },
            {
              label: 'Informes por fechas CDAT',
              route: '/cdat/informes/fechas-cdat',
              permiso: 'CDAT_INFORMES_FECHAS_VIEW'
            }
          ]
        },
        {
          label: 'Contabilidad',
          children: [
            {
              label: 'Auxiliar por cuentas',
              route: '/contabilidad/informes/auxiliares/cuentas',
              permiso: 'CONTABILIDAD_AUXILIAR_CUENTAS_VIEW'
            },
            {
              label: 'Exportación de auxiliares',
              route: '/contabilidad/informes/auxiliares/exportacion',
              permiso: 'CONTABILIDAD_AUXILIAR_CUENTAS_VIEW'
            },
            {
              label: 'Balance detallado mensual',
              route: '/contabilidad/informes/balances',
              permiso: 'CONTABILIDAD_BALANCE_DETALLADO_MENSUAL_VIEW'
            },
            {
              label: 'Balance de comprobación',
              route: '/contabilidad/informes/balances/comprobacion',
              permiso: 'CONTABILIDAD_BALANCE_DETALLADO_MENSUAL_VIEW'
            },
            {
              label: 'Balance comparado mensual',
              route: '/contabilidad/informes/balances/comparado-mensual',
              permiso: 'CONTABILIDAD_BALANCE_DETALLADO_MENSUAL_VIEW'
            },
            {
              label: 'Estado de cuentas',
              route: '/contabilidad/informes/balances/estado-cuentas',
              permiso: 'CONTABILIDAD_BALANCE_DETALLADO_MENSUAL_VIEW'
            },
            {
              label: 'Balances por vigencias',
              route: '/contabilidad/informes/balances/vigencias',
              permiso: 'CONTABILIDAD_BALANCE_DETALLADO_MENSUAL_VIEW'
            },
            {
              label: 'Excedentes o pérdidas sin formato',
              route: '/contabilidad/informes/pyg/sin-formato',
              permiso: 'CONTABILIDAD_EXCEDENTES_PERDIDAS_VIEW'
            },
            {
              label: 'Excedentes o pérdidas con formato comparado',
              route: '/contabilidad/informes/pyg/comparado',
              permiso: 'CONTABILIDAD_EXCEDENTES_PERDIDAS_VIEW'
            },
            {
              label: 'Excedentes o pérdidas con formato individual',
              route: '/contabilidad/informes/pyg/individual',
              permiso: 'CONTABILIDAD_EXCEDENTES_PERDIDAS_VIEW'
            },
            {
              label: 'Caja - Diario',
              route: '/contabilidad/informes/oficiales/caja-diario',
              permiso: 'CONTABILIDAD_INFORMES_OFICIALES_VIEW'
            },
            {
              label: 'Mayor y Balance',
              route: '/contabilidad/informes/oficiales/mayor-balance',
              permiso: 'CONTABILIDAD_INFORMES_OFICIALES_VIEW'
            },
            {
              label: 'Libro diario resumido',
              route: '/contabilidad/informes/especiales/libro-diario-resumido',
              permiso: 'CONTABILIDAD_INFORMES_ESPECIALES_VIEW'
            },
            {
              label: 'Secuencial de comprobantes',
              route: '/contabilidad/informes/especiales/secuencial-comprobantes',
              permiso: 'CONTABILIDAD_INFORMES_ESPECIALES_VIEW'
            },
            {
              label: 'Resumen diario detallado',
              route: '/contabilidad/informes/especiales/resumen-diario-detallado',
              permiso: 'CONTABILIDAD_INFORMES_ESPECIALES_VIEW'
            },
            {
              label: 'Verificar la partida doble',
              route: '/contabilidad/informes/especiales/verificar-partida-doble',
              permiso: 'CONTABILIDAD_INFORMES_ESPECIALES_VIEW'
            },
            {
              label: 'Comprobante resumen',
              route: '/contabilidad/informes/especiales/comprobante-resumen',
              permiso: 'CONTABILIDAD_INFORMES_ESPECIALES_VIEW'
            }
          ]
        },
        {
          label: 'Activos Fijos',
          children: [
            {
              label: 'Maestro de activos',
              route: '/activos-fijos/informes/maestro-activos',
              permiso: 'ACTIVOS_FIJOS_INFORMES_VIEW'
            },
            {
              label: 'Movimientos de activos',
              route: '/activos-fijos/informes/movimientos-activos',
              permiso: 'ACTIVOS_FIJOS_INFORMES_VIEW'
            },
            {
              label: 'Kardex por activo',
              route: '/activos-fijos/informes/kardex-activo',
              permiso: 'ACTIVOS_FIJOS_INFORMES_VIEW'
            },
            {
              label: 'Resumen mensual',
              route: '/activos-fijos/informes/resumen-movimientos',
              permiso: 'ACTIVOS_FIJOS_INFORMES_VIEW'
            },
            {
              label: 'Depreciación entre fechas',
              route: '/activos-fijos/informes/depreciacion',
              permiso: 'ACTIVOS_FIJOS_INFORMES_VIEW'
            }
          ]
        }
      ]
    },
    {
      label: 'Dashboards',
      children: [
        { label: 'Dashboard de Depósitos', route: '/depositos/analisis/dashboard-depositos', permiso: 'DEPOSITOS_DASHBOARD_VIEW' },
        { label: 'Dashboard de Cartera', route: '/cartera/analisis/dashboard-cartera', permiso: 'CARTERA_DASHBOARD_VIEW' },
        { label: 'Dashboard de CDAT', route: '/cdat/analisis/dashboard-cdat', permiso: 'CDAT_DASHBOARD_VIEW' },
        { label: 'Dashboard Contable', route: '/contabilidad/dashboard', permiso: 'CONTABILIDAD_VIEW' }
      ]
    }
  ]
};
