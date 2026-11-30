import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, DestroyRef, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { SessionService } from '../../../../core/auth/session.service';
import { TransaccionesUiafApi } from './transacciones-uiaf.api';
import { TransaccionUiaf, TransaccionesUiafFiltros } from './transacciones-uiaf.models';

@Component({
  selector: 'app-transacciones-uiaf',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './transacciones-uiaf.component.html',
  styleUrl: './transacciones-uiaf.component.scss',
  changeDetection: ChangeDetectionStrategy.Eager
})
export class TransaccionesUiafComponent {
  private readonly api = inject(TransaccionesUiafApi);
  private readonly session = inject(SessionService);
  private readonly destroyRef = inject(DestroyRef);

  readonly meses = ['ENERO', 'FEBRERO', 'MARZO', 'ABRIL', 'MAYO', 'JUNIO',
    'JULIO', 'AGOSTO', 'SEPTIEMBRE', 'OCTUBRE', 'NOVIEMBRE', 'DICIEMBRE'];
  readonly anios = Array.from({ length: 8 }, (_, i) => new Date().getFullYear() - i);
  readonly tamanosPagina = [25, 50, 100];
  anio = new Date().getFullYear();
  mes = new Date().getMonth() || 12;
  registros: TransaccionUiaf[] = [];
  consultado: TransaccionesUiafFiltros | null = null;
  cargando = false;
  exportando = false;
  mostrarDetalle = false;
  paginaActual = 1;
  tamanoPagina = 25;
  error = '';
  mensaje = '';

  get puedeExportar(): boolean {
    return !!this.consultado && this.registros.length > 0 && !this.cargando &&
      !this.exportando && this.consultado.anio === Number(this.anio) &&
      this.consultado.mes === Number(this.mes) &&
      this.session.tienePermiso('UIAF_TRANSACCIONES_EXPORT');
  }

  get totalRegistros(): number { return this.registros.length; }
  get totalIndividuales(): number { return this.registros.filter(r => r.tipoInforme === 'I').length; }
  get totalMultiples(): number { return this.registros.filter(r => r.tipoInforme === 'M').length; }
  get totalEntradas(): number {
    return this.registros.filter(r => r.tipoTransaccion === '2')
      .reduce((total, r) => total + Number(r.valor ?? 0), 0);
  }
  get totalSalidas(): number {
    return this.registros.filter(r => r.tipoTransaccion === '1')
      .reduce((total, r) => total + Number(r.valor ?? 0), 0);
  }
  get totalPaginas(): number { return Math.max(1, Math.ceil(this.totalRegistros / this.tamanoPagina)); }
  get registrosPagina(): TransaccionUiaf[] {
    const inicio = (this.paginaActual - 1) * this.tamanoPagina;
    return this.registros.slice(inicio, inicio + this.tamanoPagina);
  }
  get primerRegistro(): number {
    return this.totalRegistros ? (this.paginaActual - 1) * this.tamanoPagina + 1 : 0;
  }
  get ultimoRegistro(): number { return Math.min(this.paginaActual * this.tamanoPagina, this.totalRegistros); }

  invalidar(): void {
    this.consultado = null;
    this.registros = [];
    this.mostrarDetalle = false;
    this.paginaActual = 1;
    this.error = '';
    this.mensaje = '';
  }

  cambiarTamanoPagina(): void { this.paginaActual = 1; }
  irAPagina(pagina: number): void {
    if (Number.isInteger(pagina) && pagina >= 1 && pagina <= this.totalPaginas) {
      this.paginaActual = pagina;
    }
  }
  alternarDetalle(): void { this.mostrarDetalle = !this.mostrarDetalle; }

  consultar(): void {
    if (this.cargando || this.exportando) return;
    this.invalidar();
    const filtros = { anio: Number(this.anio), mes: Number(this.mes) };
    if (!Number.isInteger(filtros.anio) || !Number.isInteger(filtros.mes) ||
        filtros.mes < 1 || filtros.mes > 12) {
      this.error = 'SELECCIONE AÑO Y MES.';
      return;
    }
    this.cargando = true;
    this.api.consultar(filtros)
      .pipe(takeUntilDestroyed(this.destroyRef), finalize(() => this.cargando = false))
      .subscribe({
        next: registros => {
          this.registros = registros ?? [];
          this.consultado = filtros;
          this.mensaje = `CONSULTA FINALIZADA: ${this.totalRegistros} MOVIMIENTOS.`;
        },
        error: (err: HttpErrorResponse) => { this.error = this.mensajeError(err); }
      });
  }

  exportarDiagnostico(): void {
    if (!this.puedeExportar || !this.consultado) return;
    this.error = '';
    this.mensaje = '';
    this.exportando = true;
    const filtros = { ...this.consultado };
    this.api.exportarDiagnostico(filtros)
      .pipe(takeUntilDestroyed(this.destroyRef), finalize(() => this.exportando = false))
      .subscribe({
        next: archivo => {
          const url = URL.createObjectURL(archivo);
          const enlace = document.createElement('a');
          enlace.href = url;
          enlace.download = `UIAF_TRANSACCIONES_DIAGNOSTICO_${filtros.anio}${String(filtros.mes).padStart(2, '0')}.xlsx`;
          document.body.appendChild(enlace);
          enlace.click();
          enlace.remove();
          URL.revokeObjectURL(url);
          this.mensaje = 'ARCHIVO DIAGNÓSTICO DESCARGADO. NO APTO PARA PRESENTACIÓN A LA UIAF.';
        },
        error: (err: HttpErrorResponse) => { this.error = this.mensajeError(err); }
      });
  }

  private mensajeError(error: HttpErrorResponse): string {
    if (error.status === 403) return 'NO TIENE PERMISO PARA REALIZAR ESTA OPERACIÓN.';
    if (error.status === 401) return 'LA SESIÓN NO ESTÁ AUTORIZADA.';
    if (typeof error.error === 'string' && error.error.trim()) return error.error;
    if (error.error?.message) return String(error.error.message);
    return `NO FUE POSIBLE COMPLETAR LA OPERACIÓN (HTTP ${error.status || 'SIN RESPUESTA'}).`;
  }
}
