/** Contratos del backend Productos UIAF. */
export interface ProductosUiafFiltros {
  anio: number;
  mes: number;
}

export interface ProductoUiaf {
  csc: number;
  producto: string;
  tipoProducto: string;
  fechaApertura: string | null;
  municipio: string | null;
  estado: string;
  valorEntradas: number;
  valorSalidas: number;
  valorSaldo: number;
  documento: string | null;
  nombre: string | null;
  modulo: string;
}
