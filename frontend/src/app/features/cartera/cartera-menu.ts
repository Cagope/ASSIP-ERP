export const carteraMenu = {
  title: 'Cartera',
  icon: 'cartera',
  items: [
    // =========================================================
    // OPERACIÓN
    // =========================================================
    {
      label: 'Operación',
      children: [
        // =====================================================
        // CONSULTA DE CRÉDITOS
        // =====================================================
        {
          label: 'Consulta de Créditos',
          route: '/cartera/consulta-creditos',
          permiso: 'CARTERA_VIEW'
        },
        // =====================================================
        // FÁBRICA DE CRÉDITOS
        // =====================================================
        {
          label: 'Fábrica de Créditos',
          children: [
            {
              label: 'Originación de Cartera',
              route: '/cartera/originacion',
              permiso: 'CARTERA_ORIGINACION_VIEW'
            },

            {
              label: 'Referencias Personales',
              route: '/cartera/originacion/referencias',
              permiso: 'CARTERA_ORIGINACION_VIEW'
            },

            {
              label: 'Aprobación de Cartera',
              route: '/cartera/originacion/aprobacion',
              permiso: 'CARTERA_ORIGINACION_APROBACION_VIEW'
            },

            {
              label: 'Formalización de Cartera',
              route: '/cartera/originacion/formalizacion',
              permiso: 'CARTERA_ORIGINACION_VIEW'
            },

            {
              label: 'Desembolso de Cartera',
              route: '/cartera/originacion/desembolso',
              permiso: 'CARTERA_ORIGINACION_VIEW'
            }
          ]
        },
        // =====================================================
        // PAGOS DE CARTERA
        // =====================================================
        {
          label: 'Pagos de Cartera',
          children: [
            {
              label: 'Pago de Cuotas',
              route: '/cartera/pago-cuotas',
              permiso: 'CARTERA_PAGO_CUOTAS_VIEW'
            },

            {
              label: 'Prórrogas',
              route: '/cartera/prorrogas',
              permiso: 'CARTERA_PAGO_CUOTAS_VIEW'
            },

            {
              label: 'Reversión de Pagos',
              route: '/cartera/reversion-pagos',
              permiso: 'CARTERA_PAGO_CUOTAS_REVERSION_VIEW'
            },

            {
              label: 'Reversión de Prórrogas',
              route: '/cartera/reversion-prorrogas',
              permiso: 'CARTERA_PAGO_CUOTAS_REVERSION_VIEW'
            }
          ]
        },
        // =====================================================
        // SEGUROS
        // =====================================================
        {
          label: 'Seguros',
          children: [
            {
              label: 'Administración',
              route: '/cartera/seguros/administracion',
              permiso: 'CARTERA_SEGUROS_ADMIN_VIEW'
            },

            {
              label: 'Causación Extraordinaria',
              route: '/cartera/seguros/causacion-extraordinaria',
              permiso: 'CARTERA_SEGUROS_ADMIN_VIEW'
            },

            {
              label: 'Pagos y Correcciones',
              route: '/cartera/seguros/pago-extraordinario',
              permiso: 'CARTERA_SEGUROS_ADMIN_VIEW'
            }
          ]
        },
        // =====================================================
        // COSTAS JUDICIALES
        // =====================================================
        {
          label: 'Costas Judiciales',
          children: [
            {
              label: 'Administración',
              route: '/cartera/costas-judiciales',
              permiso: 'CARTERA_COSTAS_JUDICIALES_VIEW'
            },

            {
              label: 'Pagos y Correcciones',
              route: '/cartera/costas-judiciales/pago-extraordinario',
              permiso: 'CARTERA_COSTAS_JUDICIALES_VIEW'
            }
          ]
        }
      ]
    },
    // =========================================================
    // PROCESOS
    // =========================================================
    {
      label: 'Procesos',
      children: [
        // =====================================================
        // CIERRE MENSUAL
        // =====================================================
        {
          label: 'Cierre Mensual',
          children: [
            {
              label: 'Consolidación del Cierre',
              route: '/cartera/cierre-mensual',
              permiso: 'CARTERA_CIERRE_VIEW'
            },

            {
              label: 'Cálculos',
              route: '/cartera/cierre-mensual/calculos',
              permiso: 'CARTERA_CIERRE_VIEW'
            },

            {
              label: 'Anexo 1',
              route: '/cartera/cierre-mensual/anexo1',
              permiso: 'CARTERA_CIERRE_VIEW'
            },

            {
              label: 'Anexo PE',
              route: '/cartera/cierre-mensual/anexo2',
              permiso: 'CARTERA_CIERRE_VIEW'
            }
          ]
        },
        // =====================================================
        // EVALUACIÓN DE CARTERA
        // =====================================================
        {
          label: 'Evaluación de Cartera',
          children: [
            {
              label: 'Evaluaciones de Cartera',
              route: '/cartera/evaluacion/evaluaciones',
              permiso: 'CARTERA_EVALUACION_VIEW'
            },

            {
              label: 'Resultados Central de Riesgos',
              route: '/cartera/evaluacion/central-riesgos/resultados',
              permiso: 'CARTERA_EVALUACION_VIEW'
            }
          ]
        }
      ]
    },

    // =========================================================
    // GESTIÓN DE COBRO
    // =========================================================
    {
      label: 'Gestión de Cobro',
      children: [
        {
          label: 'Llamadas',
          route: '/cartera/gestion-cobro/llamadas',
          permiso: 'CARTERA_GESTION_COBRO_VIEW'
        },
        {
          label: 'Carta primer aviso',
          route: '/cartera/gestion-cobro/primer-aviso',
          permiso: 'CARTERA_GESTION_COBRO_VIEW'
        },
        {
          label: 'Carta segundo aviso',
          route: '/cartera/gestion-cobro/segundo-aviso',
          permiso: 'CARTERA_GESTION_COBRO_VIEW'
        },
        {
          label: 'Carta tercer aviso',
          route: '/cartera/gestion-cobro/tercer-aviso',
          permiso: 'CARTERA_GESTION_COBRO_VIEW'
        },
        {
          label: 'Cobro Prejurídico',
          route: '/cartera/gestion-cobro/prejuridico',
          permiso: 'CARTERA_GESTION_COBRO_VIEW'
        },
        {
          label: 'Abogados',
          route: '/cartera/gestion-cobro/abogados',
          permiso: 'CARTERA_ABOGADOS_ADMIN',
          roles: ['ADMIN', 'JEFE_CARTERA']
        },
        {
          label: 'Informes',
          children: [
            {
              label: 'Gestiones de cobro entre fechas',
              route: '/cartera/gestion-cobro/informes/entre-fechas',
              permiso: 'CARTERA_GESTION_COBRO_INFORMES_VIEW'
            },
            {
              label: 'Historial de gestión de cobro',
              route: '/cartera/gestion-cobro/informes/historial',
              permiso: 'CARTERA_GESTION_COBRO_INFORMES_VIEW'
            },
            {
              label: 'Gestión de cobro por funcionario',
              route: '/cartera/gestion-cobro/informes/por-funcionario',
              permiso: 'CARTERA_GESTION_COBRO_INFORMES_VIEW'
            },
            {
              label: 'Resultados y seguimiento de llamadas',
              route: '/cartera/gestion-cobro/informes/resultados-llamadas',
              permiso: 'CARTERA_GESTION_COBRO_INFORMES_VIEW'
            },
            {
              label: 'Seguimiento a cartas de cobro',
              route: '/cartera/gestion-cobro/informes/seguimiento-cartas',
              permiso: 'CARTERA_GESTION_COBRO_INFORMES_VIEW'
            },
            {
              label: 'Cartera remitida a abogados',
              route: '/cartera/gestion-cobro/informes/cartera-abogados',
              permiso: 'CARTERA_GESTION_COBRO_INFORMES_VIEW'
            }
          ]
        },
        {
          label: 'Cobro Preventivo',
          children: [
            {
              label: 'Cuotas a Vencer',
              route: '/cartera/gestion-cobro/preventivo',
              permiso: 'CARTERA_GESTION_COBRO_VIEW'
            }
          ]
        }
      ]
    },

    // =========================================================
    // ANÁLISIS DE CARTERA
    // =========================================================
    {
      label: 'Análisis de Cartera',
      children: [
        {
          label: 'Dashboard de Cartera',
          route: '/cartera/analisis/dashboard-cartera',
          permiso: 'CARTERA_DASHBOARD_VIEW'
        },

        {
          label: 'Vector de Comportamiento',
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
            }
          ]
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
        }
      ]
    },
    // =========================================================
    // INFORMES
    // =========================================================
    {
      label: 'Informes',
      children: [
        {
          label: 'Cartera General',
          route: '/cartera/informes/general',
          permiso: 'CARTERA_INFORMES_GENERALES_VIEW'
        },

        {
          label: 'Cartera por Edades de Mora',
          route: '/cartera/informes/edades-mora',
          permiso: 'CARTERA_INFORMES_GENERALES_VIEW'
        },

        {
          label: 'Colocación de Cartera',
          route: '/cartera/informes/colocacion',
          permiso: 'CARTERA_INFORMES_GENERALES_VIEW'
        },

        {
          label: 'Recuperación de Cartera',
          route: '/cartera/informes/recuperacion',
          permiso: 'CARTERA_INFORMES_GENERALES_VIEW'
        },

        {
          label: 'Créditos Cancelados',
          route: '/cartera/informes/cancelados',
          permiso: 'CARTERA_INFORMES_GENERALES_VIEW'
        },

        {
          label: 'Vencimientos de Cuotas',
          route: '/cartera/informes/vencimientos',
          permiso: 'CARTERA_INFORMES_GENERALES_VIEW'
        },

        {
          label: 'Cartera por Líneas de Crédito',
          route: '/cartera/informes/lineas',
          permiso: 'CARTERA_INFORMES_GENERALES_VIEW'
        },

        {
          label: 'Cartera por Garantías',
          route: '/cartera/informes/garantias',
          permiso: 'CARTERA_INFORMES_GENERALES_VIEW'
        },

        {
          label: 'Cartera por Zonas y Subzonas',
          route: '/cartera/informes/zonas',
          permiso: 'CARTERA_INFORMES_GENERALES_VIEW'
        },

        {
          label: 'Prórrogas de Cartera',
          route: '/cartera/informes/prorrogas',
          permiso: 'CARTERA_INFORMES_GENERALES_VIEW'
        },

        {
          label: 'Seguros',
          children: [
            {
              label: 'Seguros de Cartera',
              route: '/cartera/informes/seguros',
              permiso: 'CARTERA_INFORMES_GENERALES_VIEW'
            },

            {
              label: 'Causación de Seguros',
              route: '/cartera/informes/causacion-seguros',
              permiso: 'CARTERA_INFORMES_GENERALES_VIEW'
            },

            {
              label: 'Movimientos de Seguros',
              route: '/cartera/informes/movimientos-seguros',
              permiso: 'CARTERA_INFORMES_GENERALES_VIEW'
            }
          ]
        },

        {
          label: 'Costas Judiciales',
          children: [
            {
              label: 'Costas Judiciales',
              route: '/cartera/informes/costas-judiciales',
              permiso: 'CARTERA_INFORMES_GENERALES_VIEW'
            },

            {
              label: 'Movimientos de Costas Judiciales',
              route: '/cartera/informes/movimientos-costas-judiciales',
              permiso: 'CARTERA_INFORMES_GENERALES_VIEW'
            }
          ]
        },

        {
          label: 'Alivios',
          children: [
            {
              label: 'Alivios de Cartera',
              route: '/cartera/informes/alivios-cartera',
              permiso: 'CARTERA_INFORMES_GENERALES_VIEW'
            },

            {
              label: 'Movimientos de Alivios',
              route: '/cartera/informes/movimientos-alivios',
              permiso: 'CARTERA_INFORMES_GENERALES_VIEW'
            }
          ]
        },

        {
          label: 'Intereses Causados',
          children: [
            {
              label: 'Intereses Causados de Cartera',
              route: '/cartera/informes/intereses-causados',
              permiso: 'CARTERA_INFORMES_GENERALES_VIEW'
            },

            {
              label: 'Causación de Intereses',
              route: '/cartera/informes/causacion-intereses',
              permiso: 'CARTERA_INFORMES_GENERALES_VIEW'
            },

            {
              label: 'Movimientos de Intereses Causados',
              route: '/cartera/informes/movimientos-intereses-causados',
              permiso: 'CARTERA_INFORMES_GENERALES_VIEW'
            }
          ]
        },

        {
          label: 'Obligaciones como Codeudor',
          route: '/cartera/informes/obligaciones-codeudor',
          permiso: 'CARTERA_INFORMES_GENERALES_VIEW'
        },

        {
          label: 'Créditos en cobro jurídico',
          route: '/cartera/informes/cobro-juridico',
          permiso: 'CARTERA_INFORMES_GENERALES_VIEW'
        },

        {
          label: 'Reversiones de Pagos',
          route: '/cartera/informes/reversiones-pagos',
          permiso: 'CARTERA_INFORMES_ESPECIALES_VIEW'
        }
      ]
    }
  ]
};
