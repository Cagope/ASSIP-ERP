import { CommonModule } from '@angular/common';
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
