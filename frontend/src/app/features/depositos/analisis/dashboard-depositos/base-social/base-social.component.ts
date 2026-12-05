import { CommonModule } from '@angular/common';
import { Component, inject, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { SessionService } from '../../../../../core/auth/session.service';
import { BaseSocialApi, BaseSocialFiltros, BaseSocialRespuesta, Punto } from './base-social.api';

type Campo = 'asociados' | 'saldoAportes' | 'aportePromedio';

@Component({
  selector: 'app-base-social',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './base-social.component.html',
  styleUrl: './base-social.component.scss',
  changeDetection: ChangeDetectionStrategy.Eager
})
export class BaseSocialComponent {
  private readonly api = inject(BaseSocialApi);
  readonly agencias = inject(SessionService).getAgencias().filter(a => a.idAgencia !== null);
  readonly hoy = new Intl.DateTimeFormat('sv-SE', { timeZone: 'America/Bogota' }).format(new Date());
  readonly anoActual = Number(this.hoy.slice(0, 4));
  readonly mesActual = Number(this.hoy.slice(5, 7));
  readonly meses = ['Enero', 'Febrero', 'Marzo', 'Abril', 'Mayo', 'Junio', 'Julio', 'Agosto', 'Septiembre', 'Octubre', 'Noviembre', 'Diciembre'];
  readonly graficas: { campo: Campo; titulo: string }[] = [
    { campo: 'asociados', titulo: 'Evolución de asociados' },
    { campo: 'saldoAportes', titulo: 'Evolución del saldo de aportes' },
    { campo: 'aportePromedio', titulo: 'Evolución del aporte promedio' }
  ];
  filtros: BaseSocialFiltros = { idAgencia: 0, modalidad: 'MENSUAL', ano: this.anoActual, mes: this.mesActual };
  aplicado: BaseSocialFiltros | null = null;
  datos: BaseSocialRespuesta | null = null;
  ocupado = false;
  error = '';

  get valido(): boolean {
    return Number.isInteger(this.filtros.ano) && this.filtros.ano >= 1900 &&
      this.filtros.ano <= this.anoActual && (this.filtros.modalidad === 'ANUAL' ||
      (this.filtros.mes >= 1 && this.filtros.mes <= (this.filtros.ano === this.anoActual ? this.mesActual : 12)));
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
      this.datos = await firstValueFrom(this.api.consultar(filtros));
      this.aplicado = filtros;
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
      enlace.download = `base_social_${this.datos.fechaFinal}.xlsx`;
      enlace.click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch (e) {
      this.error = await this.mensaje(e);
    } finally {
      this.ocupado = false;
    }
  }

  x(i: number): number {
    return 112 + i * 628 / Math.max(1, (this.datos?.evolucion.length ?? 1) - 1);
  }

  // Escala compartida por las etiquetas y los puntos de cada gráfica.
  escala(campo: Campo): { min: number; max: number; paso: number } {
    const valores = (this.datos?.evolucion ?? []).map(p => Number(p[campo]));
    const min = valores.length ? Math.min(...valores) : 0;
    const max = valores.length ? Math.max(...valores) : 0;
    const unidad = campo === 'saldoAportes' ? 1000000 : 1;
    const bruto = Math.max(unidad, (max - min) / 3);
    const potencia = 10 ** Math.floor(Math.log10(bruto));
    const paso = ([1, 2, 5, 10].find(n => n * potencia >= bruto) ?? 10) * potencia;
    const inferior = max === min
      ? Math.floor(min / paso) * paso - 2 * paso
      : Math.floor(min / paso) * paso;
    return { min: inferior, max: inferior + 4 * paso, paso };
  }

  etiquetaEje(campo: Campo, nivel: number): string {
    const escala = this.escala(campo);
    const divisor = campo === 'saldoAportes' ? 1000000 : 1;
    return this.formatear((escala.max - nivel * escala.paso) / divisor, 0);
  }

  formatear(valor: number, decimales: number): string {
    return new Intl.NumberFormat('es-CO', {
      minimumFractionDigits: decimales,
      maximumFractionDigits: decimales
    }).format(valor);
  }

  y(p: Punto, campo: Campo): number {
    const { min, max } = this.escala(campo);
    return 190 - (Number(p[campo]) - min) * 160 / (max - min);
  }

  get hayMovimientos(): boolean {
    return (this.datos?.evolucion ?? []).slice(1).some(
      p => p.ingresos > 0 || p.reingresos > 0 || p.salidas > 0
    );
  }

  linea(campo: Campo): string {
    return (this.datos?.evolucion ?? []).map((p, i) => `${this.x(i)},${this.y(p, campo)}`).join(' ');
  }

  altura(valor: number): number {
    const max = Math.max(1, ...(this.datos?.evolucion ?? []).map(p => Math.max(p.ingresos, p.reingresos, p.salidas)));
    return valor * 145 / max;
  }

  intervaloEtiquetas(total: number): number {
    return Math.max(1, Math.ceil(total / 6));
  }

  etiqueta(fecha: string): string {
    return this.aplicado?.modalidad === 'ANUAL' ? fecha.slice(0, 7) : fecha.slice(5);
  }

  // Variación de asociados entre puntos consecutivos de la serie.
  get variaciones() {
    const puntos = this.datos?.evolucion ?? [];
    return puntos.slice(1).map((p, i) => ({
      fecha: p.fecha,
      valor: p.asociados - puntos[i].asociados
    }));
  }

  get escalaVariacion(): number {
    return Math.max(1, ...this.variaciones.map(p => Math.abs(p.valor)));
  }

  // Participación de cada movimiento en el total del período consultado.
  get composicion() {
    const d = this.datos;
    if (!d) return [];
    const filas = [
      { nombre: 'Ingresos', valor: d.ingresos, color: '#26966f' },
      { nombre: 'Reingresos', valor: d.reingresos, color: '#1e6095' },
      { nombre: 'Salidas', valor: d.salidas, color: '#cf4545' }
    ];
    const total = filas.reduce((sum, p) => sum + p.valor, 0);
    let offset = 0;
    return filas.map(p => {
      const porcentaje = total > 0 ? p.valor * 100 / total : 0;
      const fila = { ...p, porcentaje, offset };
      offset += porcentaje;
      return fila;
    });
  }

  private async mensaje(e: unknown): Promise<string> {
    const fallo = e as { error?: any; message?: string };
    let detalle = fallo.error;
    if (detalle instanceof Blob) {
      try { detalle = JSON.parse(await detalle.text()); } catch { detalle = null; }
    }
    return detalle?.message || detalle?.detail || fallo.message || 'No fue posible completar la operación.';
  }
}
