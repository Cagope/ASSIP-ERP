import { CommonModule } from '@angular/common';
import { Component, inject, OnInit, ChangeDetectorRef } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { NumericFormatDirective } from '../../../../../shared/utils/numeric-format.directive';
import { Workbook } from 'exceljs';
import { Agencia, Solicitud, Fila, Resultado, Formato1019V9Api } from './formato-1019-v9.api';

@Component({
  selector: 'app-formato-1019-v9',
  standalone: true,
  imports: [CommonModule, FormsModule, NumericFormatDirective],
  templateUrl: './formato-1019-v9.component.html',
  styleUrl: './formato-1019-v9.component.scss'
})
export class Formato1019V9Component implements OnInit {
  private readonly api = inject(Formato1019V9Api);
  private readonly cdr = inject(ChangeDetectorRef);
  agencias: Agencia[] = [];
  filtro: Solicitud = {
    idAgencia: -1,
    anio: new Date().getFullYear(),
    mes: new Date().getMonth() + 1,
    topeSaldos: 0,
    topeMovimientosCredito: 0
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
    { campo: 'codigoCuenta', titulo: 'CODIGOS', numerico: false },
    { campo: 'tipoCuenta', titulo: 'TIPO CTA', numerico: false },
    { campo: 'gmf', titulo: 'GMF', numerico: false },
    { campo: 'valorSaldo', titulo: 'VLR DEL SALDO', numerico: true },
    { campo: 'promedioDiario', titulo: 'PROMEDIO DIARIO', numerico: true },
    { campo: 'medianaDiaria', titulo: 'MEDIANA DIARIO', numerico: true },
    { campo: 'valorMaximo', titulo: 'VALOR MAXIMO', numerico: true },
    { campo: 'valorMinimo', titulo: 'VALOR MINIMO', numerico: true },
    { campo: 'movimientosCreditos', titulo: 'MOVI. CREDITOS', numerico: true },
    { campo: 'cantidadCreditos', titulo: 'CANT. CREDITOS', numerico: true },
    { campo: 'promedioCreditos', titulo: 'PROM. CREDITOS', numerico: true },
    { campo: 'medianaCreditos', titulo: 'MEDI. CREDITOS', numerico: true },
    { campo: 'movimientosDebitos', titulo: 'MOVI. DEBITOS', numerico: true },
    { campo: 'cantidadDebitos', titulo: 'CANT. DEBITOS', numerico: true },
    { campo: 'promedioDebitos', titulo: 'PROM. DEBITOS', numerico: true },
  ];

  // Validación de período mensual y topes independientes.
  readonly meses = Array.from({ length: 12 }, (_, i) => i + 1);
  readonly nombresMes = [
    'Enero', 'Febrero', 'Marzo', 'Abril', 'Mayo', 'Junio',
    'Julio', 'Agosto', 'Septiembre', 'Octubre', 'Noviembre', 'Diciembre'
  ];

  get valido(): boolean {
    const f = this.filtro;
    return this.agencias.some(a => a.id_agencia === f.idAgencia)
      && f.anio !== null && Number.isInteger(f.anio) && f.anio >= 1900 && f.anio <= 9999
      && f.mes !== null && Number.isInteger(f.mes) && f.mes >= 1 && f.mes <= 12
      && f.topeSaldos !== null && Number.isFinite(f.topeSaldos) && f.topeSaldos >= 0
      && f.topeMovimientosCredito !== null && Number.isFinite(f.topeMovimientosCredito)
      && f.topeMovimientosCredito >= 0;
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
      const hoja = libro.addWorksheet('Formato 1019 V9');
      hoja.addRow(this.columnas.map(c => c.titulo));
      for (const fila of r.detalle) {
        hoja.addRow(this.columnas.map(c => c.numerico ? Number(fila[c.campo] ?? 0) : String(fila[c.campo] ?? '')));
      }
      this.columnas.forEach((c, i) => {
        const columna = hoja.getColumn(i + 1);
        columna.width = Math.max(c.titulo.length + 3, c.numerico ? 20 : 15);
        columna.numFmt = c.campo === 'cantidadCreditos' || c.campo === 'cantidadDebitos'
          ? '0'
          : c.numerico ? '#,##0.00' : '@';
      });
      hoja.getRow(1).font = { bold: true };
      const buffer = await libro.xlsx.writeBuffer();
      const blob = new Blob([new Uint8Array(buffer)], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' });
      const url = URL.createObjectURL(blob);
      const enlace = document.createElement('a');
      enlace.href = url;
      enlace.download = `F1019V9_${r.codigoAgencia}_${r.solicitud.anio}_${String(r.solicitud.mes).padStart(2, '0')}.xlsx`;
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
