import { Component, inject, ChangeDetectorRef, ChangeDetectionStrategy, DestroyRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { SessionService } from '../../../../core/auth/session.service';
import { HeaderActionsComponent } from '../../../../shared/header-actions/header-actions.component';
import { ExcelExportService, ExcelFila } from '../../../../shared/services/excel-export.service';
import { PagosCarteraDesactualizadosApi } from './pagos-cartera-desactualizados.api';
import { FiltrosPagosCartera, PagoCarteraDesactualizado } from './pagos-cartera-desactualizados.models';

@Component({
  standalone: true,
  selector: 'app-pagos-cartera-desactualizados',
  imports: [CommonModule, FormsModule, HeaderActionsComponent],
  templateUrl: './pagos-cartera-desactualizados.component.html',
  styleUrls: ['./pagos-cartera-desactualizados.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class PagosCarteraDesactualizadosComponent {
  private readonly api = inject(PagosCarteraDesactualizadosApi);
  private readonly excel = inject(ExcelExportService);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly destroyRef = inject(DestroyRef);
  private readonly session = inject(SessionService);

  readonly agencias = this.session.agenciasSig;
  readonly criterio = 'Identifica pagos activos de cartera durante el período seleccionado cuyos titulares presentan más de 365 días sin actualizar sus datos respecto a la fecha final, no a la fecha individual del pago.';
  readonly alcance = 'Incluye créditos cancelados y excluye pagos anulados o reversados. En períodos históricos se utiliza la última fecha de actualización conocida hasta el corte; la información histórica puede ser incompleta.';
  readonly columnas = ['AGENCIA', 'DOCUMENTO', 'NOMBRE DEL ASOCIADO', 'LÍNEA DE CRÉDITO', 'PAGARÉ', 'FECHA DEL PAGO', 'TIPO DE COMPROBANTE', 'NÚMERO DE COMPROBANTE', 'FORMA DE PAGO', 'VALOR DEL PAGO', 'FECHA ÚLTIMA ACTUALIZACIÓN', 'DÍAS SIN ACTUALIZAR'];
  filtros = this.filtrosIniciales();
  aplicado = { ...this.filtros };
  registros: PagoCarteraDesactualizado[] = [];
  cargando = false;
  consultado = false;
  exportando = false;
  error = '';
  total = 0;
  pagina = 1;
  readonly limite = 100;

  hoy(): string {
    const d = new Date();
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  }

  private filtrosIniciales(): FiltrosPagosCartera {
    const hoy = this.hoy();
    return { fechaInicial: `${hoy.slice(0, 7)}-01`, fechaFinal: hoy, idAgencia: 0 };
  }

  buscar(): void {
    if (this.cargando || this.exportando) return;
    this.error = '';
    this.consultado = false;
    this.registros = [];
    this.total = 0;
    this.pagina = 1;
    const { fechaInicial, fechaFinal } = this.filtros;
    if (!fechaInicial || !fechaFinal || fechaInicial > fechaFinal || fechaFinal > this.hoy()) {
      this.error = 'Seleccione un período válido, sin fechas futuras.';
      return;
    }
    this.aplicado = { ...this.filtros };
    this.cargando = true;
    this.api.consultar(this.aplicado).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: datos => {
        this.registros = datos || [];
        this.total = this.registros.reduce((s, r) => s + Math.round(Number(r.valorPago || 0) * 100), 0) / 100;
        this.consultado = true;
        this.cargando = false;
        this.cdr.detectChanges();
      },
      error: () => {
        this.error = 'Error al consultar pagos de cartera.';
        this.cargando = false;
        this.cdr.detectChanges();
      }
    });
  }

  limpiar(): void {
    if (this.cargando || this.exportando) return;
    this.filtros = this.filtrosIniciales();
    this.registros = [];
    this.consultado = false;
    this.error = '';
    this.total = 0;
    this.pagina = 1;
  }

  get paginas(): number {
    return Math.max(1, Math.ceil(this.registros.length / this.limite));
  }

  get visibles(): PagoCarteraDesactualizado[] {
    return this.registros.slice((this.pagina - 1) * this.limite, this.pagina * this.limite);
  }

  async exportar(): Promise<void> {
    if (!this.consultado || !this.registros.length || this.cargando || this.exportando) return;
    this.exportando = true;
    this.error = '';
    const filas: ExcelFila[] = this.registros.map(r => [r.codigoAgencia ?? '', r.documento ?? '', r.nombreCompleto ?? '', r.nombreLineaCredito ?? '', r.pagare ?? '', r.fechaPago ?? '', r.tipoComprobante ?? '', r.numeroComprobante ?? '', r.formaPago ?? '', Number(r.valorPago || 0), r.fechaActualizacion ?? '', r.diasDesactualizado ?? '']);
    filas.push(['', '', '', '', '', '', '', '', 'TOTAL', this.total, '', '']);
    const agencia = this.agencias().find(a => a.idAgencia === this.aplicado.idAgencia);
    try {
      await this.excel.exportar({
        nombreArchivo: `pagos_cartera_desactualizados_${this.aplicado.fechaInicial}_${this.aplicado.fechaFinal}.xlsx`,
        hojas: [{
          nombreHoja: 'Pagos cartera',
          titulo: 'PAGOS DE CARTERA CON DATOS DESACTUALIZADOS',
          filtros: [
            ['Fecha inicial', this.aplicado.fechaInicial],
            ['Fecha final', this.aplicado.fechaFinal],
            ['Agencia', agencia?.nombreAgencia || 'TODAS LAS AUTORIZADAS'],
            ['Criterio', this.criterio],
            ['Alcance', this.alcance]
          ],
          resumen: [['Cantidad de pagos', this.registros.length], ['Valor total', this.total]],
          columnas: this.columnas,
          filas,
          anchos: [14, 18, 42, 30, 18, 18, 18, 22, 30, 22, 24, 20]
        }]
      });
    } catch {
      this.error = 'No fue posible exportar el informe.';
    } finally {
      this.exportando = false;
      if (!this.destroyRef.destroyed) this.cdr.detectChanges();
    }
  }
}
