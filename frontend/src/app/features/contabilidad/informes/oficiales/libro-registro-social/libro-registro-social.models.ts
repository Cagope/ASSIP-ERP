export interface Agencia { id: number; codigo: string; nombre: string; }
export interface Periodo { ano: number; fechaCorte: string; }
export type Formato = 'PRUEBA' | 'OFICIAL';
export interface Filtro { agencia: number; ano: number; formato: Formato; }
export interface Detalle {
  idCuenta: number; agencia: string; codigo: string; documento: string;
  nombre: string; domicilio: string; fechaIngreso: string | null;
  fechaRetiro: string | null; saldo: number;
}
export interface Resultado {
  ano: number; codigoAgencia: string; nombreAgencia: string; detalle: Detalle[];
  resumen: { registros: number; conSaldo: number; sinSaldo: number; saldoTotal: number };
}
