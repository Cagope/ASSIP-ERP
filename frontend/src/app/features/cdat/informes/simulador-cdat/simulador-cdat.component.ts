import { Component, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

import {
  SimuladorCdatEntrada,
  SimuladorAsociado,
  SimuladorBusquedaFiltros,
  SimuladorCdatModel,
  SimuladorFlujoItem,
  SimuladorResumen
} from './simulador-cdat.models';

import { SimuladorCdatApi } from './simulador-cdat.api';
import { NumericFormatDirective } from '../../../../shared/utils/numeric-format.directive';
import { SimuladorCdatPrintService } from './simulador-cdat-print.service';
import { SimuladorCdatExporterService } from './simulador-cdat-exporter.service';

@Component({
  selector: 'app-simulador-cdat',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    NumericFormatDirective
  ],
  templateUrl: './simulador-cdat.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrls: ['./simulador-cdat.component.scss']
})
export class SimuladorCdatComponent {

  paso = 1;
  private revision = 0;
  private entradaVigente: SimuladorCdatEntrada | null = null;
  errorSimulacion = '';

  cargandoBusqueda = false;
  errorBusqueda = '';

  agenciaActiva: any = null;

  resultados: SimuladorAsociado[] = [];

  persona: SimuladorAsociado | null = null;
  cuentaAportes: SimuladorAsociado | null = null;

  flujo: SimuladorFlujoItem[] = [];
  resumen: SimuladorResumen | null = null;

  filtros: SimuladorBusquedaFiltros = {
    documento: '',
    nombres: '',
    primer_apellido: '',
    segundo_apellido: ''
  };

  model: SimuladorCdatModel = {
    valorCdat: null,
    tasaNominalAnual: null,
    tasaEfectivaAnual: null,
    fechaApertura: new Date().toISOString().substring(0, 10),
    plazoMeses: null,
    fechaVencimiento: '',
    formaPagoInteres: 'MENSUAL',
    aplicaRetencion: true,
    baseRetencion: null,
    porcentajeRetencion: null
  };

  constructor(
    private api: SimuladorCdatApi,
    private printService: SimuladorCdatPrintService,
    private exporterService: SimuladorCdatExporterService
  ) {
    this.calcularFechaVencimiento();
  }

  buscar(): void {

    this.errorBusqueda = '';
    this.resultados = [];

    if (!this.filtrosActivos()) {
      this.errorBusqueda = 'Ingrese al menos un criterio de búsqueda.';
      return;
    }

    this.cargandoBusqueda = true;

    this.api.buscarCuentas(this.filtros).subscribe({
      next: (data: SimuladorAsociado[]) => {

        this.resultados = [...data].sort((a: any, b: any) =>
          String(a.codigo_forma ?? '')
            .localeCompare(String(b.codigo_forma ?? ''))
        );

        if (!this.resultados.length) {
          this.errorBusqueda = 'No se encontraron cuentas activas.';
        }

        this.cargandoBusqueda = false;
      },

      error: (err: any) => {

        console.error('Error consultando cuentas de ahorro:', err);

        this.resultados = [];

        this.errorBusqueda =
          err?.error?.message ||
          'Error consultando cuentas de ahorro.';

        this.cargandoBusqueda = false;
      }
    });
  }

  limpiar(): void {

    this.filtros = {
      documento: '',
      nombres: '',
      primer_apellido: '',
      segundo_apellido: ''
    };

    this.resultados = [];
    this.errorBusqueda = '';
  }

  seleccionarPersona(persona: SimuladorAsociado): void {

    this.persona = persona;
    this.cuentaAportes = persona;

    this.invalidarSimulacion();

    this.paso = 2;
  }

  volver(): void {

    this.paso = 1;
    this.invalidarSimulacion();
  }

  volverListado(): void {
    history.back();
  }

  calcularTasaEfectivaAnual(): void {

    const tasaNominal = Number(this.model.tasaNominalAnual || 0);

    if (tasaNominal <= 0) {
      this.model.tasaEfectivaAnual = null;
      return;
    }

    const tasaMensual = tasaNominal / 100 / 12;
    const tasaEfectiva = (Math.pow(1 + tasaMensual, 12) - 1) * 100;

    this.model.tasaEfectivaAnual = Number(tasaEfectiva.toFixed(4));
  }

  calcularFechaVencimiento(): void {

    if (!this.model.fechaApertura || !this.model.plazoMeses) {
      this.model.fechaVencimiento = '';
      return;
    }

    const [anio, mes, dia] = this.model.fechaApertura.split('-').map(Number);
    const plazo = Number(this.model.plazoMeses);
    if (!Number.isInteger(plazo) || plazo <= 0 || plazo > 1200) {
      this.model.fechaVencimiento = '';
      return;
    }
    const destino = new Date(Date.UTC(anio, mes - 1 + plazo, 1));
    const ultimoDia = new Date(Date.UTC(destino.getUTCFullYear(), destino.getUTCMonth() + 1, 0)).getUTCDate();
    destino.setUTCDate(Math.min(dia, ultimoDia));
    this.model.fechaVencimiento = destino.toISOString().substring(0, 10);
  }

  generarSimulacion(): void {
    this.generarFlujo();
  }

  generarFlujo(): void {

    this.invalidarSimulacion();

    this.calcularTasaEfectivaAnual();

    const entrada: SimuladorCdatEntrada = {
      valorCdat: Number(this.model.valorCdat),
      tasaNominalAnual: Number(this.model.tasaNominalAnual),
      fechaApertura: this.model.fechaApertura,
      plazoMeses: Number(this.model.plazoMeses),
      formaPagoInteres: this.model.formaPagoInteres,
      aplicaRetencion: this.model.aplicaRetencion
    };
    if (!this.persona || !Number.isFinite(entrada.valorCdat) || entrada.valorCdat <= 0
      || !Number.isFinite(entrada.tasaNominalAnual) || entrada.tasaNominalAnual <= 0
      || !entrada.fechaApertura || !Number.isInteger(entrada.plazoMeses)
      || entrada.plazoMeses <= 0 || entrada.plazoMeses > 1200) {
      this.errorSimulacion = 'Ingrese capital, tasa, fecha y plazo válidos.';
      return;
    }
    const revision = this.revision;
    this.api.generarPreview(entrada).subscribe({
      next: preview => {
        if (revision !== this.revision) return;
        this.entradaVigente = entrada;
        this.model.baseRetencion = preview.baseRetencion;
        this.model.porcentajeRetencion = preview.porcentajeRetencion;
        this.model.fechaVencimiento = preview.fechaVencimiento;

        this.flujo = preview.items || [];

        this.resumen = {
          capital: preview.capital,
          totalInteresBruto: preview.totalInteresBruto,
          totalRetencion: preview.totalRetencion,
          totalInteresNeto: preview.totalInteresNeto,
          totalPagoCliente: preview.totalPagoCliente,
          valorAlVencimiento: preview.valorAlVencimiento
        };
      },
      error: () => {
        if (revision !== this.revision) return;
        this.flujo = [];
        this.resumen = null;
        if (revision === this.revision) {
          this.errorSimulacion = 'No fue posible generar la simulación del CDAT.';
        }
      }
    });
  }

  filtrosActivos(): boolean {
    return !!(
      this.filtros.documento?.trim() ||
      this.filtros.nombres?.trim() ||
      this.filtros.primer_apellido?.trim() ||
      this.filtros.segundo_apellido?.trim()
    );
  }

  invalidarSimulacion(): void {
    this.revision++;
    this.entradaVigente = null;
    this.flujo = [];
    this.resumen = null;
    this.model.baseRetencion = null;
    this.model.porcentajeRetencion = null;
    this.errorSimulacion = '';
  }

  private auditar(formato: 'EXCEL' | 'IMPRESION', entrada: SimuladorCdatEntrada): void {
    this.api.auditarExportacion(formato, entrada).subscribe({
      error: () => {
        this.errorSimulacion = 'No fue posible registrar la auditoría de exportación.';
      }
    });
  }

  imprimir(): void {
    const entrada = this.entradaVigente;
    if (!entrada || !this.resumen || !this.flujo.length) return;
    if (this.printService.imprimir(this.persona, this.model, this.flujo, this.resumen)) {
      this.auditar('IMPRESION', entrada);
    }
  }

  async exportarExcel(): Promise<void> {
    const entrada = this.entradaVigente;
    if (!entrada || !this.resumen || !this.flujo.length) return;
    try {
      await this.exporterService.exportar(this.persona, this.model, this.flujo, this.resumen);
      this.auditar('EXCEL', entrada);
    } catch {
      this.errorSimulacion = 'No fue posible exportar la simulación.';
    }
  }
}
