import {
  Component,
  OnInit,
  inject,
  ChangeDetectionStrategy
} from '@angular/core';

import {
  CommonModule
} from '@angular/common';

import {
  FormsModule
} from '@angular/forms';

import {
  forkJoin
} from 'rxjs';

import {
  ConcentracionDepositosApi
} from './concentracion-depositos.api';

import {
  ConcentracionDepositosExporterService
} from './concentracion-depositos-exporter.service';

import {
  AgenciaDTO,
  AgenciaFormaApi,
  FormaAhorroDTO
} from '../../../../shared/agencia-forma/agencia-forma.api';

import {
  ConcentracionDepositosAgencia,
  ConcentracionDepositosAsociado,
  ConcentracionDepositosForma,
  ConcentracionDepositosRequest,
  ConcentracionDepositosResponse,
  ConcentracionDepositosResumen,
  ConcentracionDepositosTop
} from './concentracion-depositos.models';


@Component({
  selector: 'app-concentracion-depositos',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule
  ],
  templateUrl: './concentracion-depositos.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './concentracion-depositos.component.scss'
})
export class ConcentracionDepositosComponent implements OnInit {

  private readonly api =
    inject(ConcentracionDepositosApi);

  private readonly agenciaFormaApi =
    inject(AgenciaFormaApi);

  private readonly exporter =
    inject(ConcentracionDepositosExporterService);


  // =========================================================
  // CATÁLOGOS
  // =========================================================

  agencias: AgenciaDTO[] = [];

  formasAhorro: FormaAhorroDTO[] = [];


  // =========================================================
  // FILTROS
  // =========================================================

  fechaCorte = '';

  idAgencia = 0;

  idFormaAhorro = 0;


  // =========================================================
  // ESTADO
  // =========================================================

  cargando = false;

  cargandoCatalogos = false;

  error = '';

  consultado = false;


  // =========================================================
  // RESULTADO
  // =========================================================

  resultado: ConcentracionDepositosResponse | null = null;

  resumen: ConcentracionDepositosResumen | null = null;

  agenciasResultado: ConcentracionDepositosAgencia[] = [];

  formas: ConcentracionDepositosForma[] = [];

  concentracion: ConcentracionDepositosTop[] = [];

  asociados: ConcentracionDepositosAsociado[] = [];


  // =========================================================
  // INICIO
  // =========================================================

  ngOnInit(): void {

    this.fechaCorte =
      this.obtenerFechaActual();

    this.cargarAgencias();

  }


  // =========================================================
  // CATÁLOGOS
  // =========================================================

  private cargarAgencias(): void {

    this.cargandoCatalogos = true;

    this.agenciaFormaApi
      .listarAgencias()
      .subscribe({

        next: (agencias) => {

          this.agencias =
            agencias ?? [];

          this.cargarTodasLasFormas();

        },

        error: () => {

          this.agencias = [];
          this.formasAhorro = [];
          this.cargandoCatalogos = false;

        }

      });

  }


  private cargarTodasLasFormas(): void {

    if (this.agencias.length === 0) {

      this.formasAhorro = [];
      this.cargandoCatalogos = false;

      return;
    }

    const consultas =
      this.agencias.map(
        agencia =>
          this.agenciaFormaApi.listarFormasPorAgencia(
            agencia.idAgencia
          )
      );

    forkJoin(consultas)
      .subscribe({

        next: (resultados) => {

          const mapa =
            new Map<number, FormaAhorroDTO>();

          resultados
            .flat()
            .forEach(forma => {

              if (!mapa.has(forma.idFormaAhorro)) {

                mapa.set(
                  forma.idFormaAhorro,
                  forma
                );

              }

            });

          this.formasAhorro =
            Array.from(
              mapa.values()
            ).sort(
              (a, b) =>
                (a.codigoForma ?? '')
                  .localeCompare(
                    b.codigoForma ?? ''
                  )
            );

          this.cargandoCatalogos = false;

        },

        error: () => {

          this.formasAhorro = [];
          this.cargandoCatalogos = false;

        }

      });

  }


  cambiarAgencia(): void {

    this.invalidar();

    this.idFormaAhorro = 0;

    if (!this.idAgencia) {

      this.cargandoCatalogos = true;
      this.cargarTodasLasFormas();

      return;
    }

    this.cargandoCatalogos = true;

    this.agenciaFormaApi
      .listarFormasPorAgencia(
        this.idAgencia
      )
      .subscribe({

        next: (formas) => {

          this.formasAhorro =
            formas ?? [];

          this.cargandoCatalogos = false;

        },

        error: () => {

          this.formasAhorro = [];
          this.cargandoCatalogos = false;

        }

      });

  }


  // =========================================================
  // CONSULTAR
  // =========================================================

  consultar(): void {

    this.error = '';

    if (!this.fechaCorte) {

      this.error =
        'Debe seleccionar la fecha de corte.';

      return;
    }

    const request: ConcentracionDepositosRequest = {
      fechaCorte: this.fechaCorte,
      idAgencia: this.idAgencia,
      idFormaAhorro: this.idFormaAhorro
    };

    this.limpiarResultado();
    this.cargando = true;
    this.consultado = false;

    this.api
      .analizar(request)
      .subscribe({

        next: (response) => {

          this.resultado =
            response;

          this.resumen =
            response.resumen;

          this.agenciasResultado =
            response.agencias ?? [];

          this.formas =
            response.formas ?? [];

          this.concentracion =
            response.concentracion ?? [];

          this.asociados =
            response.asociados ?? [];

          this.consultado = true;
          this.cargando = false;

        },

        error: (err) => {

          this.limpiarResultado();

          this.error =
            this.obtenerMensajeError(err);

          this.cargando = false;

        }

      });

  }


  // =========================================================
  // EXPORTAR
  // =========================================================

  exportar(): void {

    if (!this.resultado || this.cargando || this.cargandoCatalogos) {
      return;
    }

    const nombreAgencia =
      this.obtenerNombreAgencia();

    const nombreFormaAhorro =
      this.obtenerNombreFormaAhorro();

    this.exporter.exportar(
      this.resultado,
      nombreAgencia,
      nombreFormaAhorro
    );

  }


  private obtenerNombreAgencia(): string {

    if (!this.idAgencia) {
      return 'Todas';
    }

    const agencia =
      this.agencias.find(
        item =>
          item.idAgencia === this.idAgencia
      );

    return agencia?.nombreAgencia
      ?? `Agencia ${this.idAgencia}`;

  }


  private obtenerNombreFormaAhorro(): string {

    if (!this.idFormaAhorro) {
      return 'Todas';
    }

    const forma =
      this.formasAhorro.find(
        item =>
          item.idFormaAhorro === this.idFormaAhorro
      );

    if (!forma) {
      return `Forma ${this.idFormaAhorro}`;
    }

    return `${forma.codigoForma} - ${forma.nombreForma}`;

  }


  // =========================================================
  // LIMPIAR
  // =========================================================

  limpiar(): void {

    this.fechaCorte =
      this.obtenerFechaActual();

    this.idAgencia = 0;
    this.idFormaAhorro = 0;

    this.error = '';
    this.consultado = false;

    this.limpiarResultado();

    this.cargandoCatalogos = true;
    this.cargarTodasLasFormas();

  }


  private limpiarResultado(): void {

    this.resultado = null;
    this.resumen = null;
    this.agenciasResultado = [];
    this.formas = [];
    this.concentracion = [];
    this.asociados = [];

  }


  // Gráficas derivadas exclusivamente de la respuesta existente.
  invalidar(): void {
    this.limpiarResultado();
    this.consultado = false;
    this.error = '';
  }

  formato(valor: number | null | undefined, decimales = 0): string {
    return new Intl.NumberFormat('es-CO', {
      minimumFractionDigits: decimales,
      maximumFractionDigits: decimales
    }).format(valor ?? 0);
  }

  ancho(valor: number): number {
    return Math.max(0, Math.min(100, valor));
  }

  colorForma(nombre: string): string {
    const colores: Record<string, string> = {
      'APORTES SOCIALES': '#1e6095',
      'AHORRO ORDINARIO': '#26966f',
      'AHORRO ESCOLAR': '#e58b25',
      'CON ORDEN DE PAGO': '#d6b400',
      'AHORRO PAGA DIARIO': '#8649b5',
      'TARJETA DEBITO': '#cf4545',
      'T.A.C. PROYECTAMOS': '#64748b'
    };
    return colores[nombre.trim().toUpperCase()] ?? '#94a3b8';
  }

  get recursos() {
    const captaciones = this.resumen?.saldoCaptaciones ?? 0;
    const aportes = this.resumen?.saldoAportes ?? 0;
    const total = captaciones + aportes;
    if (total <= 0 || captaciones < 0 || aportes < 0) return [];
    return [
      { nombre: 'Captaciones', valor: captaciones * 100 / total, color: '#26966f' },
      { nombre: 'Aportes sociales', valor: aportes * 100 / total, color: '#1e6095' }
    ];
  }

  get tramos() {
    const diez = this.obtenerTop('TOP_10');
    const veinte = this.obtenerTop('TOP_20');
    const cincuenta = this.obtenerTop('TOP_50');
    const resto = this.obtenerTop('RESTO');
    if (!diez || !veinte || !cincuenta || !resto) return [];
    const a = diez.saldo, b = veinte.saldo, c = cincuenta.saldo;
    const total = c + resto.saldo;
    if (total <= 0 || a < 0 || b < a || c < b || resto.saldo < 0) return [];
    return [
      { nombre: 'Primeros 10', valor: a * 100 / total, color: '#1e6095' },
      { nombre: 'Posiciones 11 a 20', valor: (b - a) * 100 / total, color: '#26966f' },
      { nombre: 'Posiciones 21 a 50', valor: (c - b) * 100 / total, color: '#e58b25' },
      { nombre: 'Demás asociados', valor: resto.saldo * 100 / total, color: '#64748b' }
    ];
  }

  anillo(items: { valor: number; color: string }[]): string {
    let inicio = 0;
    const segmentos = items.filter(item => item.valor > 0).map(item => {
      const fin = inicio + item.valor;
      const segmento = `${item.color} ${inicio}% ${fin}%`;
      inicio = fin;
      return segmento;
    });
    return segmentos.length ? `conic-gradient(${segmentos.join(', ')})` : '#e5e7eb';
  }

  get maxPosicion(): number {
    return Math.max(1, this.asociados[this.asociados.length - 1]?.posicion ?? 0);
  }

  get curva(): string {
    return ['65,190', ...this.asociados.map(item =>
      `${65 + 495 * item.posicion / this.maxPosicion},${190 - 160 * item.porcentajeAcumulado / 100}`
    )].join(' ');
  }

  // =========================================================
  // TOP
  // =========================================================

  obtenerTop(
    grupo: string
  ): ConcentracionDepositosTop | undefined {

    return this.concentracion.find(
      item => item.grupo === grupo
    );

  }


  // =========================================================
  // APOYO
  // =========================================================

  porcentaje(
    valor: number | null | undefined
  ): number {

    return valor ?? 0;

  }


  saldo(
    valor: number | null | undefined
  ): number {

    return valor ?? 0;

  }


  trackByAgenciaResultado(
    index: number,
    item: ConcentracionDepositosAgencia
  ): number {

    return item.idAgencia;

  }


  trackByFormaResultado(
    index: number,
    item: ConcentracionDepositosForma
  ): number {

    return item.idFormaAhorro;

  }


  trackByAsociado(
    index: number,
    item: ConcentracionDepositosAsociado
  ): number {

    return item.idDatosPersonal;

  }


  trackByAgencia(
    index: number,
    item: AgenciaDTO
  ): number {

    return item.idAgencia;

  }


  trackByFormaCatalogo(
    index: number,
    item: FormaAhorroDTO
  ): number {

    return item.idFormaAhorro;

  }


  // =========================================================
  // FECHA
  // =========================================================

  private obtenerFechaActual(): string {

    const fecha =
      new Date();

    const anio =
      fecha.getFullYear();

    const mes =
      String(
        fecha.getMonth() + 1
      ).padStart(
        2,
        '0'
      );

    const dia =
      String(
        fecha.getDate()
      ).padStart(
        2,
        '0'
      );

    return `${anio}-${mes}-${dia}`;

  }


  // =========================================================
  // ERRORES
  // =========================================================

  private obtenerMensajeError(
    error: any
  ): string {

    if (
      typeof error?.error === 'string'
      && error.error.trim()
    ) {

      return error.error;

    }

    if (
      typeof error?.error?.message === 'string'
      && error.error.message.trim()
    ) {

      return error.error.message;

    }

    return 'No fue posible consultar la concentración de depósitos.';

  }

}
