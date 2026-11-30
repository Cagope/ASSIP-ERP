export const cdatMenu = {
  title: 'CDAT',
  icon: 'landmark',

  items: [

    // =============================
    // OPERACIÓN
    // =============================
    {
      label: 'Operación',
      children: [

        {
          label: 'Inclusión de CDAT',
          route: '/cdat/cdats',
          permiso: 'CDAT_APERTURA_CREATE'
        },

        {
          label: 'Cancelación / Renovación',
          route: '/cdat/cancelacion',
          permiso: 'CDAT_CANCELACION_EXECUTE'
        }

      ]
    },

    // =============================
    // PROCESOS
    // =============================
    {
      label: 'Procesos',
      children: [

        {
          label: 'Liquidación diaria',
          route: '/cdat/liquidacion-diaria',
          permiso: 'CDAT_LIQUIDACION_DIARIA_EXECUTE'
        },

        {
          label: 'Cierre mensual CDAT',
          route: '/cdat/cierre-mensual-cdat',
          permiso: 'CDAT_CIERRE_MENSUAL_EXECUTE'
        },

        {
          label: 'Causación mensual CDAT',
          route: '/cdat/causacion-mensual-cdat',
          permiso: 'CDAT_CAUSACION_MENSUAL_EXECUTE'
        },

        {
          label: 'Cruce con Contabilidad',
          route: '/cdat/cruce-contabilidad',
          permiso: 'CDAT_INFORMES_VIEW'
        }

      ]
    },

    // =============================
    // ANÁLISIS
    // =============================
    {
      label: 'Análisis',
      children: [

        {
          label: 'Dashboard CDAT',
          route: '/cdat/analisis/dashboard-cdat',
          permiso: 'CDAT_DASHBOARD_VIEW'
        },

        {
          label: 'Concentración CDAT',
          route: '/cdat/analisis/concentracion',
          permiso: 'CDAT_ANALISIS_VIEW'
        },

        {
          label: 'Tasas y condiciones CDAT',
          route: '/cdat/analisis/tasas-condiciones',
          permiso: 'CDAT_ANALISIS_VIEW'
        }

      ]
    },

        // =============================
        // INFORMES
        // =============================
        {
          label: 'Informes',
          children: [

            {
              label: 'Consulta de CDATs',
              route: '/cdat/informes/consulta-cdats',
              permiso: 'CDAT_CONSULTA_INFORME_VIEW'
            },

            {
              label: 'Simulador CDAT',
              route: '/cdat/informes/simulador-cdat',
              permiso: 'CDAT_SIMULADOR_VIEW'
            },

            {
              label: 'Estadísticos CDAT',
              route: '/cdat/informes/estadisticos-cdat',
              permiso: 'CDAT_ESTADISTICOS_VIEW'
            },

            {
              label: 'Intereses y retención',
              route: '/cdat/informes/intereses-retencion',
              permiso: 'CDAT_INFORMES_VIEW'
            },

            {
              label: 'Movimientos diarios',
              route: '/cdat/informes/movimientos-diarios',
              permiso: 'CDAT_INFORMES_VIEW'
            },

            {
              label: 'Por tipo de movimiento',
              route: '/cdat/informes/por-tipo-movimiento',
              permiso: 'CDAT_INFORMES_VIEW'
            },

            {
              label: 'Movimientos por valor',
              route: '/cdat/informes/movimientos-por-valor',
              permiso: 'CDAT_INFORMES_VIEW'
            },

            {
              label: 'Causación mensual de intereses',
              route: '/cdat/informes/causacion-mensual-intereses',
              permiso: 'CDAT_INFORMES_VIEW'
            },

            {
              label: 'Datos básicos',
              route: '/cdat/informes/datos-basicos',
              permiso: 'CDAT_INFORMES_VIEW'
            },

            {
              label: 'CDAT nuevos o a vencer',
              route: '/cdat/informes/nuevos-vencer',
              permiso: 'CDAT_INFORMES_VIEW'
            }

          ]
        }

  ]
};
