export interface AgenciaFondoLiquidez {
  id_agencia: number;
  codigo_agencia: string;
  nombre_agencia: string;
}

export interface FondoLiquidezRequest {
  idAgencia: number | null;
  fechaCorte: string;
  grupo: string;
  modalidad: 'RESUMIDO' | 'DETALLADO';
}

export interface FilaFondoLiquidez {
  codigo_cuenta: string;
  nombre_cuenta: string;
  grupo: string;
  saldo: number | null;
  codigo_agencia?: string;
  estado?: string;
  id_agencia?: number;
  id_catalogo_cuenta?: number;
  nombre_agencia?: string;
  codigo_banco_contable?: string;
  nombre_banco?: string;
}

export interface FondoLiquidezResponse {
  fechaCorte: string;
  grupo: string;
  modalidad: 'RESUMIDO' | 'DETALLADO';
  estado: string;
  total: number;
  agencias: AgenciaFondoLiquidez[];
  cuentas: FilaFondoLiquidez[];
  filas: FilaFondoLiquidez[];
  alertas: string[];
  fechaComparativa: string;
  cuentasComparativas: FilaFondoLiquidez[];
  historico: { corte: string; id_agencia: number; saldo: number | null; estado: string }[];
}

export interface AuxiliarFondoLiquidez {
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
