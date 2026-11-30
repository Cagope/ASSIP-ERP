export interface AsociadoCartera {
  idDatosPersonal: number;
  documento: string;
  nombreCompleto: string;
  fechaActualizacion: string | null;
  diasDesactualizado: number | null;
  saldoCartera: number;
  cantidadCreditos: number;
  estado: string;
  telefono: string;
  celularUno: string;
  celularDos: string;
  correoPersonal: string;
  nombreZona: string;
  nombreSubZona: string;
  recibeLlamadas: boolean;
  recibeMsm: boolean;
  recibeEmails: boolean;
  recibeCartas: boolean;
  recibeRedesSociales: boolean;
}
