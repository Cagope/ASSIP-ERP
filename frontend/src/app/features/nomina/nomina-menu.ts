export const nominaMenu = {
  title: 'Nómina',
  items: [
    {
      label: 'Análisis',
      children: [
        {
          label: 'Dashboard de Nómina',
          route: '/nomina/analisis/dashboard-nomina',
          permiso: 'NOMINA_INFORMES_VIEW'
        }
      ]
    },

    // =========================
    // 👥 PERSONAL
    // =========================
    {
      label: 'Personal',
      children: [
        {
          label: 'Empleados',
          route: '/nomina/empleados',
          permiso: 'NOMINA_VIEW'
        },
        {
          label: 'Contratos',
          route: '/nomina/empleado-contratos',
          permiso: 'NOMINA_VIEW'
        }
      ]
    },

    // =========================
    // 📅 PERÍODOS
    // =========================
    {
      label: 'Períodos de Nómina',
      children: [
        {
          label: 'Generar por año',
          route: '/nomina/periodos/generador',
          permiso: 'NOMINA_PARAMETROS_EDIT'
        },
        {
          label: 'Administración de períodos',
          route: '/nomina/periodos',
          permiso: 'NOMINA_VIEW'
        }
      ]
    },

    // =========================
    // 🧾 NOVEDADES
    // =========================
    {
      label: 'Novedades y Eventos',
      children: [
        {
          label: 'Novedades',
          route: '/nomina/novedades',
          permiso: 'NOMINA_VIEW'
        },
        {
          label: 'Novedades Masivas',
          route: '/nomina/novedades/masivo',
          permiso: 'NOMINA_NOVEDADES_EDIT'
        },
        {
          label: 'Eventos de Liquidación',
          route: '/nomina/eventos-liquidacion',
          permiso: 'NOMINA_VIEW'
        }
      ]
    },

    // =========================
    // 🧮 PROCESOS
    // =========================
    {
      label: 'Procesos de Nómina',
      children: [
        {
          label: 'Liquidación (V1)',
          route: '/nomina/liquidacion',
          permiso: 'NOMINA_LIQUIDACION_EXECUTE'
        },
        {
          label: 'Liquidación (V2)',
          route: '/nomina/liquidacion-v2',
          permiso: 'NOMINA_LIQUIDACION_EXECUTE'
        }
      ]
    },

    // =========================
    // 🧾 CONTABILIZACIÓN
    // =========================
    {
      label: 'Contabilización',
      children: [
        {
          label: 'Liquidación',
          route: '/nomina/contabilizacion/liquidacion',
          permiso: 'NOMINA_CONTABILIZACION_EXECUTE'
        },
        {
          label: 'Seguridad Social',
          route: '/nomina/contabilizacion/aportes-parafiscales',
          permiso: 'NOMINA_CONTABILIZACION_EXECUTE'
        },
        {
          label: 'Prestaciones',
          route: '/nomina/contabilizacion/prestaciones-sociales',
          permiso: 'NOMINA_CONTABILIZACION_EXECUTE'
        }
      ]
    },

    // =========================
    // ⚙ CONFIGURACIÓN
    // =========================
    {
      label: 'Configuración',
      children: [
        {
          label: 'Conceptos de Nómina',
          route: '/nomina/conceptos-nomina',
          permiso: 'NOMINA_VIEW'
        },
        {
          label: 'Cuentas por Concepto',
          route: '/nomina/concepto-cuentas-contables',
          permiso: 'NOMINA_VIEW'
        },
        {
          label: 'Parámetros (Vigencias)',
          route: '/nomina/variables-vigencia',
          permiso: 'NOMINA_VIEW'
        }
      ]
    },

    // =========================
    // 🏢 ENTIDADES
    // =========================
    {
      label: 'Entidades y Catálogos',
      children: [
        {
          label: 'EPS',
          route: '/nomina/eps',
          permiso: 'NOMINA_VIEW'
        },
        {
          label: 'AFP',
          route: '/nomina/afp',
          permiso: 'NOMINA_VIEW'
        },
        {
          label: 'ARL',
          route: '/nomina/arl',
          permiso: 'NOMINA_VIEW'
        },
        {
          label: 'Caja de Compensación',
          route: '/nomina/caja-compensacion',
          permiso: 'NOMINA_VIEW'
        },
        {
          label: 'Fondos de Cesantías',
          route: '/nomina/cesantias',
          permiso: 'NOMINA_VIEW'
        },
        {
          label: 'Cargos',
          route: '/nomina/cargos',
          permiso: 'NOMINA_VIEW'
        },
        {
          label: 'Secciones',
          route: '/nomina/secciones',
          permiso: 'NOMINA_VIEW'
        }
      ]
    },

    // =========================
    // 📊 INFORMES
    // =========================
    {
      label: 'Informes',
      children: [
        {
          label: 'Planta de personal',
          route: '/nomina/informes/planta-personal',
          permiso: 'NOMINA_INFORMES_VIEW'
        },
        {
          label: 'Novedades por empleado',
          route: '/nomina/informes/novedades-empleado',
          permiso: 'NOMINA_INFORMES_VIEW'
        },
        {
          label: 'Novedades por concepto',
          route: '/nomina/informes/novedades-concepto',
          permiso: 'NOMINA_INFORMES_VIEW'
        },
        {
          label: 'Consolidado por conceptos',
          route: '/nomina/informes/consolidado-conceptos',
          permiso: 'NOMINA_INFORMES_VIEW'
        }
      ]
    }

  ]
};
