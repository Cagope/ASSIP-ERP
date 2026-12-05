import { CommonModule } from '@angular/common';
import { Component, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { DashboardDepositosExporterService }
  from './general-exporter.service';

import {
  DashboardDepositosApi,
  DashboardDepositosForma,
  DashboardDepositosGrupo,
  DashboardDepositosResumen,
  DashboardDepositosTendencia,
  DashboardDepositosTipoCaptacion
} from './general.api';

@Component({
  selector: 'app-dashboard-depositos-general',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule
  ],
  templateUrl: './general.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrls: ['./general.component.scss']
})
export class GeneralComponent {

  fechaCorte = new Date()
    .toISOString()
    .split('T')[0];

  cargando = false;

  fechaConsultada = '';
  mostrarHistorico = false;
  private secuencia = 0;

  error = '';

  fechaCorteAnterior = '';

  resumen: DashboardDepositosResumen | null = null;

  formas: DashboardDepositosForma[] = [];

  tiposCaptacion: DashboardDepositosTipoCaptacion[] = [];

  agencias: DashboardDepositosGrupo[] = [];

  tendencia: DashboardDepositosTendencia[] = [];

  constructor(
    private api: DashboardDepositosApi,
    private exporter: DashboardDepositosExporterService
  ) {
    this.consultar();
  }

  async consultar(): Promise<void> {

    const solicitud = ++this.secuencia;
    const fecha = this.fechaCorte;
    this.cargando = true;
    this.fechaConsultada = '';
    this.resumen = null;

    this.error = '';

    try {

      const response =
        await this.api.consultar(
          fecha
        );

      if (solicitud !== this.secuencia || fecha !== this.fechaCorte) {
        return;
      }

      this.fechaConsultada = fecha;
      this.resumen =
        response.resumen;

      this.formas =
        response.formas || [];

      this.tiposCaptacion =
        response.tiposCaptacion || [];

      this.agencias =
        response.agencias || [];

      this.tendencia =
        (response.tendencia || [])
          .reverse();

      this.fechaCorteAnterior =
        response.fechaCorteAnterior || '';

    } catch (err: any) {

      if (solicitud !== this.secuencia) {
        return;
      }
      console.error(err);

      this.error =
        err?.error?.message ||
        'No fue posible cargar el dashboard de depósitos.';

    } finally {

      if (solicitud === this.secuencia) {
        this.cargando = false;
      }

    }
  }

  cambiarFecha(): void {
    ++this.secuencia;
    this.cargando = false;
    this.fechaConsultada = '';
    this.resumen = null;
    this.error = '';
  }

  get puedeExportar(): boolean {
    return !this.cargando && !!this.resumen &&
      this.fechaConsultada === this.fechaCorte;
  }

  // Indicadores derivados exclusivamente de los datos recibidos.
  get variacionTotal(): number {
    return this.formas.reduce((total, forma) => total + Number(forma.variacionSaldo), 0);
  }

  get crecimientoTotal(): number | null {
    const anterior = this.formas.reduce((total, forma) => total + Number(forma.saldoAnterior), 0);
    return anterior > 0 ? this.variacionTotal / anterior * 100 : null;
  }

  // Colores fijos por forma de ahorro, independientes del orden y del saldo.
  private readonly coloresPorForma: Record<string, string> = {
    'APORTES SOCIALES': '#1e6095',
    'AHORRO ORDINARIO': '#26966f',
    'AHORRO ESCOLAR': '#e58b25',
    'CON ORDEN DE PAGO': '#d6b400',
    'AHORRO PAGA DIARIO': '#8649b5',
    'TARJETA DEBITO': '#cf4545',
    'TAC PROYECTAMOS': '#64748b'
  };

  private readonly coloresAdicionales = [
    '#0891b2', '#be3985', '#925b36', '#4338ca', '#657d25'
  ];

  private colorForma(nombre: string): string {
    const clave = nombre
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .replace(/\./g, '')
      .trim()
      .replace(/\s+/g, ' ')
      .toUpperCase();

    const color = this.coloresPorForma[clave];
    if (color) {
      return color;
    }

    // Asignación estable para productos adicionales no incluidos en la paleta.
    let indice = 0;
    for (const caracter of clave) {
      indice = (indice * 31 + caracter.charCodeAt(0)) % this.coloresAdicionales.length;
    }
    return this.coloresAdicionales[indice];
  }

  get composicion() {
    const formas = this.formas.filter(f => Number(f.saldoActual) > 0);
    const total = formas.reduce((suma, f) => suma + Number(f.saldoActual), 0);
    let acumulado = 0;
    return formas.map(forma => {
      const porcentaje = Number(forma.saldoActual) / total * 100;
      const segmento = {
        forma,
        porcentaje,
        inicio: acumulado,
        color: this.colorForma(forma.nombreForma)
      };
      acumulado += porcentaje;
      return segmento;
    });
  }

  get escalaHistorica(): number {
    const maximo = Math.max(1, ...this.tendencia.map(t => Math.max(t.saldoAportes, t.saldoDepositos)));
    const unidad = Math.pow(10, Math.floor(Math.log10(maximo)));
    return Math.ceil(maximo / unidad * 2) * unidad / 2;
  }

  xHistorico(indice: number): number {
    return 100 + indice * 820 / Math.max(1, this.tendencia.length - 1);
  }

  yHistorico(valor: number): number {
    return 220 - Number(valor) / this.escalaHistorica * 190;
  }

  puntosHistoricos(campo: 'saldoAportes' | 'saldoDepositos'): string {
    return this.tendencia.map((t, i) => `${this.xHistorico(i)},${this.yHistorico(t[campo])}`).join(' ');
  }

  variacionHistorica(indice: number): number | null {
    if (indice === 0 || !this.sonMesesConsecutivos(indice)) {
      return null;
    }
    return Number(this.tendencia[indice].saldoDepositos) - Number(this.tendencia[indice - 1].saldoDepositos);
  }

  private sonMesesConsecutivos(indice: number): boolean {
    const mes = (periodo: string) => {
      const [anio, numero] = periodo.split('-').map(Number);
      return anio * 12 + numero;
    };
    return mes(this.tendencia[indice].periodo) - mes(this.tendencia[indice - 1].periodo) === 1;
  }

  crecimientoHistorico(indice: number): number | null {
    const variacion = this.variacionHistorica(indice);
    const anterior = Number(this.tendencia[indice - 1]?.saldoDepositos);
    return variacion !== null && anterior > 0 ? variacion / anterior * 100 : null;
  }

  get escalaCrecimiento(): number {
    return Math.max(1, ...this.tendencia.map((_, i) => Math.abs(this.crecimientoHistorico(i) ?? 0)));
  }

  get escalaMovimientos(): number {
    return Math.max(1, ...this.formas.map(f => Math.max(f.ingresosPeriodo, f.egresosPeriodo)));
  }

  ancho(valor: number, escala: number): number {
    return Math.max(0, Math.min(100, Number(valor) / escala * 100));
  }

  // =========================================================
  // FORMATO
  // =========================================================

  formatearValor(
    valor: number
  ): string {

    return new Intl.NumberFormat(
      'es-CO',
      {
        minimumFractionDigits: 0,
        maximumFractionDigits: 0
      }
    ).format(
      Number(valor || 0)
    );
  }

  // =========================================================
  // EXPORTACIÓN
  // =========================================================

  exportarExcel(): void {

    if (!this.puedeExportar) {
      return;
    }

    this.exporter.exportar(
      this.fechaCorte,
      this.fechaCorteAnterior,
      this.resumen,
      this.formas,
      this.agencias,
      this.tendencia
    );

  }

}
