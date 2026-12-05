import { CommonModule } from '@angular/common';
import { Component, inject, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { SessionService } from '../../../../../core/auth/session.service';
import { CdatCostoApi, Filtros, Respuesta } from './costo-financiero.api';

@Component({
  selector: 'app-cdat-costo',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './costo-financiero.component.html',
  styleUrls: ['./costo-financiero.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class CdatCostoComponent {
  private readonly api = inject(CdatCostoApi);
  readonly agencias = inject(SessionService).getAgencias().filter(a => a.idAgencia !== null);
  readonly hoy = new Intl.DateTimeFormat('sv-SE', { timeZone: 'America/Bogota' }).format(new Date());
  readonly horizontes = [6, 12, 24, 36];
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
      enlace.download = `cdat_costo-financiero_${this.aplicado.fechaCorte}.xlsx`;
      enlace.click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch (e) {
      this.error = await this.mensaje(e);
    } finally {
      this.ocupado = false;
    }
  }

  numero(valor: number | null, decimales = 2): string {
    return valor == null ? 'S/D' : new Intl.NumberFormat('es-CO', {
      minimumFractionDigits: decimales,
      maximumFractionDigits: decimales
    }).format(valor);
  }

  dinero(valor: number | null): string {
    return valor == null ? 'S/D' : '$ ' + this.numero(valor);
  }

  get ultimo() {
    const filas = this.datos?.periodos ?? [];
    return filas[filas.length - 1] ?? null;
  }

  altura(valor: number | null, campo: 'intereses' | 'costoMensual'): number {
    const maximo = Math.max(0.0001, ...(this.datos?.periodos.map(p => Math.abs(p[campo] ?? 0)) ?? []));
    return Math.abs(valor ?? 0) / maximo * 100;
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
