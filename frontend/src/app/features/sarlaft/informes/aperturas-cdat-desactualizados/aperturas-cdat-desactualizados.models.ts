export interface FiltrosAperturasCdat {
  fechaInicial: string;
  fechaFinal: string;
  idAgencia: number;
}

export interface AperturaCdatDesactualizada {
  idDatosPersonal: number;
  codigoAgencia: string;
  documento: string;
  nombreCompleto: string;
  codigoCdat: string;
  fechaApertura: string;
  modalidadCdat: string;
  valorApertura: number;
  fechaActualizacion: string;
  diasDesactualizado: number;
}
