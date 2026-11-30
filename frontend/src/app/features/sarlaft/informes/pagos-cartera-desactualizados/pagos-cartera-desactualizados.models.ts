export interface FiltrosPagosCartera {
  fechaInicial: string;
  fechaFinal: string;
  idAgencia: number;
}

export interface PagoCarteraDesactualizado {
  idExtractoCartera: number;
  codigoAgencia: string;
  documento: string;
  nombreCompleto: string;
  nombreLineaCredito: string;
  pagare: string;
  fechaPago: string;
  tipoComprobante: string;
  numeroComprobante: string;
  formaPago: string;
  valorPago: number;
  fechaActualizacion: string;
  diasDesactualizado: number;
}
