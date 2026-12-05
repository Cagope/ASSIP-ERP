import { CommonModule } from '@angular/common';
import { Component, inject, OnInit, ChangeDetectorRef } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { Workbook } from 'exceljs';
import { Agencia, Periodo, Solicitud, Fila, Resultado, Formato1010V9Api } from './formato-1010-v9.api';

@Component({
  selector: 'app-formato-1010-v9',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './formato-1010-v9.component.html',
  styleUrl: './formato-1010-v9.component.scss'
})
export class Formato1010V9Component implements OnInit {
  private readonly api = inject(Formato1010V9Api);
  private readonly cdr = inject(ChangeDetectorRef);
  agencias: Agencia[] = [];
  periodos: Periodo[] = [];
  filtro: Solicitud = {
    idAgencia: -1,
    anio: null,
    mes: null
  };
  resultado: Resultado | null = null;
  ocupado = false;
  error = '';
  readonly columnas: { campo: keyof Fila; titulo: string; numerico: boolean }[] = [
    { campo: 'tipoDocumento', titulo: 'TIPO', numerico: false },
    { campo: 'documento', titulo: 'DOCUMENTO', numerico: false },
    { campo: 'dv', titulo: 'DV', numerico: false },
    { campo: 'primerApellido', titulo: 'PRIMER APELLIDO', numerico: false },
    { campo: 'segundoApellido', titulo: 'SEGUNDO APELLIDO', numerico: false },
    { campo: 'primerNombre', titulo: 'PRIMER NOMBRE', numerico: false },
    { campo: 'segundoNombre', titulo: 'SEGUNDO NOMBRE', numerico: false },
    { campo: 'razonSocial', titulo: 'RAZON SOCIAL', numerico: false },
    { campo: 'direccion', titulo: 'DIRECCION', numerico: false },
    { campo: 'departamento', titulo: 'DEPT/TO', numerico: false },
    { campo: 'ciudad', titulo: 'CIUDAD', numerico: false },
    { campo: 'pais', titulo: 'PAIS', numerico: false },
    { campo: 'valorAportes', titulo: 'VALOR PATRIMONIAL DE APORTES', numerico: true },
    { campo: 'primaColocacion', titulo: 'PRIMA EN COLOCACION', numerico: true },
    { campo: 'porcentajeParticipacion', titulo: 'PORCENTAJE DE PARTICIPACION', numerico: true },
    { campo: 'posicionesDecimales', titulo: 'POSICIONES DECIMALES', numerico: false }
  ];

  // Períodos disponibles exclusivamente desde el cierre de Depósitos.
  get anios(): number[] {
    return [...new Set(this.periodos.map(p => p.anio))].sort((a, b) => b - a);
  }

  get meses(): number[] {
    return [...new Set(this.periodos.filter(p => p.anio === this.filtro.anio).map(p => p.mes))].sort((a, b) => a - b);
  }

  cambiarAnio(): void {
    this.filtro.mes = this.meses.at(-1) ?? null;
    this.limpiar();
  }
  readonly nombresMes = [
    'Enero', 'Febrero', 'Marzo', 'Abril', 'Mayo', 'Junio',
    'Julio', 'Agosto', 'Septiembre', 'Octubre', 'Noviembre', 'Diciembre'
  ];

  get valido(): boolean {
    const f = this.filtro;
    return this.agencias.some(a => a.id_agencia === f.idAgencia)
      && this.periodos.some(p => p.anio === f.anio && p.mes === f.mes);
  }

  ngOnInit(): void {
    this.ocupado = true;
    forkJoin({ agencias: this.api.agencias(), periodos: this.api.periodos() }).subscribe({
      next: ({ agencias, periodos }) => {
        this.periodos = periodos;
        this.filtro.anio = this.anios[0] ?? null;
        this.cambiarAnio();
        this.agencias = agencias;
        this.filtro.idAgencia = agencias[0]?.id_agencia ?? -1;
        this.ocupado = false;
        this.cdr.markForCheck();
      },
      error: e => this.fallo(e)
    });
  }

  get participacionTotal(): number {
    return this.resultado?.detalle.reduce((total, fila) => total + fila.participacion, 0) ?? 0;
  }

  get participacionExportada(): number {
    const unidades = this.resultado?.detalle.reduce((total, fila) =>
      total + fila.porcentajeParticipacion * 1000000
        + Number(fila.posicionesDecimales), 0) ?? 0;
    return unidades / 1000000;
  }

  limpiar(): void {
    this.resultado = null;
    this.error = '';
  }

  consultar(): void {
    if (!this.valido || this.ocupado) return;
    this.limpiar();
    this.ocupado = true;
    this.api.consultar({ ...this.filtro }).subscribe({
      next: resultado => {
        this.resultado = resultado;
        this.ocupado = false;
        this.cdr.markForCheck();
      },
      error: e => this.fallo(e)
    });
  }

  private fallo(e: any): void {
    this.error = e?.error?.message || (typeof e?.error === 'string' ? e.error : '') || 'No fue posible completar la operación.';
    this.ocupado = false;
    this.cdr.markForCheck();
  }

  async exportar(): Promise<void> {
    const r = this.resultado;
    if (!r?.detalle.length || this.ocupado) return;
    this.ocupado = true;
    this.error = '';
    try {
      const libro = new Workbook();
      const hoja = libro.addWorksheet('Formato 1010 V9');
      hoja.addRow(this.columnas.map(c => c.titulo));
      for (const fila of r.detalle) {
        hoja.addRow(this.columnas.map(c => c.numerico ? Number(fila[c.campo] ?? 0) : String(fila[c.campo] ?? '')));
      }
      this.columnas.forEach((c, i) => {
        const columna = hoja.getColumn(i + 1);
        columna.width = Math.max(c.titulo.length + 3, c.numerico ? 20 : 15);
        columna.numFmt = c.campo === 'porcentajeParticipacion'
          ? '0'
          : c.numerico ? '#,##0.00' : '@';
      });
      hoja.getRow(1).font = { bold: true };
      const buffer = await libro.xlsx.writeBuffer();
      const blob = new Blob([new Uint8Array(buffer)], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' });
      const url = URL.createObjectURL(blob);
      const enlace = document.createElement('a');
      enlace.href = url;
      enlace.download = `F1010V9_${r.codigoAgencia}_${r.solicitud.anio}_${String(r.solicitud.mes).padStart(2, '0')}.xlsx`;
      enlace.click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch (e) {
      this.fallo(e);
    } finally {
      this.ocupado = false;
      this.cdr.markForCheck();
    }
  }
}
