
 // Reglas de consulta separadas de informes.
export const sarlaftMenu = {
  title: 'Sarlaft',
  items: [
    {
      label: 'Regla 002 — Documento vs Edad',
      route: '/sarlaft/regla-002',
      permiso: 'SARLAFT_REGLAS_VIEW'
    },
    {
      label: 'Regla 003 — Forma 03 Prohibida',
      route: '/sarlaft/regla-003',
      permiso: 'SARLAFT_REGLAS_VIEW'
    },
    {
      label: 'ACTUALIZACIÓN DE DATOS',
      children: [
        {
          label: 'Asociados desactualizados en depósitos',
          route: '/sarlaft/actualizacion',
          permiso: 'SARLAFT_INFORMES_VIEW'
        },
        {
          label: 'Asociados desactualizados en cartera',
          route: '/sarlaft/informes/asociados-desactualizados-cartera',
          permiso: 'SARLAFT_INFORMES_VIEW'
        },
        {
          label: 'Pagos de cartera con datos desactualizados',
          route: '/sarlaft/informes/pagos-cartera-desactualizados',
          permiso: 'SARLAFT_INFORMES_VIEW'
        },
        {
          label: 'Titulares desactualizados con CDAT vigentes',
          route: '/sarlaft/informes/titulares-desactualizados-cdat',
          permiso: 'SARLAFT_INFORMES_VIEW'
        },
        {
          label: 'Aperturas de CDAT con datos desactualizados',
          route: '/sarlaft/informes/aperturas-cdat-desactualizados',
          permiso: 'SARLAFT_INFORMES_VIEW'
        },
        {
          label: 'Cancelaciones de CDAT con datos desactualizados',
          route: '/sarlaft/informes/cancelaciones-cdat-desactualizados',
          permiso: 'SARLAFT_INFORMES_VIEW'
        },
        {
          label: 'Fechas de actualización de asociados al cierre mensual',
          route: '/sarlaft/informes/fechas-actualizacion-asociados',
          permiso: 'SARLAFT_INFORMES_VIEW'
        }
      ]
    },
    {
      label: 'Datos Demográficos de Asociados',
      route: '/sarlaft/demograficos',
      permiso: 'SARLAFT_INFORMES_VIEW'
    },
    {
      label: 'Movimientos Inusuales',
      route: '/sarlaft/movimientos-inusuales',
      permiso: 'SARLAFT_INFORMES_VIEW'
    },

    {
      label: 'ANÁLISIS',
      children: [
        {
          label: 'Informe para consulta masiva',
          route: '/sarlaft/informes/consulta-masiva',
          permiso: 'SARLAFT_INFORMES_VIEW'
        }
      ]
    },

    // INFORMES ASESORES
    {
      label: 'INFORMES ASESORES',
      children: [
        {
          label: 'Datos asociados',
          route: '/sarlaft/asesores/datos-asociados',
          permiso: 'SARLAFT_INFORMES_VIEW'
        },
        {
          label: 'Movimientos',
          route: '/sarlaft/asesores/movimientos',
          permiso: 'SARLAFT_INFORMES_VIEW'
        },
        {
          label: 'Movimientos Nuevo Asesor',
          route: '/sarlaft/asesores/movimientos-nuevo-asesor',
          permiso: 'SARLAFT_INFORMES_VIEW'
        }
      ]
    }
  ]
};
