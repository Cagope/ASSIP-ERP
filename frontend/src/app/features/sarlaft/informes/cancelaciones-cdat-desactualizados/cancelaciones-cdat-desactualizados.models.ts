export interface FiltrosCancelacionesCdat {
  fechaInicial: string;
  fechaFinal: string;
  idAgencia: number;
}

export interface CancelacionCdatDesactualizada {
  idDatosPersonal: number;
  codigoAgencia: string;
  documento: string;
  nombreCompleto: string;
  codigoCdat: string;
  fechaApertura: string;
  fechaCancelacion: string;
  modalidadCdat: string;
  capitalOriginal: number;
  fechaActualizacion: string;
  diasDesactualizado: number;
}
