import { CommonModule } from '@angular/common';
import { Component, inject, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { HeaderActionsComponent } from '../../../../shared/header-actions/header-actions.component';
import { GeneralApi } from '../../../../shared/general/general.api';
import { NumericFormatDirective } from '../../../../shared/utils/numeric-format.directive';

import {
  AsociadosSinMovimientosApi,
  AsociadosSinMovimientosItem,
  AsociadosSinMovimientosResumen
} from './asociados-sin-movimientos.api';

import {
  AsociadosSinMovimientosExporterService
} from './asociados-sin-movimientos-exporter.service';

@Component({
  selector: 'app-asociados-sin-movimientos',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    HeaderActionsComponent,
    NumericFormatDirective
  ],
  templateUrl: './asociados-sin-movimientos.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrls: ['./asociados-sin-movimientos.component.scss']
})
export class AsociadosSinMovimientosComponent {

  private readonly api =
    inject(AsociadosSinMovimientosApi);

  private readonly generalApi =
    inject(GeneralApi);

  private readonly exporter =
    inject(AsociadosSinMovimientosExporterService);

  agencias: any[] = [];
  formas: any[] = [];

  filtros = {
    fechaCorte: this.fechaHoy(),
    idAgencia: 0,
    codigoForma: '0',
    diasMinimos: 90,
    tipoSaldo: 0,
    saldoMinimo: 0
  };

  cargando = false;
  error = '';

  resumen: AsociadosSinMovimientosResumen | null = null;
  items: AsociadosSinMovimientosItem[] = [];

  orden = 'original';
  private version = 0;

  rangos = this.crearRangos();

  private crearRangos() {
    return [
      { nombre: '0 a 89 días', min: 0, max: 89, color: '#64748b' },
      { nombre: '90 a 179 días', min: 90, max: 179, color: '#1e6095' },
      { nombre: '180 a 364 días', min: 180, max: 364, color: '#e58b25' },
      { nombre: '365 a 729 días', min: 365, max: 729, color: '#8649b5' },
      { nombre: '730 días o más', min: 730, max: Infinity, color: '#cf4545' }
    ].map(r => ({ ...r, cantidad: 0, saldo: 0 }));
  }

  private actualizarRangos(): void {
    this.rangos = this.crearRangos();
    for (const item of this.items) {
      const rango = this.rangos.find(r => item.diasSinMovimiento >= r.min && item.diasSinMovimiento <= r.max);
      if (rango) {
        rango.cantidad++;
        rango.saldo += Number(item.saldoActual);
      }
    }
  }

  get totalRangos(): number {
    return this.rangos.reduce((total, r) => total + r.cantidad, 0);
  }

  get saldoRangos(): number {
    return this.rangos.reduce((total, r) => total + r.saldo, 0);
  }

  get detalleOrdenado(): AsociadosSinMovimientosItem[] {
    if (this.orden === 'original') return this.items;
    return [...this.items].sort((a, b) => this.orden === 'dias'
      ? b.diasSinMovimiento - a.diasSinMovimiento
      : b.saldoActual - a.saldoActual);
  }

  ancho(valor: number, campo: 'cantidad' | 'saldo'): number {
    const max = Math.max(1, ...this.rangos.map(r => Math.abs(r[campo])));
    return Math.abs(valor) / max * 100;
  }

  porcentaje(valor: number, total: number): number {
    return total > 0 ? valor / total * 100 : 0;
  }

  numero(valor: number, decimales = 0): string {
    return valor.toLocaleString('es-CO', {
      minimumFractionDigits: decimales,
      maximumFractionDigits: decimales
    });
  }

  invalidar(): void {
    this.version++;
    this.resumen = null;
    this.items = [];
    this.rangos = this.crearRangos();
    this.error = '';
  }

  constructor() {
    this.cargarCatalogos();
  }

  async cargarCatalogos(): Promise<void> {

    try {
      this.agencias =
        await this.generalApi.listarAgencias().toPromise() || [];
    } catch (e) {
      console.error('Error cargando agencias:', e);
      this.agencias = [];
    }

    try {
      const formas =
        await this.api.listarFormasAhorro();

      this.formas = Array.from(
        new Map(
          (formas || []).map(f => [
            f.codigoForma,
            f
          ])
        ).values()
      ).sort((a: any, b: any) =>
        String(a.codigoForma)
          .localeCompare(String(b.codigoForma))
      );
    } catch (e) {
      console.error('Error cargando formas:', e);
      this.formas = [];
    }
  }

  async consultar(): Promise<void> {

    if (this.cargando) return;
    this.invalidar();
    const version = this.version;

    if (!this.filtros.fechaCorte) {
      this.error = 'Debe seleccionar la fecha de corte.';
      return;
    }

    if (this.filtros.diasMinimos < 0) {
      this.error = 'Los días mínimos no pueden ser negativos.';
      return;
    }

    this.cargando = true;

    try {

      const response =
        await this.api.consultar({
          fechaCorte: this.filtros.fechaCorte,
          idAgencia: Number(this.filtros.idAgencia || 0),
          codigoForma: this.filtros.codigoForma || '0',
          diasMinimos: Number(this.filtros.diasMinimos || 0),
          tipoSaldo: Number(this.filtros.tipoSaldo || 0),
          saldoMinimo: Number(this.filtros.saldoMinimo || 0)
        });

      if (version !== this.version) return;
      this.resumen =
        response.resumen;

      this.items =
        response.items || [];
      this.actualizarRangos();

    } catch (e: any) {

      if (version !== this.version) return;
      console.error('Error consultando asociados sin movimientos:', e);

      this.error =
        e?.error?.message ||
        'No fue posible consultar el informe.';

    } finally {

      this.cargando = false;

    }
  }

  limpiar(): void {
    this.invalidar();

    this.filtros = {
      fechaCorte: this.fechaHoy(),
      idAgencia: 0,
      codigoForma: '0',
      diasMinimos: 90,
      tipoSaldo: 0,
      saldoMinimo: 0
    };

    this.resumen = null;
    this.items = [];
    this.error = '';
  }

  exportar(): void {
    if (!this.resumen || this.cargando) return;

    this.exporter.exportarExcel(
      this.detalleOrdenado,
      this.resumen,
      this.filtros.fechaCorte
    );
  }

  claseDias(
    dias: number
  ): string {

    if (dias >= 180) {
      return 'riesgo-alto';
    }

    if (dias >= 90) {
      return 'riesgo-medio';
    }

    return 'riesgo-bajo';
  }

  private fechaHoy(): string {

    return new Date()
      .toISOString()
      .substring(0, 10);
  }

}
