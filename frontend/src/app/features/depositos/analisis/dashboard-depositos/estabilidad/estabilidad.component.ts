import { CommonModule } from '@angular/common';
import { Component, inject, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { SessionService } from '../../../../../core/auth/session.service';
import { EstabilidadApi, EstabilidadFiltros, EstabilidadRespuesta, Serie } from './estabilidad.api';

@Component({
  selector: 'app-estabilidad',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './estabilidad.component.html',
  styleUrl: './estabilidad.component.scss',
  changeDetection: ChangeDetectionStrategy.Eager
})
export class EstabilidadComponent {
  private readonly api = inject(EstabilidadApi);
  readonly agencias = inject(SessionService).getAgencias().filter(a => a.idAgencia !== null);
  readonly hoy = new Intl.DateTimeFormat('sv-SE', { timeZone: 'America/Bogota' }).format(new Date());
  readonly meses = Array.from({ length: 36 }, (_, i) => i + 1);
  private readonly formato = new Intl.NumberFormat('es-CO', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  });
  filtros: EstabilidadFiltros = { idAgencia: 0, fechaCorte: this.hoy, meses: 6, codigoForma: 'TODAS' };
  formas: { codigo: string; nombre: string }[] = [];
  datos: EstabilidadRespuesta | null = null;
  aplicado: EstabilidadFiltros | null = null;
  seleccion = 'CAPTACIONES';
  ocupado = false;
  error = '';

  get valido(): boolean {
    return !!this.filtros.fechaCorte && this.filtros.fechaCorte <= this.hoy &&
      Number.isInteger(this.filtros.meses) && this.filtros.meses >= 1 && this.filtros.meses <= 36;
  }

  get serie(): Serie | undefined {
    return this.datos?.grupos.find(s => s.codigo === this.seleccion) ?? this.datos?.grupos[0];
  }

  invalidar(): void {
    this.datos = null;
    this.aplicado = null;
    this.error = '';
  }

  async consultar(): Promise<void> {
    if (this.ocupado || !this.valido) return;
    this.invalidar();
    this.ocupado = true;
    const filtros = { ...this.filtros };
    try {
      const datos = await firstValueFrom(this.api.consultar(filtros));
      // El catálogo se obtiene de la respuesta autorizada, sin permisos adicionales.
      if (filtros.codigoForma === 'TODAS') {
        this.formas = datos.formas.map(({ codigo, nombre }) => ({ codigo, nombre }));
      }
      this.datos = datos;
      this.aplicado = filtros;
      this.seleccion = datos.grupos.find(s => s.codigo === 'CAPTACIONES')?.codigo ?? datos.grupos[0]?.codigo ?? '';
    } catch (e) {
      this.error = await this.mensaje(e);
    } finally {
      this.ocupado = false;
    }
  }

  async exportar(): Promise<void> {
    if (!this.aplicado || !this.datos || this.ocupado) return;
    this.ocupado = true;
    this.error = '';
    try {
      const blob = await firstValueFrom(this.api.excel(this.aplicado));
      const url = URL.createObjectURL(blob);
      const enlace = document.createElement('a');
      enlace.href = url;
      enlace.download = `estabilidad_${this.datos.fechaFinal}.xlsx`;
      enlace.click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch (e) {
      this.error = await this.mensaje(e);
    } finally {
      this.ocupado = false;
    }
  }

  numero(v: number | null): string {
    return v === null ? '—' : this.formato.format(v);
  }

  dinero(v: number | null): string {
    return v === null ? '—' : '$ ' + this.numero(v);
  }

  porcentaje(v: number | null): string {
    return v === null ? '—' : this.numero(v) + ' %';
  }

  x(i: number, n: number): number {
    return 90 + i * 640 / Math.max(1, n - 1);
  }

  escala(s: Serie, diario = false): number[] {
    const valores = (diario ? s.diario : s.mensual).map(p => p.saldo);
    valores.push(s.promedio);
    const min = Math.min(...valores);
    const max = Math.max(...valores);
    const margen = max === min ? Math.max(1, Math.abs(max) * 0.01) : 0;
    return Array.from({ length: 5 }, (_, i) => min - margen + i * (max - min + 2 * margen) / 4);
  }

  y(s: Serie, valor: number, diario = false): number {
    const escala = this.escala(s, diario);
    return 180 - (valor - escala[0]) * 150 / (escala[4] - escala[0]);
  }

  linea(s: Serie, diario = false): string {
    const puntos = diario ? s.diario : s.mensual;
    return puntos.map((p, i) => `${this.x(i, puntos.length)},${this.y(s, p.saldo, diario)}`).join(' ');
  }

  escalaMovimientos(s: Serie): number {
    return Math.max(1, ...s.mensual.map(m => Math.max(Math.abs(m.entradas), Math.abs(m.salidas))));
  }

  altura(s: Serie, valor: number): number {
    return Math.abs(valor) * 100 / this.escalaMovimientos(s);
  }

  maxVariacion(s: Serie): number {
    return Math.max(0.01, ...s.mensual.slice(1).map(m => Math.abs(m.variacionPorcentaje ?? 0)));
  }

  ancho(v: number | null, max: number): number {
    return Math.max(0, Math.min(100, (v ?? 0) * 100 / Math.max(0.0001, max)));
  }

  maxVolatilidad(formas: Serie[]): number {
    return Math.max(0.01, ...formas.map(f => f.volatilidad ?? 0));
  }

  colorForma(f: Serie): string {
    const nombre = f.nombre.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toUpperCase();
    const colores: [string, string][] = [
      ['APORTES', '#1e6095'],
      ['ORDINARIO', '#26966f'],
      ['ESCOLAR', '#e58b25'],
      ['ORDEN DE PAGO', '#d6b400'],
      ['PAGA DIARIO', '#8649b5'],
      ['TARJETA', '#cf4545'],
      ['PROYECTAMOS', '#64748b']
    ];
    const color = colores.find(([clave]) => nombre.includes(clave));
    if (color) return color[1];
    const extras = ['#0891b2', '#be3985', '#925b36'];
    const indice = Array.from(f.codigo).reduce((total, c) => total + c.charCodeAt(0), 0);
    return extras[indice % extras.length];
  }

  private async mensaje(e: unknown): Promise<string> {
    const fallo = e as { error?: any; message?: string };
    let detalle = fallo.error;
    if (detalle instanceof Blob) {
      try {
        detalle = JSON.parse(await detalle.text());
      } catch {
        detalle = null;
      }
    }
    return detalle?.message || detalle?.detail || fallo.message || 'No fue posible completar la operación.';
  }
}
