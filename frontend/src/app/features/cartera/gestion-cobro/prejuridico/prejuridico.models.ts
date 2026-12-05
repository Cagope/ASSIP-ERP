export interface Agencia { id_agencia: number; codigo_agencia: string; nombre_agencia: string; }
export interface Abogado { id_abogado: number; nombre: string; firma: string | null; }
export interface Persona {
  id_datos_personal: number;
  documento: string;
  asociado: string;
  gestionado_hoy: boolean;
  direccion?: string;
  nombre_ciudad?: string;
}
export interface Credito extends Persona {
  id_cartera_credito: number;
  codigo_agencia: string;
  codigo_linea_credito: string;
  nombre_linea_credito: string;
  pagare: string;
  dias_mora: number;
  saldo_actual: number;
  capital_vencido: number | null;
  interes_corriente_estimado: number | null;
  interes_moratorio_estimado: number | null;
  total_vencido: number | null;
  total_obligacion: number | null;
  aportes: number;
  ahorros: number;
  alerta_calculo: string | null;
  codeudores: Persona[];
}
export interface Seleccion { credito: number; persona: number; pagare: string; }
export interface Solicitud {
  idAgencia: number;
  actuacion: string;
  corte: string;
  plazo: string | null;
  idAbogado: number;
  seleccion: Seleccion[];
}
export interface Archivo { nombre: string; tipoContenido: string; contenido: string; }
export interface Resultado { creditos: number; cantidad: number; archivos: Archivo[]; }
