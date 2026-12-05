export interface AgenciaDisponibilidad {
  id_agencia: number;
  codigo_agencia: string;
  nombre_agencia: string;
}

export interface DisponibilidadRequest {
  idAgencia: number | null;
  fechaCorte: string;
  grupo: string;
  modalidad: 'RESUMIDO' | 'DETALLADO';
}

export interface FilaDisponibilidad {
  codigo_cuenta: string;
  nombre_cuenta: string;
  grupo: string;
  saldo: number;
  codigo_agencia?: string;
  estado?: string;
  id_agencia?: number;
  id_catalogo_cuenta?: number;
  nombre_agencia?: string;
  codigo_banco_contable?: string;
  nombre_banco?: string;
}

export interface DisponibilidadResponse {
  fechaCorte: string;
  grupo: string;
  modalidad: 'RESUMIDO' | 'DETALLADO';
  estado: string;
  total: number;
  agencias: AgenciaDisponibilidad[];
  cuentas: FilaDisponibilidad[];
  filas: FilaDisponibilidad[];
  alertas: string[];
  fechaComparativa: string;
  cuentasComparativas: FilaDisponibilidad[];
}

export interface AuxiliarDisponibilidad {
  codigo_cuenta: string;
  nombre_cuenta: string;
  codigo_agencia: string;
  nombre_agencia: string;
  fecha_cierre: string;
  fecha_inicial: string;
  fecha_corte: string;
  saldo_inicial: number;
  total_debitos: number;
  total_creditos: number;
  saldo_final: number;
  saldo_informe: number | null;
  diferencia: number | null;
  movimientos: {
    fecha_auxiliar: string;
    tipo_comprobante: string;
    numero_comprobante: string;
    detalle_movimiento: string;
    valor_debito: number;
    valor_credito: number;
    saldo_acumulado: number;
  }[];
}
