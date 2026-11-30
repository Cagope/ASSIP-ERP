import { CommonModule } from '@angular/common';
import { Component, inject, OnInit, ChangeDetectorRef } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Workbook } from 'exceljs';
import { Agencia, Periodo, Solicitud, Fila, Resultado, Formato1020V7Api } from './formato-1020-v7.api';

@Component({
  selector: 'app-formato-1020-v7',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './formato-1020-v7.component.html',
  styleUrl: './formato-1020-v7.component.scss'
})
export class Formato1020V7Component implements OnInit {
  private readonly api = inject(Formato1020V7Api);
  private readonly cdr = inject(ChangeDetectorRef);
  agencias: Agencia[] = [];
  periodos: Periodo[] = [];
  filtro: Solicitud = { idAgencia: 0, anio: 0, mes: 0, version: 'ORIGINAL_VB6' };
  resultado: Resultado | null = null;
  ocupado = false;
  error = '';
  readonly nombresMes = ['ENERO', 'FEBRERO', 'MARZO', 'ABRIL', 'MAYO', 'JUNIO', 'JULIO', 'AGOSTO', 'SEPTIEMBRE', 'OCTUBRE', 'NOVIEMBRE', 'DICIEMBRE'];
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
    { campo: 'numeroCdat', titulo: 'NUM CDAT', numerico: false },
    { campo: 'tipo', titulo: 'TIPO', numerico: false },
    { campo: 'tipoMovimiento', titulo: 'TIPO MOV', numerico: false },
    { campo: 'saldoInicial', titulo: 'SALDO INICIAL', numerico: true },
    { campo: 'valorInversion', titulo: 'VLR INVERSIONES', numerico: true },
    { campo: 'interesesCausados', titulo: 'INT. CAUSADOS', numerico: true },
    { campo: 'interesesPagados', titulo: 'INT. PAGADOS', numerico: true },
    { campo: 'valorRetencion', titulo: 'VLR RETENCION', numerico: true },
    { campo: 'saldoFinal', titulo: 'VALOR SALDO', numerico: true },
  ];

  get anios(): number[] {
    return [...new Set(this.periodos.map(p => p.anio))].sort((a, b) => b - a);
  }

  get meses(): number[] {
    return this.periodos.filter(p => p.anio === this.filtro.anio).map(p => p.mes).sort((a, b) => a - b);
  }

  get valido(): boolean {
    return this.filtro.idAgencia > 0 && this.meses.includes(this.filtro.mes);
  }

  ngOnInit(): void {
    this.ocupado = true;
    this.api.agencias().subscribe({
      next: agencias => {
        this.agencias = agencias;
        this.filtro.idAgencia = agencias[0]?.id_agencia ?? 0;
        this.cargarPeriodos();
      },
      error: e => this.fallo(e)
    });
  }

  limpiar(): void {
    this.resultado = null;
    this.error = '';
  }

  cargarPeriodos(): void {
    this.limpiar();
    this.periodos = [];
    this.filtro.anio = 0;
    this.filtro.mes = 0;
    if (!this.filtro.idAgencia) {
      this.ocupado = false;
      this.cdr.markForCheck();
      return;
    }
    this.ocupado = true;
    this.api.periodos(this.filtro.idAgencia).subscribe({
      next: periodos => {
        this.periodos = periodos;
        this.filtro.anio = this.anios[0] ?? 0;
        this.cambiarAnio();
        this.ocupado = false;
        this.cdr.markForCheck();
      },
      error: e => this.fallo(e)
    });
  }

  cambiarAnio(): void {
    this.limpiar();
    this.filtro.mes = this.meses.at(-1) ?? 0;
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
    this.error = e?.error?.message || 'No fue posible completar la operación.';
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
      const hoja = libro.addWorksheet('Formato 1020 V7');
      hoja.addRow(this.columnas.map(c => c.titulo));
      for (const fila of r.detalle) {
        hoja.addRow(this.columnas.map(c => c.numerico ? Number(fila[c.campo] ?? 0) : String(fila[c.campo] ?? '')));
      }
      this.columnas.forEach((c, i) => {
        const columna = hoja.getColumn(i + 1);
        columna.width = Math.max(c.titulo.length + 3, c.numerico ? 20 : 15);
        columna.numFmt = c.numerico ? '#,##0.00' : '@';
      });
      hoja.getRow(1).font = { bold: true };
      const buffer = await libro.xlsx.writeBuffer();
      const blob = new Blob([new Uint8Array(buffer)], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' });
      const url = URL.createObjectURL(blob);
      const enlace = document.createElement('a');
      enlace.href = url;
      enlace.download = `F1020V7_${r.codigoAgencia}_${r.solicitud.anio}_${String(r.solicitud.mes).padStart(2, '0')}_${r.solicitud.version}.xlsx`;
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
