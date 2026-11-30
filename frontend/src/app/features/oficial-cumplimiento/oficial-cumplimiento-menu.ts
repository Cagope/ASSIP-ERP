/** Módulo independiente del SARLAFT de Riesgos. */
export const oficialCumplimientoMenu = {
  title: 'Oficial de Cumplimiento',
  items: [
    {
      label: 'INFORMES PARA UIAF',
      children: [
        {
          label: 'Productos',
          route: '/oficial-cumplimiento/uiaf/productos',
          permiso: 'UIAF_PRODUCTOS_VIEW'
        },
        {
          label: 'Transacciones',
          route: '/oficial-cumplimiento/uiaf/transacciones',
          permiso: 'UIAF_TRANSACCIONES_VIEW'
        }
      ]
    }
  ]
};
