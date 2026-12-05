import { CommonModule } from '@angular/common';
import { Component, OnInit, OnDestroy, inject, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';

import {
  Chart,
  ArcElement,
  DoughnutController,
  BarController,
  BarElement,
  CategoryScale,
  Legend,
  LinearScale,
  Tooltip
} from 'chart.js';

import { HeaderActionsComponent } from '../../../../shared/header-actions/header-actions.component';
import { GeneralApi } from '../../../../shared/general/general.api';

import {
  EstadisticosAsociadosApi,
  EstadisticosAsociadosDetalle,
  EstadisticosAsociadosItem,
  EstadisticosAsociadosResumen
} from './estadisticos-asociados.api';

import {
  EstadisticosAsociadosExporterService
} from './estadisticos-asociados-exporter.service';

Chart.register(
  ArcElement,
  DoughnutController,
  ArcElement,
  DoughnutController,
  BarController,
  BarElement,
  CategoryScale,
  LinearScale,
  Tooltip,
  Legend
);

@Component({
  selector: 'app-estadisticos-asociados',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    HeaderActionsComponent
  ],
  templateUrl: './estadisticos-asociados.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrls: ['./estadisticos-asociados.component.scss']
})
export class EstadisticosAsociadosComponent implements OnInit, OnDestroy {

  private readonly api = inject(EstadisticosAsociadosApi);
  private readonly generalApi = inject(GeneralApi);
  private readonly exporter = inject(EstadisticosAsociadosExporterService);

  private readonly charts = new Map<string, Chart>();

  agencias: any[] = [];
  formas: any[] = [];

  filtros = {
    fechaCorte: this.fechaHoy(),
    idAgencia: 0,
    codigoForma: '0'
  };

  modo: 'cantidad' | 'saldo' = 'cantidad';
  private version = 0;
  private temporizador: ReturnType<typeof setTimeout> | undefined;
  private readonly paleta = ['#1e6095', '#26966f', '#e58b25', '#8649b5', '#cf4545', '#d6b400', '#64748b'];
  private readonly formato = new Intl.NumberFormat('es-CO');
  cargando = false;
  error = '';

  resumen: EstadisticosAsociadosResumen | null = null;
  items: EstadisticosAsociadosItem[] = [];
  detalle: EstadisticosAsociadosDetalle[] = [];

  async ngOnInit(): Promise<void> {
    await this.cargarAgencias();
    await this.cargarFormas();
  }

  async cargarAgencias(): Promise<void> {
    try {
      const agencias =
        await this.generalApi.listarAgencias().toPromise();

      this.agencias = agencias || [];
    } catch (e) {
      console.error(e);
      this.agencias = [];
    }
  }

  async cargarFormas(): Promise<void> {

    try {

      const formas =
        await this.api.listarFormasAhorro();

      this.formas = Array.from(
        new Map(
          (formas || []).map(f => [
            f.codigoForma,
            f
          ])
        ).values()
      ).sort((a: any, b: any) =>
        String(a.codigoForma)
          .localeCompare(String(b.codigoForma))
      );

    } catch (e) {

      console.error(e);

      this.formas = [];

    }

  }

  async buscar(): Promise<void> {
    if (this.cargando) return;
    this.invalidar();
    const version = this.version;

    if (!this.filtros.fechaCorte) {
      this.error = 'Debe seleccionar la fecha de corte.';
      return;
    }

    if (this.filtros.idAgencia === null || this.filtros.idAgencia === undefined) {
      this.error = 'Debe seleccionar una agencia.';
      return;
    }

    this.cargando = true;

    try {
      const response =
        await this.api.consultar({
          fechaCorte: this.filtros.fechaCorte,
          idAgencia: Number(this.filtros.idAgencia),
          codigoForma: this.filtros.codigoForma || '0'
        });

      if (version !== this.version) return;
      this.resumen = response.resumen;
      this.items = response.items || [];
      this.detalle = response.detalle || [];

      this.programarGraficas();

    } catch (e: any) {
      if (version !== this.version) return;
      console.error(e);

      this.error =
        e?.error?.message ||
        'No fue posible consultar el informe.';

    } finally {
      if (version === this.version) this.cargando = false;
    }
  }

  limpiar(): void {
    this.filtros = {
      fechaCorte: this.fechaHoy(),
      idAgencia: 0,
      codigoForma: '0'
    };

    this.invalidar();
  }

  invalidar(): void {
    this.version++;
    this.cargando = false;
    this.resumen = null;
    this.items = [];
    this.detalle = [];
    this.error = '';
    clearTimeout(this.temporizador);
    this.destroyCharts();
  }

  ngOnDestroy(): void {
    this.invalidar();
  }

  cambiarModo(modo: 'cantidad' | 'saldo'): void {
    this.modo = modo;
    this.programarGraficas();
  }

  private programarGraficas(): void {
    clearTimeout(this.temporizador);
    this.temporizador = setTimeout(() => this.renderCharts());
  }

  numero(valor: number, decimales = 0): string {
    return new Intl.NumberFormat('es-CO', {
      minimumFractionDigits: decimales,
      maximumFractionDigits: decimales
    }).format(valor);
  }

  valor(item: EstadisticosAsociadosItem): number {
    return Number(this.modo === 'cantidad' ? item.cantidad : item.saldoTotal) || 0;
  }

  color(indice: number): string {
    return this.paleta[indice % this.paleta.length];
  }

  esAnillo(grupo: string): boolean {
    const items = this.itemsPorGrupo(grupo);
    return items.length > 0 && items.length <= 4 &&
      items.every(item => this.valor(item) >= 0) &&
      items.some(item => this.valor(item) > 0);
  }

  participacion(grupo: string, item: EstadisticosAsociadosItem): string {
    const total = this.itemsPorGrupo(grupo).reduce((sum, fila) => sum + this.valor(fila), 0);
    return this.numero(total ? this.valor(item) * 100 / total : 0, 2) + ' %';
  }

  grupos(): string[] {
    return Array.from(
      new Set(
        this.items.map(i => i.grupo)
      )
    );
  }

  itemsPorGrupo(
    grupo: string
  ): EstadisticosAsociadosItem[] {
    return this.items
      .filter(i => i.grupo === grupo)
      .sort((a, b) => Number(b.cantidad || 0) - Number(a.cantidad || 0));
  }

  totalGrupo(
    grupo: string
  ): number {
    return this.itemsPorGrupo(grupo)
      .reduce(
        (total, item) => total + Number(item.cantidad || 0),
        0
      );
  }

  // Suma los porcentajes informados por la API, sin normalizarlos.
  porcentajeGrupo(grupo: string): number {
    return this.itemsPorGrupo(grupo).reduce(
      (total, item) => total + Number(item.porcentaje || 0),
      0
    );
  }

  saldoGrupo(
    grupo: string
  ): number {
    return this.itemsPorGrupo(grupo)
      .reduce(
        (total, item) => total + Number(item.saldoTotal || 0),
        0
      );
  }

  chartId(grupo: string): string {
    return 'chart-' + grupo
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .replace(/\s+/g, '-')
      .replace(/[^a-zA-Z0-9-]/g, '')
      .toLowerCase();
  }

  private renderCharts(): void {
    this.destroyCharts();

    for (const grupo of this.grupos()) {
      this.renderChartGrupo(grupo);
    }
  }

  private renderChartGrupo(
    grupo: string
  ): void {
    const canvas =
      document.getElementById(
        this.chartId(grupo)
      ) as HTMLCanvasElement;

    if (!canvas) {
      return;
    }

    const items =
      this.itemsPorGrupo(grupo);

    const anillo = this.esAnillo(grupo);
    const chart = new Chart(canvas, {
      type: anillo ? 'doughnut' : 'bar',
      data: {
        labels: items.map(item => item.categoria),
        datasets: [{
          label: this.modo === 'cantidad' ? 'Asociados' : 'Saldo',
          data: items.map(item => this.valor(item)),
          backgroundColor: items.map((_, indice) => this.color(indice)),
          borderWidth: 0,
          borderRadius: anillo ? 0 : 4,
          maxBarThickness: 28
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        locale: 'es-CO',
        indexAxis: 'y',
        plugins: {
          legend: { display: false },
          tooltip: {
            callbacks: {
              label: contexto => this.modo === 'saldo'
                ? '$ ' + this.numero(Number(contexto.raw), 2)
                : this.formato.format(Number(contexto.raw)) + ' asociados'
            }
          }
        },
        scales: anillo ? {} : {
          x: {
            beginAtZero: true,
            ticks: { precision: this.modo === 'cantidad' ? 0 : undefined }
          },
          y: { grid: { display: false } }
        }
      }
    });

    this.charts.set(
      grupo,
      chart
    );
  }

  private destroyCharts(): void {
    this.charts.forEach(chart => chart.destroy());
    this.charts.clear();
  }

  exportar(): void {
    if (this.cargando || !this.resumen || !this.items.length) return;
    this.exporter.exportarExcel(
      this.resumen,
      this.items,
      this.detalle,
      this.filtros.fechaCorte
    );
  }

  imprimir(): void {
    window.print();
  }

  private fechaHoy(): string {
    return new Date()
      .toISOString()
      .substring(0, 10);
  }

}
