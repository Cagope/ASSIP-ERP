import { Component, inject, DestroyRef, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { forkJoin, finalize, timeout } from 'rxjs';
import { CarteraObligacionesCodeudorApi } from './cartera-obligaciones-codeudor.api';
import { Agencia, Resultado, Opcion } from './cartera-obligaciones-codeudor.models';
import { total, resumenes, columnas, personas, recurrencia, concentracion } from './cartera-obligaciones-codeudor-resumen';

@Component({
  selector: 'app-cartera-obligaciones-codeudor',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './cartera-obligaciones-codeudor.component.html',
  styleUrls: ['./cartera-obligaciones-codeudor.component.scss']
})
export class CarteraObligacionesCodeudorComponent {
  private api = inject(CarteraObligacionesCodeudorApi);
  private destroy = inject(DestroyRef);
  private cdr = inject(ChangeDetectorRef);
  agencias: Agencia[] = [];
  opciones: Record<string, Opcion[]> = {};
  agencia: number | null = null;
  filtros = { estado: 'A', propias: '', cantidad: 0, clasificacion: '', linea: '', garantia: '', zona: '', subzona: '', municipio: '', documento: '' };
  resultado: Resultado | null = null;
  global = total([]);
  bloques = resumenes([]);
  consolidados = personas([]);
  frecuencia = recurrencia([]);
  top = concentracion([]);
  columnas = columnas;
  cargando = true;
  ocupado = false;
  exportando = false;
  error = '';
  get subzonasDisponibles() {
    return (this.opciones['subzonas'] ?? []).filter(o => o.zona === this.filtros.zona);
  }
  constructor() {
    forkJoin({ agencias: this.api.agencias(), filtros: this.api.filtros() }).pipe(
      timeout(30000), takeUntilDestroyed(this.destroy),
      finalize(() => { this.cargando = false; this.cdr.markForCheck(); })
    ).subscribe({
      next: r => {
        this.agencias = r.agencias;
        this.opciones = r.filtros;
        this.agencia = r.agencias.find(a => a.codigo_agencia !== '00')?.id_agencia ?? null;
      },
      error: e => this.error = e.error?.message || e.error?.mensaje || 'No fue posible cargar los filtros.'
    });
  }
  invalidar() { this.resultado = null; this.error = ''; }
  cambiarZona() { this.filtros.subzona = ''; this.invalidar(); }
  limpiar() {
    this.filtros = { estado: 'A', propias: '', cantidad: 0, clasificacion: '', linea: '', garantia: '', zona: '', subzona: '', municipio: '', documento: '' };
    this.invalidar();
  }
  consultar() {
    if (this.agencia === null || this.ocupado || this.cargando || this.exportando) return;
    this.invalidar();
    this.ocupado = true;
    this.api.consultar({ idAgencia: this.agencia, ...this.filtros }).pipe(
      timeout(120000), takeUntilDestroyed(this.destroy),
      finalize(() => { this.ocupado = false; this.cdr.markForCheck(); })
    ).subscribe({
      next: r => {
        this.resultado = r;
        this.global = total(r.detalle);
        this.bloques = resumenes(r.detalle);
        this.consolidados = personas(r.detalle);
        this.frecuencia = recurrencia(r.detalle);
        this.top = concentracion(r.detalle);
      },
      error: e => this.error = e.error?.message || e.error?.mensaje || 'No fue posible consultar las obligaciones.'
    });
  }
  async excel() {
    const agencia = this.agencias.find(a => a.id_agencia === this.agencia);
    if (!agencia || !this.resultado || this.exportando) return;
    this.exportando = true;
    try {
      const m = await import('./cartera-obligaciones-codeudor-excel');
      await m.exportar(this.resultado, agencia);
    } catch {
      this.error = 'No fue posible generar el Excel.';
    } finally {
      this.exportando = false;
      this.cdr.markForCheck();
    }
  }
}
