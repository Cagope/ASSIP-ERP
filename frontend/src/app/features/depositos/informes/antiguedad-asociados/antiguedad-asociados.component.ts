import { CommonModule, registerLocaleData } from '@angular/common';
import localeEsCo from '@angular/common/locales/es-CO';
import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { HeaderActionsComponent } from '../../../../shared/header-actions/header-actions.component';
import { GeneralApi } from '../../../../shared/general/general.api';
import { NumericFormatDirective } from '../../../../shared/utils/numeric-format.directive';

import {
  AntiguedadAsociadosApi,
  AntiguedadAsociadosItem,
  AntiguedadAsociadosResumen
} from './antiguedad-asociados.api';

import {
  AntiguedadAsociadosExporterService
} from './antiguedad-asociados-exporter.service';

registerLocaleData(localeEsCo);

@Component({
  selector: 'app-antiguedad-asociados',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    HeaderActionsComponent,
    NumericFormatDirective
  ],
  templateUrl: './antiguedad-asociados.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrls: ['./antiguedad-asociados.component.scss']
})
export class AntiguedadAsociadosComponent implements OnInit {

  private readonly api =
    inject(AntiguedadAsociadosApi);

  private readonly generalApi =
    inject(GeneralApi);

  private readonly exporter =
    inject(AntiguedadAsociadosExporterService);

  agencias: any[] = [];

  filtros = {
    fechaCorte: this.fechaHoy(),
    idAgencia: 0,
    limitePantalla: 20
  };

  cargando = false;
  error = '';
  fechaConsultada = '';
  agenciaConsultada = '';

  resumen: AntiguedadAsociadosResumen[] = [];

  mayoresAntiguedad: AntiguedadAsociadosItem[] = [];

  itemsExcel: AntiguedadAsociadosItem[] = [];

  get totalAsociados(): number {
    return this.resumen.reduce((total, item) => total + Number(item.cantidadAsociados || 0), 0);
  }

  get totalAportes(): number {
    return this.resumen.reduce((total, item) => total + Number(item.saldoTotalAportes || 0), 0);
  }

  get promedioGeneral(): number {
    return this.totalAsociados > 0 ? this.totalAportes / this.totalAsociados : 0;
  }

  // Las participaciones se calculan sobre el resumen completo, no sobre el detalle limitado.
  participacion(valor: number, total: number): number {
    return total > 0 ? Number(valor || 0) * 100 / total : 0;
  }

  readonly colores = ['#64748b', '#1e6095', '#26966f', '#e58b25', '#8649b5', '#cf4545', '#d6b400'];

  color(indice: number): string {
    return this.colores[indice % this.colores.length];
  }

  ancho(valor: number, campo: 'cantidadAsociados' | 'saldoPromedioAportes'): number {
    const maximo = Math.max(0, ...this.resumen.map(item => Math.abs(Number(item[campo] || 0))));
    return maximo > 0 ? Math.abs(Number(valor || 0)) * 100 / maximo : 0;
  }

  get anilloValido(): boolean {
    return this.totalAportes > 0 && this.resumen.every(item => Number(item.saldoTotalAportes) >= 0);
  }

  get segmentos(): { color: string; porcentaje: number; inicio: number }[] {
    let inicio = 0;
    return this.resumen.map((item, indice) => {
      const porcentaje = this.participacion(item.saldoTotalAportes, this.totalAportes);
      const segmento = { color: this.color(indice), porcentaje, inicio };
      inicio += porcentaje;
      return segmento;
    });
  }

  async ngOnInit(): Promise<void> {
    await this.cargarAgencias();
  }

  async cargarAgencias(): Promise<void> {

    try {

      const agencias =
        await this.generalApi
          .listarAgencias()
          .toPromise();

      this.agencias =
        agencias || [];

    } catch (e) {

      console.error(e);

    }

  }

  async buscar(): Promise<void> {

    this.error = '';

    const limite =
      Number(
        String(this.filtros.limitePantalla || 20)
          .replace(/,/g, '')
      );

    if (!this.filtros.fechaCorte) {
      this.error = 'Debe seleccionar la fecha de corte.';
      return;
    }

    if (!limite || limite <= 0) {
      this.error = 'Debe indicar un límite válido.';
      return;
    }

    if (limite > 100) {
      this.error = 'El límite no puede ser mayor a 100.';
      return;
    }

    const consulta = {
      fechaCorte: this.filtros.fechaCorte,
      idAgencia: Number(this.filtros.idAgencia),
      limitePantalla: limite
    };
    const agencia = consulta.idAgencia === 0
      ? 'TODAS LAS AUTORIZADAS'
      : (this.agencias.find(a => a.idAgencia === consulta.idAgencia)?.nombreAgencia || String(consulta.idAgencia));

    this.resumen = [];
    this.mayoresAntiguedad = [];
    this.itemsExcel = [];
    this.cargando = true;

    try {

      const response =
        await this.api.consultar(consulta);

      this.fechaConsultada = consulta.fechaCorte;
      this.agenciaConsultada = agencia;

      this.resumen =
        response.resumen || [];

      this.mayoresAntiguedad =
        response.mayoresAntiguedad || [];

      this.itemsExcel =
        response.itemsExcel || [];

    } catch (e: any) {

      console.error(e);

      this.error =
        e?.error?.message ||
        'No fue posible consultar el informe.';

    } finally {

      this.cargando = false;

    }

  }

  limpiar(): void {

    this.filtros = {
      fechaCorte: this.fechaHoy(),
      idAgencia: 0,
      limitePantalla: 20
    };

    this.resumen = [];

    this.mayoresAntiguedad = [];

    this.itemsExcel = [];
    this.fechaConsultada = '';
    this.agenciaConsultada = '';

    this.error = '';

  }

  exportar(): void {

    this.exporter.exportarExcel(
      this.resumen,
      this.itemsExcel,
      this.fechaConsultada,
      this.agenciaConsultada
    );

  }

  imprimir(): void {
    window.print();
  }

  private fechaHoy(): string {

    return new Date()
      .toISOString()
      .substring(0, 10);

  }

}
