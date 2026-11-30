import { Component, inject, ChangeDetectorRef, ChangeDetectionStrategy, DestroyRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { SessionService } from '../../../../core/auth/session.service';
import { HeaderActionsComponent } from '../../../../shared/header-actions/header-actions.component';
import { ExcelExportService, ExcelFila } from '../../../../shared/services/excel-export.service';
import { AperturasCdatDesactualizadosApi } from './aperturas-cdat-desactualizados.api';
import { FiltrosAperturasCdat, AperturaCdatDesactualizada } from './aperturas-cdat-desactualizados.models';

@Component({
  standalone: true,
  selector: 'app-aperturas-cdat-desactualizados',
  imports: [CommonModule, FormsModule, HeaderActionsComponent],
  templateUrl: './aperturas-cdat-desactualizados.component.html',
  styleUrls: ['./aperturas-cdat-desactualizados.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class AperturasCdatDesactualizadosComponent {
  private readonly api = inject(AperturasCdatDesactualizadosApi);
  private readonly excel = inject(ExcelExportService);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly destroyRef = inject(DestroyRef);
  private readonly session = inject(SessionService);

  readonly agencias = this.session.agenciasSig;
  readonly criterio = 'Identifica aperturas de CDAT cuyos titulares presentan más de 365 días sin actualizar sus datos respecto a la fecha final consultada.';
  readonly alcance = 'Incluye CDAT activos y cancelados. Se utiliza la última actualización histórica conocida hasta el corte; la información histórica puede ser incompleta.';
  readonly columnas = ['AGENCIA', 'DOCUMENTO', 'NOMBRE DEL TITULAR', 'NÚMERO CDAT', 'FECHA DE APERTURA', 'MODALIDAD', 'CAPITAL DE APERTURA', 'FECHA ÚLTIMA ACTUALIZACIÓN', 'DÍAS SIN ACTUALIZAR'];
  filtros = this.filtrosIniciales();
  aplicado = { ...this.filtros };
  registros: AperturaCdatDesactualizada[] = [];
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

  private filtrosIniciales(): FiltrosAperturasCdat {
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
        this.total = this.registros.reduce((s, r) => s + Math.round(Number(r.valorApertura || 0) * 100), 0) / 100;
        this.consultado = true;
        this.cargando = false;
        this.cdr.detectChanges();
      },
      error: () => {
        this.error = 'Error al consultar aperturas de CDAT.';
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

  get titulares(): number {
    return new Set(this.registros.map(r => r.idDatosPersonal)).size;
  }

  get paginas(): number {
    return Math.max(1, Math.ceil(this.registros.length / this.limite));
  }

  get visibles(): AperturaCdatDesactualizada[] {
    return this.registros.slice((this.pagina - 1) * this.limite, this.pagina * this.limite);
  }

  async exportar(): Promise<void> {
    if (!this.consultado || !this.registros.length || this.cargando || this.exportando) return;
    this.exportando = true;
    this.error = '';
    const filas: ExcelFila[] = this.registros.map(r => [r.codigoAgencia ?? '', r.documento ?? '', r.nombreCompleto ?? '', r.codigoCdat ?? '', r.fechaApertura ?? '', r.modalidadCdat ?? '', Number(r.valorApertura || 0), r.fechaActualizacion ?? '', r.diasDesactualizado ?? '']);
    filas.push(['', '', '', '', '', 'TOTAL', this.total, '', '']);
    const agencia = this.agencias().find(a => a.idAgencia === this.aplicado.idAgencia);
    try {
      await this.excel.exportar({
        nombreArchivo: `aperturas_cdat_desactualizados_${this.aplicado.fechaInicial}_${this.aplicado.fechaFinal}.xlsx`,
        hojas: [{
          nombreHoja: 'Aperturas CDAT',
          titulo: 'APERTURAS DE CDAT CON DATOS DESACTUALIZADOS',
          filtros: [
            ['Fecha inicial', this.aplicado.fechaInicial],
            ['Fecha final', this.aplicado.fechaFinal],
            ['Agencia', agencia?.nombreAgencia || 'TODAS LAS AUTORIZADAS'],
            ['Criterio', this.criterio],
            ['Alcance', this.alcance]
          ],
          resumen: [['Cantidad de aperturas', this.registros.length], ['Titulares distintos', this.titulares], ['Capital total', this.total]],
          columnas: this.columnas,
          filas,
          anchos: [14, 18, 42, 18, 18, 24, 22, 24, 20]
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
