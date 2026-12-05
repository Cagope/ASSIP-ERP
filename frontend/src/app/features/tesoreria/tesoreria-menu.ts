export const tesoreriaMenu = {
  title: 'Tesorería',
  icon: 'wallet',

  items: [

    // =========================================================
    // OPERACIÓN
    // =========================================================
    {
      label: 'Operación',
      children: [

        // -----------------------------------------------------
        // MOVIMIENTOS DE FONDOS
        // Consignaciones, retiros y traslados
        // -----------------------------------------------------
        {
          label: 'Movimientos de Fondos',
          route: '/tesoreria/movimientos-fondos',
          permiso: 'TESORERIA_MOVIMIENTOS_FONDOS_VIEW'
        },

        // -----------------------------------------------------
        // OPERACIONES PENDIENTES
        // Obligaciones y pagos de Tesorería
        // -----------------------------------------------------
        {
          label: 'Sobrantes y faltantes de Caja',
          route: '/tesoreria/sobrantes-faltantes',
          permiso: 'TESORERIA_SOBRANTES_FALTANTES_VIEW'
        },

        {
          label: 'Operaciones Pendientes',
          route: '/tesoreria/operaciones-pendientes',
          permiso: 'TESORERIA_MOVIMIENTOS_FONDOS_VIEW'
        },

        // -----------------------------------------------------
        // AUTORIZACIÓN DE COMPROBANTES
        // Consulta, autorización, rechazo y anulación
        // -----------------------------------------------------
        {
          label: 'Autorización de Comprobantes',
          route: '/tesoreria/autorizacion-comprobantes',
          permiso: 'TESORERIA_AUTORIZACION_COMPROBANTES_VIEW'
        }

      ]
    },

    // =========================================================
    // INFORMES
    // =========================================================
    {
      label: 'Informes',
      children: [

        // -----------------------------------------------------
        // CHEQUES EN CAJA
        // -----------------------------------------------------
        {
          label: 'Cheques en caja',
          route: '/tesoreria/informes/cheques-caja',
          permiso: 'TESORERIA_MOVIMIENTOS_FONDOS_VIEW'
        },

        // -----------------------------------------------------
        // DISPONIBILIDAD DE RECURSOS
        // Saldos del grupo contable 11 a fecha de corte
        // -----------------------------------------------------
        {
          label: 'Disponibilidad de recursos',
          route: '/tesoreria/informes/disponibilidad',
          permiso: 'TESORERIA_INFORMES_DISPONIBILIDAD_VIEW'
        },

        {
          label: 'Saldos promedio diarios',
          route: '/tesoreria/informes/saldos-promedios',
          permiso: 'TESORERIA_INFORMES_SALDOS_PROMEDIOS_VIEW'
        },

        {
          label: 'Control de cuentas compensatorias',
          route: '/tesoreria/informes/cuentas-compensatorias',
          permiso: 'TESORERIA_INFORMES_CUENTAS_COMPENSATORIAS_VIEW'
        },
        {
          label: 'Fondo de liquidez',
          route: '/tesoreria/informes/fondo-liquidez',
          permiso: 'TESORERIA_INFORMES_FONDO_LIQUIDEZ_VIEW'
        },
        {
          label: 'Sobrantes y faltantes de Caja',
          route: '/tesoreria/informes/sobrantes-faltantes',
          permiso: 'TESORERIA_MOVIMIENTOS_FONDOS_VIEW'
        },
        {
          label: 'Control de límites de efectivo',
          route: '/tesoreria/informes/limites-efectivo',
          permiso: 'TESORERIA_MOVIMIENTOS_FONDOS_VIEW'
        },
        {
          label: 'Control de operaciones pendientes',
          route: '/tesoreria/informes/operaciones-pendientes',
          permiso: 'TESORERIA_OPERACIONES_PENDIENTES_VIEW'
        },
        {
          label: 'Concentración bancaria',
          route: '/tesoreria/informes/concentracion-bancaria',
          permiso: 'TESORERIA_INFORMES_CONCENTRACION_BANCARIA_VIEW'
        }

      ]
    },

    // =========================================================
    // ANÁLISIS
    // =========================================================
    {
      label: 'Análisis',
      children: [

        // -----------------------------------------------------
        // DASHBOARD DE TESORERÍA
        // -----------------------------------------------------
        {
          label: 'Dashboard de Tesorería',
          route: '/tesoreria/analisis/dashboard',
          permiso: 'TESORERIA_ANALISIS_DASHBOARD_VIEW'
        }

      ]
    }

  ]
};
