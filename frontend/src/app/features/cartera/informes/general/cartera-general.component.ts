import { ChangeDetectionStrategy, ChangeDetectorRef, Component, DestroyRef, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize, forkJoin } from 'rxjs';
import { CarteraGeneralApi } from './cartera-general.api';
import { Agencia, Corte, Resultado } from './cartera-general.models';

import { generarResumenes, encabezados, ResumenCartera, monetarios, suma, nombre } from './cartera-general-resumen';

@Component({
  selector: 'app-cartera-general',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './cartera-general.component.html',
  styleUrls: ['./cartera-general.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class CarteraGeneralComponent {
  private readonly api = inject(CarteraGeneralApi);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly destroyRef = inject(DestroyRef);
  agencias: Agencia[] = [];
  cortes: Corte[] = [];
  agencia: number | null = null;
  corte = '';
  resultado: Resultado | null = null;
  cargandoFiltros = true;
  ocupado = false;
  exportando = false;
  error = '';
  saldo = 0;
  resumenes: ResumenCartera[] = [];
  totales: {nombre: string; valor: number}[] = [];
  readonly encabezados = encabezados;
  anchoBarra(valor: number, filas: {grafico: number}[]): number {
    const max = Math.max(0, ...filas.map(f => Math.abs(f.grafico)));
    return max ? Math.abs(valor) / max * 100 : 0;
  }


  constructor() {
    this.cargarFiltros();
  }

  cargarFiltros(): void {
    this.cargandoFiltros = true;
    this.error = '';
    forkJoin({ agencias: this.api.agencias(), cortes: this.api.cortes() })
      .pipe(takeUntilDestroyed(this.destroyRef), finalize(() => {
        this.cargandoFiltros = false;
        this.cdr.markForCheck();
      }))
      .subscribe({
        next: r => {
          this.agencias = r.agencias;
          this.cortes = [...r.cortes].sort((a, b) => b.fecha_corte.localeCompare(a.fecha_corte));
          if (!this.agencias.length || !this.cortes.length) {
            this.error = 'No hay agencias autorizadas o cortes disponibles.';
          }
          this.cdr.markForCheck();
        },
        error: e => {
          this.error = e.error?.message || e.error?.mensaje || 'No fue posible cargar las agencias y los cortes.';
          this.cdr.markForCheck();
        }
      });
  }

  invalidar(): void {
    this.resultado = null;
    this.saldo = 0;
    this.resumenes = [];
    this.totales = [];
    this.error = '';
  }

  limpiar(): void {
    this.agencia = null;
    this.corte = '';
    this.invalidar();
  }

  consultar(): void {
    if (this.agencia === null || !this.corte || this.ocupado || this.cargandoFiltros || this.exportando) return;
    this.invalidar();
    this.ocupado = true;
    this.api.consultar(this.corte, this.agencia)
      .pipe(takeUntilDestroyed(this.destroyRef), finalize(() => {
        this.ocupado = false;
        this.cdr.markForCheck();
      }))
      .subscribe({
        next: r => {
          this.resultado = r;
          this.resumenes = generarResumenes(r);
          this.totales = monetarios.map(k => ({nombre: nombre(k), valor: suma(r.detalle,k)}));
          this.saldo = r.detalle.reduce((s, fila) => s + Number(fila['saldo_actual'] ?? 0), 0);
          this.cdr.markForCheck();
        },
        error: e => {
          this.error = e.error?.message || e.error?.mensaje || 'No fue posible consultar la cartera.';
          this.cdr.markForCheck();
        }
      });
  }

  async excel(): Promise<void> {
    const agencia = this.agencias.find(a => a.id_agencia === this.agencia);
    if (!agencia || !this.resultado?.detalle.length || this.ocupado || this.exportando) return;
    this.exportando = true;
    this.error = '';
    try {
      const { exportarCartera } = await import('./cartera-general-excel');
      await exportarCartera(this.resultado, agencia, this.corte);
    } catch {
      this.error = 'No fue posible generar el Excel.';
    } finally {
      this.exportando = false;
      this.cdr.markForCheck();
    }
  }
}
