import { Component, inject, OnInit, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { DepartamentoApi, Agencia, Caja, Departamento, ResultadoDepartamento } from './departamento.api';
import { firstValueFrom, timeout } from 'rxjs';
import { Workbook } from 'exceljs';

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './departamento.component.html',
  styleUrls: ['./departamento.component.scss']
})
export class DepartamentoComponent implements OnInit {
  private readonly api = inject(DepartamentoApi);
  private readonly cdr = inject(ChangeDetectorRef);
  agencias: Agencia[] = [];
  cajas: Caja[] = [];
  idAgencia: number | null = null;
  idCaja: number | null = null;
  fecha = '';
  resultado: ResultadoDepartamento | null = null;
  ocupado = false;
  exportando = false;
  error = '';
  pestana: 'resumen' | 'detalle' = 'resumen';
  departamentos: Departamento[] = [];
  departamento = 'TODOS';
  filtrosListos = false;

  private async cargarFiltros(idAgencia: number): Promise<void> {
    this.filtrosListos = false;
    const [cajas, departamentos] = await Promise.all([
      firstValueFrom(this.api.cajas(idAgencia).pipe(timeout(30000))),
      firstValueFrom(this.api.departamentos(idAgencia).pipe(timeout(30000)))
    ]);
    this.cajas = cajas;
    this.departamentos = departamentos;
    this.filtrosListos = true;
  }

  async ngOnInit(): Promise<void> {
    this.fecha = this.fechaActual();
    this.ocupado = true;
    try {
      this.agencias = await firstValueFrom(this.api.agencias().pipe(timeout(30000)));
      if (this.agencias.length === 1) {
        this.idAgencia = this.agencias[0].idAgencia;
        await this.cargarFiltros(this.idAgencia);
      }
    } catch (e) {
      this.mostrarError(e);
    } finally {
      this.ocupado = false;
      this.cdr.markForCheck();
    }
  }

  async cambiarAgencia(): Promise<void> {
    this.resultado = null;
    this.idCaja = null;
    this.cajas = [];
    this.departamentos = [];
    this.departamento = 'TODOS';
    this.filtrosListos = false;
    this.error = '';
    if (this.idAgencia === null) return;
    this.ocupado = true;
    try {
      await this.cargarFiltros(this.idAgencia);
    } catch (e) {
      this.mostrarError(e);
    } finally {
      this.ocupado = false;
      this.cdr.markForCheck();
    }
  }

  async consultar(): Promise<void> {
    if (this.idAgencia === null || !this.fecha || this.ocupado || !this.filtrosListos) return;
    this.ocupado = true;
    this.error = '';
    this.resultado = null;
    try {
      this.resultado = await firstValueFrom(this.api.consultar({
        idAgencia: this.idAgencia,
        fecha: this.fecha,
        idCaja: this.idCaja,
        departamento: this.departamento
      }).pipe(timeout(60000)));
      this.pestana = 'resumen';
    } catch (e) {
      this.mostrarError(e);
    } finally {
      this.ocupado = false;
      this.cdr.markForCheck();
    }
  }

  private fechaActual(): string {
    const hoy = new Date();
    return `${hoy.getFullYear()}-${String(hoy.getMonth() + 1).padStart(2, '0')}-${String(hoy.getDate()).padStart(2, '0')}`;
  }

  invalidarConsulta(): void {
    this.resultado = null;
    this.error = '';
    this.pestana = 'resumen';
  }

  limpiar(): void {
    if (this.ocupado || this.exportando) return;
    this.invalidarConsulta();
    this.fecha = this.fechaActual();
    this.departamento = 'TODOS';
    this.idCaja = null;
    if (this.agencias.length !== 1) {
      this.idAgencia = null;
      this.cajas = [];
      this.departamentos = [];
      this.filtrosListos = false;
    }
  }

  get puedeExportar(): boolean {
    return !!this.resultado?.cantidadMovimientos && !this.ocupado && !this.exportando;
  }

  async exportarExcel(): Promise<void> {
    const r = this.resultado;
    if (!r || !this.puedeExportar) return;
    this.exportando = true;
    this.error = '';
    try {
      const libro = new Workbook();
      const crearHoja = (nombre: string, encabezados: string[], filas: (string | number | null)[][], monetarias: number[]) => {
        const hoja = libro.addWorksheet(nombre);
        hoja.addRow(['CAJAS — INFORME POR DEPARTAMENTO']);
        hoja.addRow(['Agencia', r.agencia, 'Fecha', r.fecha, 'Caja', r.caja, 'Departamento', r.departamento]);
        hoja.addRow([]);
        const cabecera = hoja.addRow(encabezados);
        cabecera.font = { bold: true, color: { argb: 'FFFFFFFF' } };
        cabecera.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FF245579' } };
        filas.forEach(fila => hoja.addRow(fila));
        hoja.views = [{ state: 'frozen', ySplit: 4 }];
        hoja.autoFilter = { from: { row: 4, column: 1 }, to: { row: 4, column: encabezados.length } };
        encabezados.forEach((nombre, i) => {
          const columna = hoja.getColumn(i + 1);
          columna.width = Math.min(65, Math.max(16, nombre.length + 4, ...filas.slice(0, 200).map(f => String(f[i] ?? '').length + 2)));
          if (monetarias.includes(i + 1)) {
            for (let j = 5; j <= hoja.rowCount; j++) {
              hoja.getCell(j, i + 1).numFmt = '#,##0.00';
            }
          }
        });
        return hoja;
      };

      const resumen = crearHoja('Resumen por departamento', [
        'Código', 'Departamento', 'Ingresos efectivo', 'Ingresos cheques',
        'Ingresos otros', 'Egresos efectivo', 'Egresos cheques', 'Egresos otros', 'Movimientos'
      ], [...r.resumen, r.totales].map(f => [f.codigo, f.departamento,
        f.ingresosEfectivo, f.ingresosCheques, f.ingresosOtros,
        f.egresosEfectivo, f.egresosCheques, f.egresosOtros, f.cantidadMovimientos]),
        [3, 4, 5, 6, 7, 8]);
      resumen.lastRow!.font = { bold: true };

      crearHoja('Detalle de movimientos', [
        'Caja', 'Hora', 'Código departamento', 'Departamento', 'Operación', 'Documento',
        'Referencia', 'Concepto', 'Medio de pago', 'Ingresos', 'Egresos', 'Tipo comprobante', 'Número comprobante'
      ], r.movimientos.map(m => [String(m.codigoCaja), m.hora, String(m.codigo ?? ''),
        m.departamento, m.operacion, String(m.documento ?? ''), String(m.referencia ?? ''),
        m.concepto, m.medioPago, m.ingresos, m.egresos, m.tipoComprobante,
        String(m.numeroComprobante ?? '')]), [10, 11]);

      const contenido = await libro.xlsx.writeBuffer();
      const blob = new Blob([new Uint8Array(contenido)], {
        type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
      });
      const url = URL.createObjectURL(blob);
      const enlace = document.createElement('a');
      enlace.href = url;
      enlace.download = `Informe_Por_Departamento_Cajas_${r.fecha}.xlsx`;
      document.body.appendChild(enlace);
      try {
        enlace.click();
      } finally {
        enlace.remove();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
      }
    } catch (e) {
      this.error = 'No fue posible exportar el informe a Excel.';
    } finally {
      this.exportando = false;
      this.cdr.markForCheck();
    }
  }

  private mostrarError(e: unknown): void {
    if (e instanceof Error && e.name === 'TimeoutError') {
      this.error = 'El servidor no respondió dentro del tiempo esperado.';
      return;
    }
    const respuesta = e as { error?: { message?: string }; message?: string };
    this.error = respuesta.error?.message || respuesta.message || 'No fue posible realizar la consulta.';
  }
}
