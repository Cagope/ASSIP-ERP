import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, OnDestroy, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom, finalize, Subscription, timeout } from 'rxjs';
import { HeaderActionsComponent } from '../../../../shared/header-actions/header-actions.component';
import {
  AgenciaMovimientosNuevoAsesorDTO,
  FiltrosMovimientosNuevoAsesor,
  MovimientoNuevoAsesorDTO,
  MovimientosNuevoAsesorApi,
  MovimientosNuevoAsesorResumenDTO
} from './movimientos-nuevo-asesor.api';

@Component({
  selector: 'app-movimientos-nuevo-asesor',
  standalone: true,
  imports: [CommonModule, FormsModule, HeaderActionsComponent],
  templateUrl: './movimientos-nuevo-asesor.component.html',
  styleUrls: ['./movimientos-nuevo-asesor.component.scss']
})
export class MovimientosNuevoAsesorComponent implements OnInit, OnDestroy {
  private readonly api = inject(MovimientosNuevoAsesorApi);
  private readonly cdr = inject(ChangeDetectorRef);
  private consultaId = 0;
  private destruido = false;
  private exportacionActual?: Subscription;
  private agenciasActual?: Subscription;

  fechaInicial = '';
  fechaFinal = '';
  idAgencia: number | null = null;
  valorMinimoTexto = '0';
  agencias: AgenciaMovimientosNuevoAsesorDTO[] = [];
  cargandoAgencias = false;
  consultando = false;
  exportando = false;
  error = '';
  resumen: MovimientosNuevoAsesorResumenDTO | null = null;
  filtrosConsultados: FiltrosMovimientosNuevoAsesor | null = null;
  pagina = 1;
  readonly tamanoPagina = 25;
  readonly fechaMaxima = new Date().toLocaleDateString('en-CA');
  readonly formatoNumero = new Intl.NumberFormat('es-CO', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  });

  ngOnInit(): void {
    this.cargandoAgencias = true;
    this.agenciasActual = this.api.agencias().pipe(
      finalize(() => { this.cargandoAgencias = false; })
    ).subscribe({
      next: agencias => { this.agencias = agencias; },
      error: () => { this.error = 'No fue posible cargar las agencias autorizadas.'; }
    });
  }

  ngOnDestroy(): void {
    this.destruido = true;
    this.consultaId++;
    this.exportacionActual?.unsubscribe();
    this.agenciasActual?.unsubscribe();
  }

  get valorMinimo(): number {
    const texto = this.valorMinimoTexto.replace(/\s/g, '').replace(/\./g, '').replace(',', '.');
    const valor = Number(texto);
    return Number.isFinite(valor) ? valor : NaN;
  }

  get filtrosValidos(): boolean {
    return !!this.fechaInicial && !!this.fechaFinal &&
      this.fechaInicial <= this.fechaFinal &&
      Number.isFinite(this.valorMinimo) && this.valorMinimo >= 0 &&
      this.agencias.length > 0 && !this.cargandoAgencias;
  }

  get totalPaginas(): number {
    return Math.max(1, Math.ceil((this.resumen?.totalMovimientosNuevoAsesor ?? 0) / this.tamanoPagina));
  }

  get movimientosVisibles(): MovimientoNuevoAsesorDTO[] {
    return this.resumen?.movimientos ?? [];
  }

  irPagina(pagina: number): void {
    if (!this.filtrosConsultados || pagina < 1 || pagina > this.totalPaginas || this.consultando) return;
    this.cargarPagina({ ...this.filtrosConsultados }, pagina);
  }

  // El patrón async/await sigue el Dashboard de Depósitos.
  // consultaId evita que una respuesta anterior sobrescriba una consulta nueva.
  private async cargarPagina(filtros: FiltrosMovimientosNuevoAsesor, pagina: number, auditar = false): Promise<void> {
    const id = ++this.consultaId;
    this.error = '';
    this.consultando = true;
    this.cdr.detectChanges();

    try {
      const respuesta = await firstValueFrom(
        this.api.consultar(filtros, pagina, this.tamanoPagina, auditar)
      );
      if (this.destruido || id !== this.consultaId) return;

      if (!respuesta || !Array.isArray(respuesta.movimientos)) {
        throw new Error('Respuesta de movimientos incompleta');
      }

      this.resumen = respuesta;
      this.filtrosConsultados = filtros;
      this.pagina = pagina;
    } catch (err: any) {
      if (this.destruido || id !== this.consultaId) return;
      console.error('Error consultando movimientos SARLAFT:', err);
      this.error = err?.name === 'TimeoutError'
        ? 'La consulta superó el tiempo de espera. Reduzca el período.'
        : `No fue posible consultar movimientos (HTTP ${err?.status ?? 'sin respuesta'}).`;
    } finally {
      if (!this.destruido && id === this.consultaId) {
        this.consultando = false;
        this.cdr.detectChanges();
      }
    }
  }

  numero(valor: number | null | undefined): string {
    return this.formatoNumero.format(valor ?? 0);
  }

  cambiarFiltros(): void {
    this.filtrosConsultados = null;
    this.resumen = null;
    this.pagina = 1;
    this.error = '';
  }

  private filtros(): FiltrosMovimientosNuevoAsesor {
    return {
      fechaInicial: this.fechaInicial,
      fechaFinal: this.fechaFinal,
      idAgencia: this.idAgencia,
      valorMinimo: this.valorMinimo
    };
  }

  consultar(): void {
    if (this.fechaFinal && this.fechaFinal > this.fechaMaxima) {
      this.error = 'La fecha final no puede ser posterior a la fecha actual. Verifique el período seleccionado.';
      return;
    }
    if (!this.filtrosValidos || this.consultando) {
      this.error = 'Verifique las fechas, la agencia y el valor mínimo.';
      return;
    }
    this.resumen = null;
    this.filtrosConsultados = null;
    this.cargarPagina(this.filtros(), 1, true);
  }

  limpiar(): void {
    this.consultaId++;
    this.exportacionActual?.unsubscribe();
    this.consultando = false;
    this.exportando = false;
    this.fechaInicial = '';
    this.fechaFinal = '';
    this.idAgencia = null;
    this.valorMinimoTexto = '0';
    this.cambiarFiltros();
  }

  exportar(): void {
    if (!this.filtrosConsultados || !this.resumen || this.exportando) return;
    this.error = '';
    const filtros = { ...this.filtrosConsultados };
    this.exportando = true;
    this.exportacionActual = this.api.exportar(filtros).pipe(
      timeout(180000),
      finalize(() => { this.exportando = false; })
    ).subscribe({
      next: respuesta => {
        const archivo = respuesta.body;
        if (!archivo?.size) {
          this.error = 'El servidor devolvió un Excel vacío.';
          return;
        }
        const nombre = `SARLAFT_MOVIMIENTOS_${filtros.fechaInicial.replace(/-/g, '')}_${filtros.fechaFinal.replace(/-/g, '')}.xlsx`;
        const url = URL.createObjectURL(archivo);
        const enlace = document.createElement('a');
        enlace.href = url;
        enlace.download = nombre;
        document.body.appendChild(enlace);
        enlace.click();
        enlace.remove();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
      },
      error: err => {
        this.error = err?.name === 'TimeoutError'
          ? 'La generación del Excel superó el tiempo de espera.'
          : 'No fue posible generar el Excel.';
      }
    });
  }
}
