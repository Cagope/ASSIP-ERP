import { Component, inject, OnInit, ChangeDetectorRef, ChangeDetectionStrategy, DestroyRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { HeaderActionsComponent } from '../../../../shared/header-actions/header-actions.component';
import { ExcelExportService } from '../../../../shared/services/excel-export.service';
import { FechasActualizacionAsociadosApi } from './fechas-actualizacion-asociados.api';
import { AgenciaActualizacion, FiltrosActualizacion, InformeActualizacion } from './fechas-actualizacion-asociados.models';

@Component({
  standalone: true,
  selector: 'app-fechas-actualizacion-asociados',
  imports: [CommonModule, FormsModule, HeaderActionsComponent],
  templateUrl: './fechas-actualizacion-asociados.component.html',
  styleUrls: ['./fechas-actualizacion-asociados.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class FechasActualizacionAsociadosComponent implements OnInit {
  private readonly api = inject(FechasActualizacionAsociadosApi);
  private readonly excel = inject(ExcelExportService);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly destroyRef = inject(DestroyRef);

  readonly criterio = 'Presenta los asociados registrados en el cierre mensual de Aportes Sociales (forma 01), con su última fecha de actualización registrada actualmente en Hoja de Vida, independientemente del saldo.';
  readonly alcance = 'La fecha de actualización puede ser posterior al cierre seleccionado. El resumen evalúa la vigencia de 365 días respecto a la fecha de consulta, no a la fecha de corte.';
  readonly nombresMes = ['ENERO', 'FEBRERO', 'MARZO', 'ABRIL', 'MAYO', 'JUNIO', 'JULIO', 'AGOSTO', 'SEPTIEMBRE', 'OCTUBRE', 'NOVIEMBRE', 'DICIEMBRE'];
  agencias: AgenciaActualizacion[] = [];
  periodos: string[] = [];
  filtros: FiltrosActualizacion = { idAgencia: 0, ano: 0, mes: 0 };
  informe: InformeActualizacion | null = null;
  cargando = false;
  exportando = false;
  error = '';
  pagina = 1;
  readonly limite = 100;

  ngOnInit(): void {
    this.cargando = true;
    this.api.agencias().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: datos => {
        this.agencias = datos;
        this.cargarPeriodos();
      },
      error: () => this.fallar('No fue posible cargar las agencias.')
    });
  }

  get anos(): number[] {
    return [...new Set(this.periodos.map(p => Number(p.slice(0, 4))))].sort((a, b) => b - a);
  }

  get meses(): number[] {
    return [...new Set(this.periodos.filter(p => Number(p.slice(0, 4)) === this.filtros.ano)
      .map(p => Number(p.slice(5, 7))))].sort((a, b) => b - a);
  }

  private reiniciarResultado(): void {
    this.informe = null;
    this.pagina = 1;
    this.error = '';
  }

  private fallar(mensaje: string): void {
    this.error = mensaje;
    this.cargando = false;
    this.cdr.detectChanges();
  }

  cargarPeriodos(): void {
    this.reiniciarResultado();
    this.periodos = [];
    this.filtros.ano = 0;
    this.filtros.mes = 0;
    this.cargando = true;
    this.api.periodos(this.filtros.idAgencia).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: datos => {
        this.periodos = datos;
        this.filtros.ano = this.anos[0] ?? 0;
        this.filtros.mes = this.meses[0] ?? 0;
        this.cargando = false;
        if (!datos.length) this.error = 'No hay períodos cerrados para la selección.';
        this.cdr.detectChanges();
      },
      error: () => this.fallar('No fue posible cargar los períodos cerrados.')
    });
  }

  cambiarAno(): void {
    this.reiniciarResultado();
    this.filtros.mes = this.meses[0] ?? 0;
  }

  cambiarMes(): void {
    this.reiniciarResultado();
  }

  buscar(): void {
    if (this.cargando || this.exportando || !this.filtros.ano || !this.filtros.mes) return;
    this.reiniciarResultado();
    this.cargando = true;
    this.api.consultar({ ...this.filtros }).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: datos => {
        this.informe = datos;
        this.cargando = false;
        this.cdr.detectChanges();
      },
      error: () => this.fallar('No fue posible consultar el informe.')
    });
  }

  limpiar(): void {
    if (this.cargando || this.exportando) return;
    this.filtros.idAgencia = 0;
    this.cargarPeriodos();
  }

  get paginas(): number {
    return Math.max(1, Math.ceil((this.informe?.detalle.length ?? 0) / this.limite));
  }

  get visibles() {
    return (this.informe?.detalle ?? []).slice((this.pagina - 1) * this.limite, this.pagina * this.limite);
  }

  porcentaje(valor: number): number {
    return this.informe?.resumen.totalAsociados ? valor * 100 / this.informe.resumen.totalAsociados : 0;
  }

  async exportar(): Promise<void> {
    const informe = this.informe;
    if (!informe?.detalle.length || this.cargando || this.exportando) return;
    this.exportando = true;
    this.error = '';
    const codigo = informe.idAgencia === 0 ? '00' : (this.agencias.find(a => a.id === informe.idAgencia)?.codigo ?? String(informe.idAgencia));
    try {
      await this.excel.exportar({
        nombreArchivo: `SIPLAFT_ASOCIADOS_ACTUALIZACIONES_${informe.fechaCorte.slice(0, 7).replace('-', '')}_${codigo}.xlsx`,
        hojas: [{
          nombreHoja: 'Actualizaciones',
          columnas: ['DOCUMENTO', 'NOMBRE', 'ACTUALIZADO'],
          filas: informe.detalle.map(r => [r.documento, r.nombre, r.fechaActualizacion ?? '']),
          anchos: [22, 55, 20]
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
