import { CommonModule } from '@angular/common';
import { Component, inject, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { SessionService } from '../../../../../core/auth/session.service';
import { CdatGeneralApi, Filtros, Respuesta, Grupo, Punto } from './general.api';

@Component({
  selector: 'app-cdat-general',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './general.component.html',
  styleUrls: ['./general.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class CdatGeneralComponent {
  private readonly api = inject(CdatGeneralApi);
  readonly agencias = inject(SessionService).getAgencias().filter(a => a.idAgencia !== null);
  readonly hoy = new Intl.DateTimeFormat('sv-SE', { timeZone: 'America/Bogota' }).format(new Date());
  readonly meses = Array.from({ length: 36 }, (_, i) => i + 1);
  filtros: Filtros = { idAgencia: 0, fechaCorte: this.hoy, meses: 12 };
  datos: Respuesta | null = null;
  aplicado: Filtros | null = null;
  ocupado = false;
  error = '';

  get valido(): boolean {
    return !!this.filtros.fechaCorte && this.filtros.fechaCorte <= this.hoy;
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
    if (!this.aplicado || this.ocupado) return;
    this.ocupado = true;
    this.error = '';
    try {
      const archivo = await firstValueFrom(this.api.excel(this.aplicado));
      const url = URL.createObjectURL(archivo);
      const enlace = document.createElement('a');
      enlace.href = url;
      enlace.download = `cdat_general_${this.aplicado.fechaCorte}.xlsx`;
      enlace.click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch (e) {
      this.error = await this.mensaje(e);
    } finally {
      this.ocupado = false;
    }
  }

  numero(valor: number | null, decimales = 2): string {
    return valor == null ? '—' : new Intl.NumberFormat('es-CO', {
      minimumFractionDigits: decimales,
      maximumFractionDigits: decimales
    }).format(valor);
  }

  dinero(valor: number | null): string {
    return valor == null ? '—' : '$ ' + this.numero(valor);
  }

  get escala(): number {
    const maximo = Math.max(0, ...(this.datos?.tendencia.map(p => p.capital ?? 0) ?? []));
    if (maximo <= 0) return 1;
    const base = Math.pow(10, Math.floor(Math.log10(maximo)));
    const paso = base / 2;
    return Math.ceil(maximo / (paso * 4)) * paso * 4;
  }

  altura(valor: number | null): number {
    return Math.max(0, (valor ?? 0) / this.escala * 100);
  }

  variacion(puntos: Punto[], indice: number): number | null {
    const actual = puntos[indice]?.capital;
    const anterior = puntos[indice - 1]?.capital;
    return actual == null || anterior == null || anterior <= 0
      ? null : (actual - anterior) / anterior * 100;
  }

  ordenarPlazos(grupos: Grupo[]): Grupo[] {
    const inicio = (texto: string): number => {
      if (/menor|hasta/i.test(texto)) return 0;
      return Number(texto.match(/\d+/)?.[0] ?? 999);
    };
    return [...grupos].sort((a, b) => inicio(a.concepto) - inicio(b.concepto));
  }

  readonly colores = ['#1e6095', '#69a9ce', '#16805d', '#b58b42', '#7866a3', '#657786'];

  color(indice: number): string {
    return this.colores[indice % this.colores.length];
  }

  anillo(grupos: Grupo[]): string {
    const total = grupos.reduce((suma, g) => suma + Math.max(0, g.capital), 0);
    if (!total) return '#e5e7eb';
    let inicio = 0;
    const segmentos = grupos.map((g, i) => {
      const fin = inicio + Math.max(0, g.capital) / total * 100;
      const segmento = `${this.color(i)} ${inicio}% ${fin}%`;
      inicio = fin;
      return segmento;
    });
    return `conic-gradient(${segmentos.join(', ')})`;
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
