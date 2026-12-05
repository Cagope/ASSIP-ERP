export interface Agencia {
  id_agencia: number;
  codigo_agencia: string;
  nombre_agencia: string;
}

export interface Contacto {
  id_datos_personal: number;
  documento: string;
  asociado: string;
  telefono: string | null;
  celular_uno: string | null;
  celular_dos: string | null;
}

export interface Credito extends Contacto {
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
  ultima_llamada: string | null;
  ultima_observacion: string | null;
  codeudores: Contacto[];
}

export interface LlamadasResponse {
  corte: string;
  detalle: Credito[];
}

export interface ResultadoGestion {
  id_resultado_gestion_cobro: number;
  descripcion: string;
  contacto_efectivo: boolean;
  requiere_compromiso: boolean;
  requiere_proximo_contacto: boolean;
}

export interface GestionLlamada {
  credito: number;
  persona: number;
  resultado: number;
  nombre: string;
  telefono: string;
  observaciones: string;
  proximoContacto: string | null;
  fechaCompromiso: string | null;
  valorCompromiso: number | null;
}

export interface HistorialGestion {
  fecha_gestion: string;
  hora_gestion: string | null;
  tipo_deudor: string;
  tipo_gestion: string;
  persona: string | null;
  telefono_contactado: string | null;
  resultado: string | null;
  comentario_1: string | null;
  comentario_2: string | null;
  fecha_proximo_contacto: string | null;
  fecha_compromiso: string | null;
  valor_compromiso: number | null;
  cumplido: boolean | null;
  fecha_cumplimiento: string | null;
  observaciones_compromiso: string | null;
  funcionario: string | null;
}
