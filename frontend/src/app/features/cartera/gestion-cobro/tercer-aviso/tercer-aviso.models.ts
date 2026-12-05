export interface Agencia {
  id_agencia: number;
  codigo_agencia: string;
  nombre_agencia: string;
}

export interface Destinatario {
  id_datos_personal: number;
  gestionado_hoy: boolean;
  documento: string;
  asociado: string;
  direccion: string | null;
  nombre_ciudad: string | null;
  nombre_zona: string | null;
  nombre_sub_zona: string | null;
  telefono: string | null;
  celular_uno: string | null;
  celular_dos: string | null;
}

export interface Credito extends Destinatario {
  id_cartera_credito: number;
  codigo_agencia: string;
  codigo_linea_credito: string;
  nombre_linea_credito: string;
  pagare: string;
  dias_mora: number;
  saldo_actual: number;
  capital_vencido: number | null;
  interes_corriente_estimado: number | null;
  subtotal_estimado: number | null;
  alerta_calculo: string | null;
  ultimo_tercer_aviso: string | null;
  codeudores: Destinatario[];
}

export interface TercerAvisoResponse {
  corte: string;
  detalle: Credito[];
}
