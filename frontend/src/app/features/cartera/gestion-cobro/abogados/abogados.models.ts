export interface AbogadoPersona {
  idDatosPersonal: number;
  documento: string;
  nombre: string;
}

export interface Abogado extends AbogadoPersona {
  idAbogado: number;
  tarjetaProfesional: string | null;
  firma: string | null;
  observaciones: string | null;
  activo: boolean;
}

export interface AbogadoRequest {
  idDatosPersonal: number | null;
  tarjetaProfesional: string;
  observaciones: string;
  activo: boolean;
}
