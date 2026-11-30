export interface TitularCdat {
  agencia: string;
  idDatosPersonal: number;
  documento: string;
  nombreCompleto: string;
  fechaActualizacion: string | null;
  diasDesactualizado: number | null;
  saldoCdat: number;
  cantidadCdats: number;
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

export interface AgenciaCdat { id: number; codigo: string; nombre: string; }
