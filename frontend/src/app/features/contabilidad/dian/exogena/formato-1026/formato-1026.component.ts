import { CommonModule } from '@angular/common';
import { Component, inject, OnInit, ChangeDetectorRef } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Workbook } from 'exceljs';
import { Agencia, Solicitud, Fila, Resultado, Formato1026Api } from './formato-1026.api';

@Component({
  selector: 'app-formato-1026',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './formato-1026.component.html',
  styleUrl: './formato-1026.component.scss'
})
export class Formato1026Component implements OnInit {
  private readonly api = inject(Formato1026Api);
  private readonly cdr = inject(ChangeDetectorRef);
  agencias: Agencia[] = [];
  filtro: Solicitud = { idAgencia: -1, fechaInicial: '', fechaFinal: '', topeMinimo: 0 };
  resultado: Resultado | null = null;
  ocupado = false;
  error = '';
  readonly columnas: { campo: keyof Fila; titulo: string; numerico: boolean }[] = [
    { campo: 'codigoDian', titulo: 'CODIGOS', numerico: false },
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
    { campo: 'valorSaldo', titulo: 'VLR DEL SALDO', numerico: true },
  ];

  // Validación del rango inclusivo, sin limitar el año.
  get valido(): boolean {
    const f = this.filtro;
    return this.agencias.some(a => a.id_agencia === f.idAgencia)
      && !!f.fechaInicial
      && !!f.fechaFinal
      && f.fechaInicial <= f.fechaFinal
      && f.topeMinimo !== null
      && Number.isFinite(f.topeMinimo)
      && f.topeMinimo >= 0;
  }

  ngOnInit(): void {
    this.ocupado = true;
    this.api.agencias().subscribe({
      next: agencias => {
        this.agencias = agencias;
        this.filtro.idAgencia = agencias.find(a => a.id_agencia > 0)?.id_agencia ?? -1;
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
      const hoja = libro.addWorksheet('Formato 1026');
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
      enlace.download = `FORMATO_1026_${r.solicitud.fechaFinal.slice(0, 7).replace('-', '')}_${r.codigoAgencia}.xlsx`;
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
