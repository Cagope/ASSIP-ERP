/** Contratos del backend UIAF Transacciones. */
export interface TransaccionesUiafFiltros {
  anio: number;
  mes: number;
  idAgencia?: number | null;
}

export interface TransaccionUiaf {
  consecutivo: number;
  fecha: string;
  moneda: string;
  oficina: string;
  producto: string;
  tipoTransaccion: string;
  valor: number;
  medioPago: string;
  cuenta: string;
  documento: string;
  digitoVerificacion: string;
  tipoIdentificacion: string;
  apellidos: string;
  nombres: string;
  razonSocial: string;
  municipio: string;
  actividadEconomica: string;
  ingresos: number | null;
  tipoInforme: string;
  caja: string;
  documentoSoporte: string;
  tipoMovimiento: string;
  idAgencia: number;
  idDatosPersonal: number;
  moduloOrigen: string;
  procesoOrigen: string;
  referenciaOperacion: string;
}
