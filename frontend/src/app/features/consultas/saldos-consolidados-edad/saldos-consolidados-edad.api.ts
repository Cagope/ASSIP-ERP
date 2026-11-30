import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../environments/environment';

export interface Filtro { anio: number; mes: number; idAgencia: number; }
export interface Agencia { idAgencia: number; codigoAgencia: string; nombreAgencia: string; }
export interface Saldos { aportes: number; demasAhorros: number; cdats: number; cartera: number; saldosPorForma: Record<string, number>; }
export interface Detalle extends Saldos { documento: string; nombreCompleto: string; tipoPersona: string; genero: string; idAgencia: number; codigoAgencia: string; nombreAgencia: string; municipio: string; direccion: string; telefono: string; celular: string; correo: string; fechaNacimiento: string | null; edad: number | null; }
export interface Respuesta { fechaCorte: string; agencias: string; resumen: Saldos & { asociados: number }; detalle: Detalle[]; formas: { codigo: string; nombre: string }[]; }

@Injectable({ providedIn: 'root' })
export class SaldosConsolidadosEdadApi {
  private readonly url = `${environment.apiUrl}/consultas/saldos-consolidados-edad`;
  constructor(private readonly http: HttpClient) {}
  agencias() { return this.http.get<Agencia[]>(`${this.url}/agencias`); }
  consultar(filtro: Filtro) { return this.http.post<Respuesta>(`${this.url}/consultar`, filtro); }
  exportar(filtro: Filtro) { return this.http.post<Respuesta>(`${this.url}/exportar`, filtro); }
}
