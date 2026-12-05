import { CommonModule } from '@angular/common';
import { Component, inject, OnInit, ChangeDetectorRef } from '@angular/core';
import { NumericFormatDirective } from '../../../../../shared/utils/numeric-format.directive';
import { FormsModule } from '@angular/forms';
import { Workbook } from 'exceljs';
import { Agencia, Solicitud, Fila, Resultado, Formato1001Concepto5063Api } from './formato-1001-concepto-5063.api';

@Component({
  selector: 'app-formato-1001-concepto-5063',
  standalone: true,
  imports: [CommonModule, FormsModule, NumericFormatDirective],
  templateUrl: './formato-1001-concepto-5063.component.html',
  styleUrl: './formato-1001-concepto-5063.component.scss'
})
export class Formato1001Concepto5063Component implements OnInit {
  private readonly api = inject(Formato1001Concepto5063Api);
  private readonly cdr = inject(ChangeDetectorRef);
  agencias: Agencia[] = [];
  filtro: Solicitud = { idAgencia: -1, anio: new Date().getFullYear() - 1, topeMinimo: 0 };
  resultado: Resultado | null = null;
  ocupado = false;
  error = '';
  readonly columnas: { campo: keyof Fila; titulo: string; numerico: boolean }[] = [
    { campo: 'tipoDocumento', titulo: 'TIPO', numerico: false },
    { campo: 'documento', titulo: 'DOCUMENTO', numerico: false },
    { campo: 'dv', titulo: 'DV', numerico: false },
    { campo: 'primerApellido', titulo: 'APELLIDO 1', numerico: false },
    { campo: 'segundoApellido', titulo: 'APELLIDO 2', numerico: false },
    { campo: 'primerNombre', titulo: 'NOMBRE 1', numerico: false },
    { campo: 'segundoNombre', titulo: 'NOMBRE 2', numerico: false },
    { campo: 'razonSocial', titulo: 'RAZON SOCIAL', numerico: false },
    { campo: 'direccion', titulo: 'DIRECCION', numerico: false },
    { campo: 'departamento', titulo: 'DEPTO', numerico: false },
    { campo: 'ciudad', titulo: 'CIUDAD', numerico: false },
    { campo: 'pais', titulo: 'PAIS', numerico: false },
    { campo: 'valorIntereses', titulo: 'VALOR INTERES', numerico: true },
    { campo: 'valorRetencion', titulo: 'VALOR RETENCION', numerico: true },
  ];

  // Validación del año y tope mínimo.
  get valido(): boolean {
    const f = this.filtro;
    return this.agencias.some(a => a.id_agencia === f.idAgencia)
      && f.anio !== null && Number.isInteger(f.anio)
      && f.anio >= 1900 && f.anio <= 9999
      && f.topeMinimo !== null
      && Number.isFinite(f.topeMinimo)
      && f.topeMinimo >= 0;
  }

  ngOnInit(): void {
    this.ocupado = true;
    this.api.agencias().subscribe({
      next: agencias => {
        this.agencias = agencias;
        this.filtro.idAgencia = agencias[0]?.id_agencia ?? -1;
        this.ocupado = false;
        this.cdr.markForCheck();
      },
      error: e => this.fallo(e)
    });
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
      const hoja = libro.addWorksheet('Formato 1001 – 5063');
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
      enlace.download = `FORMATO_1001_CONCEPTO_5063_${r.solicitud.anio}_${r.codigoAgencia}.xlsx`;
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
