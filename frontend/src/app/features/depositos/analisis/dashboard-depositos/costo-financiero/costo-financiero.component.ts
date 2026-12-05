import { CommonModule } from '@angular/common';
import { Component, inject, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { SessionService } from '../../../../../core/auth/session.service';
import { CostoFinancieroApi, CostoFinancieroFiltros, CostoFinancieroRespuesta, Indicador } from './costo-financiero.api';

@Component({
  selector: 'app-costo-financiero',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './costo-financiero.component.html',
  styleUrl: './costo-financiero.component.scss',
  changeDetection: ChangeDetectionStrategy.Eager
})
export class CostoFinancieroComponent {
  private readonly api = inject(CostoFinancieroApi);
  readonly agencias = inject(SessionService).getAgencias().filter(a => a.idAgencia !== null);
  readonly hoy = new Intl.DateTimeFormat('sv-SE', { timeZone: 'America/Bogota' }).format(new Date());
  readonly meses = Array.from({ length: 36 }, (_, i) => i + 1);
  private readonly formato = new Intl.NumberFormat('es-CO', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  });
  filtros: CostoFinancieroFiltros = { idAgencia: 0, fechaCorte: this.hoy, meses: 6, codigoForma: 'TODAS' };
  formas: { codigo: string; nombre: string }[] = [];
  datos: CostoFinancieroRespuesta | null = null;
  aplicado: CostoFinancieroFiltros | null = null;
  ocupado = false;
  error = '';

  get valido(): boolean {
    return !!this.filtros.fechaCorte && this.filtros.fechaCorte <= this.hoy &&
      Number.isInteger(this.filtros.meses) && this.filtros.meses >= 1 && this.filtros.meses <= 36;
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
      this.formas = datos.catalogo;
      this.datos = datos;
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
      enlace.download = `costo-financiero_${this.datos.fechaFinal}.xlsx`;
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

  tasa(v: number | null): string {
    return v === null ? '—' : new Intl.NumberFormat('es-CO', {
      minimumFractionDigits: 4,
      maximumFractionDigits: 4
    }).format(v) + ' %';
  }

  // Geometría de presentación: no modifica los indicadores financieros.
  graficas: { titulo: string; campo: 'costoAnualizado' | 'intereses' | 'saldoPromedio'; barras: boolean }[] = [
    { titulo: 'Costo anualizado mensual', campo: 'costoAnualizado', barras: false },
    { titulo: 'Intereses reconocidos mensualmente', campo: 'intereses', barras: true },
    { titulo: 'Saldo promedio mensual', campo: 'saldoPromedio', barras: false }
  ];

  color(nombre: string): string {
    const clave = nombre.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toUpperCase().replace(/[^A-Z0-9]/g, '');
    const colores: Record<string, string> = {
      APORTESSOCIALES: '#1e6095', AHORROORDINARIO: '#26966f',
      AHORROESCOLAR: '#e58b25', CONORDENDEPAGO: '#d6b400',
      AHORROPAGADIARIO: '#8649b5', TARJETADEBITO: '#cf4545',
      TACPROYECTAMOS: '#64748b'
    };
    const adicionales = ['#0891b2', '#be3985', '#925b36'];
    return colores[clave] ?? adicionales[Array.from(clave).reduce((a, c) => a + c.charCodeAt(0), 0) % adicionales.length];
  }

  get distribucion() {
    const filas = this.datos?.formas ?? [];
    if (filas.some(f => f.participacionCosto === null || f.participacionCosto < 0)) return [];
    const total = filas.reduce((a, f) => a + (f.participacionCosto ?? 0), 0);
    if (total <= 0) return [];
    let offset = 0;
    return filas.map(f => {
      const longitud = (f.participacionCosto ?? 0) / total * 100;
      const segmento = { ...f, longitud, offset, color: this.color(f.nombre) };
      offset += longitud;
      return segmento;
    });
  }

  serie(campo: 'costoAnualizado' | 'intereses' | 'saldoPromedio') {
    const filas = this.datos?.mensual ?? [];
    const valores = filas.map(f => f[campo]).filter((v): v is number => v !== null && Number.isFinite(v));
    const min = Math.min(0, ...valores);
    const max = Math.max(0, ...valores) || (min === 0 ? 1 : 0);
    const rango = max - min || 1;
    const y = (v: number) => 20 + (max - v) / rango * 150;
    const ancho = Math.max(540, filas.length * 55 + 110);
    const paso = (ancho - 110) / Math.max(1, filas.length);
    const puntos = filas.map((f, i) => ({
      x: 85 + paso * (i + .5), y: f[campo] === null ? null : y(f[campo]!),
      valor: f[campo], mes: f.desde.slice(0, 7)
    }));
    let camino = '';
    let previo = false;
    for (const punto of puntos) {
      if (punto.y === null) { previo = false; continue; }
      camino += `${previo ? 'L' : 'M'} ${punto.x} ${punto.y} `;
      previo = true;
    }
    return { ancho, puntos, camino, cero: y(0), barra: Math.min(28, paso * .65),
      marcas: Array.from({ length: 5 }, (_, i) => ({ valor: max - rango * i / 4, y: 20 + 150 * i / 4 })) };
  }

  etiquetaEje(v: number, tasa: boolean): string {
    return tasa ? this.numero(v) + '%' : this.numero(v / 1000000);
  }

  anchoProducto(v: number | null): number {
    const max = Math.max(1e-9, ...(this.datos?.formas ?? []).map(f => Math.abs(f.costoAnualizado ?? 0)));
    return Math.abs(v ?? 0) / max * 50;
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
