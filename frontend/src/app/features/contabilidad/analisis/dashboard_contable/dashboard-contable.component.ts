import { ABREVIATURAS_MESES, NOMBRES_MESES } from '../../../../shared/constants/meses.constants';
import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { catchError, finalize, forkJoin, of } from 'rxjs';
import { DashboardContableDonutComponent } from './dashboard-contable-donut.component';
import { DashboardContableBarrasComponent } from './dashboard-contable-barras.component';
import { SessionService } from '../../../../core/auth/session.service';
import { DashboardContableApi } from './dashboard-contable.api';
import {
  DashboardContableRequest,
  DashboardContableResponse,
  TipoDashboard
} from './dashboard-contable.models';

interface AgenciaOpcion {
  idAgencia: number | null;
  codigoAgencia: string;
  nombreAgencia: string;
}

/** Pantalla única para los seis dashboards contables. */
@Component({
  selector: 'app-dashboard-contable',
  standalone: true,
  imports: [CommonModule, FormsModule, DashboardContableDonutComponent, DashboardContableBarrasComponent],
  templateUrl: './dashboard-contable.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './dashboard-contable.component.scss'
})
export class DashboardContableComponent implements OnInit {
  private readonly api = inject(DashboardContableApi);
  private readonly session = inject(SessionService);

  readonly tipos: { codigo: TipoDashboard; nombre: string; descripcion: string }[] = [
    { codigo: 'GERENCIAL', nombre: 'Gerencial', descripcion: 'Resumen de la situación financiera' },
    { codigo: 'BALANCE', nombre: 'Balance general', descripcion: 'Activos, pasivos y patrimonio' },
    { codigo: 'RESULTADOS', nombre: 'Estado de resultados', descripcion: 'Ingresos, gastos y costos' },
    { codigo: 'EVOLUCION', nombre: 'Evolución financiera', descripcion: 'Comparativo mensual' },
    { codigo: 'CONTROL', nombre: 'Control contable', descripcion: 'Seguimiento de cierres y diferencias' },
    { codigo: 'AGENCIAS', nombre: 'Análisis por agencia', descripcion: 'Comparación de agencias autorizadas' }
  ];

  readonly meses = NOMBRES_MESES;

  readonly moneda = new Intl.NumberFormat('es-CO', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  });

  // Explicaciones accesibles mediante el botón de información.
  readonly ayudas: Record<string, string> = {
    activo: 'Clase 1 del catálogo contable. Recursos y derechos de la cooperativa.',
    pasivo: 'Clase 2. Obligaciones con terceros, presentadas según naturaleza crédito.',
    patrimonio: 'Clase 3. Recursos patrimoniales, presentados según naturaleza crédito.',
    ingresos: 'Clase 4. Ingresos acumulados del ejercicio.',
    gastos: 'Clase 5. Gastos acumulados del ejercicio.',
    costos: 'Clase 6. Costos acumulados del ejercicio.',
    resultado: 'Ingresos menos gastos menos costos. Un valor negativo indica pérdida.',
    endeudamiento: 'Pasivo total / Activo total × 100. Proporción del activo financiada con obligaciones.',
    participacion: 'Patrimonio total / Activo total × 100. Participación patrimonial en los activos.',
    margen: 'Resultado del ejercicio / Ingresos × 100. Porcentaje de excedente respecto de los ingresos.',
    diferencia: 'Activo − Pasivo − Patrimonio − Resultado del ejercicio. Es una diferencia de conciliación calculada, no necesariamente un descuadre de débitos y créditos.'
  };

  get barrasSituacion(): { etiqueta: string; valor: number }[] {
    const r = this.resultado?.resumen;
    return r ? [
      { etiqueta: 'Activo', valor: r.totalActivo },
      { etiqueta: 'Pasivo', valor: r.totalPasivo },
      { etiqueta: 'Patrimonio', valor: r.totalPatrimonio }
    ] : [];
  }

  // Balance General: saldos a fecha de corte; nunca movimientos del mes.
  get filasBalance(): { codigo: string; nombre: string; actual: number; mesAnterior: number | null; anioAnterior: number | null }[] {
    const resumen = this.resultado?.resumen;
    if (!resumen) { return []; }

    const clases = [
      { codigo: '1', nombre: 'Activo', actual: resumen.totalActivo },
      { codigo: '2', nombre: 'Pasivo', actual: resumen.totalPasivo },
      { codigo: '3', nombre: 'Patrimonio', actual: resumen.totalPatrimonio }
    ];

    return clases.map(clase => ({
      ...clase,
      mesAnterior: this.saldoReferencia(clase.codigo, this.comparacionMes),
      anioAnterior: this.saldoReferencia(clase.codigo, this.comparacionAnio)
    }));
  }

  get barrasBalanceActual(): { etiqueta: string; valor: number }[] {
    return this.filasBalance.map(fila => ({ etiqueta: fila.nombre, valor: fila.actual }));
  }

  get barrasBalanceMesAnterior(): { etiqueta: string; valor: number }[] {
    return this.filasBalance
      .filter(fila => fila.mesAnterior !== null)
      .map(fila => ({ etiqueta: fila.nombre, valor: fila.mesAnterior! }));
  }

  get barrasBalanceAnioAnterior(): { etiqueta: string; valor: number }[] {
    return this.filasBalance
      .filter(fila => fila.anioAnterior !== null)
      .map(fila => ({ etiqueta: fila.nombre, valor: fila.anioAnterior! }));
  }

  get barrasResultados(): { etiqueta: string; valor: number }[] {
    const r = this.resultado?.resumen;
    return r ? [
      { etiqueta: 'Ingresos', valor: r.totalIngresos },
      { etiqueta: 'Gastos', valor: r.totalGastos },
      { etiqueta: 'Costos', valor: r.totalCostos },
      { etiqueta: 'Resultado', valor: r.resultadoEjercicio }
    ] : [];
  }

  // Una dona solo es válida cuando las partes no negativas suman los ingresos.
  get distribucionIngresos(): { etiqueta: string; valor: number }[] {
    const r = this.resultado?.resumen;
    if (!r || r.totalIngresos <= 0 || r.totalGastos < 0
        || r.totalCostos < 0 || r.resultadoEjercicio < 0) {
      return [];
    }
    const suma = r.totalGastos + r.totalCostos + r.resultadoEjercicio;
    if (Math.abs(suma - r.totalIngresos) > 0.02) {
      return [];
    }
    return [
      { etiqueta: 'Gastos', valor: r.totalGastos },
      { etiqueta: 'Costos', valor: r.totalCostos },
      { etiqueta: 'Excedente', valor: r.resultadoEjercicio }
    ];
  }

  agencias: AgenciaOpcion[] = [];
  filtro: DashboardContableRequest = {
    tipoDashboard: 'GERENCIAL',
    anio: new Date().getFullYear(),
    mes: new Date().getMonth() + 1,
    idAgencia: null
  };

  // Cuenta seleccionada para navegar por la jerarquía contable.
  codigoCuentaSeleccionada: string | null = null;

  readonly nombresClases: Record<string, string> = {
    '1': 'Activo', '2': 'Pasivo', '3': 'Patrimonio',
    '4': 'Ingresos', '5': 'Gastos', '6': 'Costos'
  };

  seleccionarCuenta(codigo: string): void {
    if (this.codigoCuentaSeleccionada === codigo) {
      return;
    }
    this.codigoCuentaSeleccionada = codigo;
  }

  volverCuenta(): void {
    const actual = this.codigoCuentaSeleccionada;
    if (!actual) { return; }
    if (actual.length === 1) {
      this.codigoCuentaSeleccionada = null;
      return;
    }
    const cuentas = this.resultado?.composicion ?? [];
    const padres = cuentas.filter(c =>
      c.codigoCuenta !== actual && actual.startsWith(c.codigoCuenta)
    );
    this.codigoCuentaSeleccionada = padres.sort((a, b) =>
      b.codigoCuenta.length - a.codigoCuenta.length
    )[0]?.codigoCuenta ?? actual.substring(0, 1);
  }

  get cuentaActualNombre(): string {
    const codigo = this.codigoCuentaSeleccionada;
    if (!codigo) { return ''; }
    return this.resultado?.composicion?.find(c => c.codigoCuenta === codigo)?.nombreCuenta
      ?? this.nombresClases[codigo] ?? codigo;
  }

  /**
   * La navegación no salta niveles aunque el catálogo tenga cuentas más largas.
   * Clase (1) -> grupo (2) -> cuenta (4) -> subcuenta (6) -> auxiliar (8).
   */
  get cuentasHijas(): DashboardContableResponse['composicion'] {
    const padre = this.codigoCuentaSeleccionada;
    if (!padre) {
      return [];
    }

    const siguienteNivel: Record<number, number> = {
      1: 2,
      2: 4,
      4: 6,
      6: 8
    };

    const longitud = siguienteNivel[padre.length];
    if (!longitud) {
      return [];
    }

    return (this.resultado?.composicion ?? [])
      .filter(cuenta =>
        cuenta.codigoCuenta.length === longitud &&
        cuenta.codigoCuenta.startsWith(padre)
      )
      .sort((a, b) => a.codigoCuenta.localeCompare(b.codigoCuenta));
  }

  get maximoHijas(): number {
    return Math.max(1, ...this.cuentasHijas.map(c => Math.abs(c.saldoPresentacion)));
  }

  // Comparaciones independientes: un período sin datos no se convierte en cero.
  comparacionMes: DashboardContableResponse | null = null;
  comparacionAnio: DashboardContableResponse | null = null;
  evolucionActual: DashboardContableResponse | null = null;
  evolucionAnterior: DashboardContableResponse | null = null;
  comparacionesCargando = false;

  get mesAnterior(): { anio: number; mes: number } {
    return this.filtro.mes === 1
      ? { anio: this.filtro.anio - 1, mes: 12 }
      : { anio: this.filtro.anio, mes: this.filtro.mes - 1 };
  }

  get etiquetaMesAnterior(): string {
    const periodo = this.mesAnterior;
    return `${this.meses[periodo.mes - 1]} ${periodo.anio}`;
  }

  get etiquetaAnioAnterior(): string {
    return `${this.meses[this.filtro.mes - 1]} ${this.filtro.anio - 1}`;
  }

  /** Saldo por código; null significa que la referencia no está disponible. */
  saldoReferencia(codigo: string, referencia: DashboardContableResponse | null): number | null {
    if (!referencia || referencia.estadoPeriodo === 'SIN_INFORMACION') { return null; }
    const cuenta = referencia.composicion?.find(c => c.codigoCuenta === codigo);
    if (cuenta) { return cuenta.saldoPresentacion; }
    const resumen = referencia.resumen;
    if (!resumen) { return null; }
    const clases: Record<string, number> = {
      '1': resumen.totalActivo, '2': resumen.totalPasivo,
      '3': resumen.totalPatrimonio, '4': resumen.totalIngresos,
      '5': resumen.totalGastos, '6': resumen.totalCostos
    };
    return Object.prototype.hasOwnProperty.call(clases, codigo) ? clases[codigo] : null;
  }

  diferencia(actual: number | null, anterior: number | null): number | null {
    return actual == null || anterior == null ? null : actual - anterior;
  }

  variacion(actual: number | null, anterior: number | null): number | null {
    if (actual == null || anterior == null || anterior === 0) { return null; }
    return (actual - anterior) / Math.abs(anterior) * 100;
  }

  /** Movimiento mensual, no saldo acumulado, para Estado de Resultados. */
  movimientoMes(codigo: string, evolucion: DashboardContableResponse | null, anio: number, mes: number): number | null {
    const periodo = evolucion?.evolucion?.find(e => e.anio === anio && e.mes === mes);
    if (!periodo || !periodo.informacionCompleta) { return null; }
    const campos: Record<string, number> = {
      '4': periodo.ingresosMes, '5': periodo.gastosMes,
      '6': periodo.costosMes, 'resultado': periodo.resultadoMes
    };
    return Object.prototype.hasOwnProperty.call(campos, codigo) ? campos[codigo] : null;
  }

  get filasResultados(): { codigo: string; nombre: string; actual: number; mesAnterior: number | null; anioAnterior: number | null; actualMes: number | null; anteriorMes: number | null; anteriorAnioMes: number | null }[] {
    const resumen = this.resultado?.resumen;
    if (!resumen) { return []; }
    const items = [
      { codigo: '4', nombre: 'Ingresos', actual: resumen.totalIngresos },
      { codigo: '5', nombre: 'Gastos', actual: resumen.totalGastos },
      { codigo: '6', nombre: 'Costos', actual: resumen.totalCostos },
      { codigo: 'resultado', nombre: 'Resultado del ejercicio', actual: resumen.resultadoEjercicio }
    ];
    const obtener = (r: DashboardContableResponse | null, codigo: string): number | null =>
      codigo === 'resultado' ? (r?.resumen?.resultadoEjercicio ?? null) : this.saldoReferencia(codigo, r);
    return items.map(item => ({
      ...item,
      mesAnterior: obtener(this.comparacionMes, item.codigo),
      anioAnterior: obtener(this.comparacionAnio, item.codigo),
      actualMes: this.movimientoMes(item.codigo, this.evolucionActual, this.filtro.anio, this.filtro.mes),
      anteriorMes: this.movimientoMes(item.codigo,
        this.mesAnterior.anio === this.filtro.anio ? this.evolucionActual : this.evolucionAnterior,
        this.mesAnterior.anio, this.mesAnterior.mes),
      anteriorAnioMes: this.movimientoMes(item.codigo, this.evolucionAnterior, this.filtro.anio - 1, this.filtro.mes)
    }));
  }

  resultado: DashboardContableResponse | null = null;
  cargando = false;
  error = '';
  private version = 0;

  get puedeConsultar(): boolean {
    return this.session.tienePermiso('CONTABILIDAD_VIEW');
  }

  ngOnInit(): void {
    this.agencias = this.session.agenciasSig()
      .filter(agencia => agencia.idAgencia !== null && agencia.idAgencia !== 1)
      .map(agencia => ({
        idAgencia: agencia.idAgencia!,
        codigoAgencia: agencia.codigoAgencia ?? '',
        nombreAgencia: agencia.nombreAgencia ?? ''
      }));

    // El backend verifica las agencias autorizadas al solicitar el consolidado.
    // La opción consolidada se ofrece solo a quien posee el permiso institucional.
    if (this.session.tienePermiso('CONTABILIDAD_BALANCE_DETALLADO_MENSUAL_CONSOLIDADO_VIEW')) {
      this.agencias.unshift({
        idAgencia: null,
        codigoAgencia: '00',
        nombreAgencia: 'CONSOLIDADO INSTITUCIONAL'
      });
    }

    const activa = this.session.agenciaActivaSig()?.idAgencia;
    this.filtro.idAgencia = this.agencias.find(a => a.idAgencia === activa)?.idAgencia
      ?? this.agencias[0]?.idAgencia ?? null;
  }

  seleccionarTipo(tipo: TipoDashboard): void {
    if (this.filtro.tipoDashboard !== tipo) {
      this.filtro.tipoDashboard = tipo;
      this.cambiarFiltros();
    }
  }

  cambiarFiltros(): void {
    this.version++;
    this.resultado = null;
    this.comparacionMes = null;
    this.comparacionAnio = null;
    this.evolucionActual = null;
    this.evolucionAnterior = null;
    this.comparacionesCargando = false;
    this.codigoCuentaSeleccionada = null;
    this.error = '';
    this.cargando = false;
  }

  consultar(): void {
    if (this.cargando) {
      return;
    }

    this.error = '';
    if (!this.puedeConsultar || !this.agencias.some(a => a.idAgencia === this.filtro.idAgencia)) {
      this.error = 'No tiene autorización para consultar la agencia seleccionada.';
      return;
    }

    const fechaActual = new Date();
    if (!Number.isInteger(this.filtro.anio) || !Number.isInteger(this.filtro.mes)
        || this.filtro.anio < 2000 || this.filtro.mes < 1 || this.filtro.mes > 12
        || this.filtro.anio > fechaActual.getFullYear()
        || (this.filtro.anio === fechaActual.getFullYear()
            && this.filtro.mes > fechaActual.getMonth() + 1)) {
      this.error = 'Seleccione un año y mes válidos, sin superar el período actual.';
      return;
    }

    const version = ++this.version;
    this.cargando = true;
    this.resultado = null;
    this.comparacionMes = null;
    this.comparacionAnio = null;
    this.evolucionActual = null;
    this.evolucionAnterior = null;
    this.comparacionesCargando = false;
    this.codigoCuentaSeleccionada = null;

    this.api.consultar({ ...this.filtro })
      .pipe(finalize(() => {
        if (version === this.version) {
          this.cargando = false;
        }
      }))
      .subscribe({
        next: respuesta => {
          if (version === this.version) {
            this.resultado = respuesta;
            if (this.filtro.tipoDashboard === 'BALANCE' || this.filtro.tipoDashboard === 'RESULTADOS') {
              this.consultarComparaciones(version);
            }
            if (this.filtro.tipoDashboard === 'BALANCE') {
              this.codigoCuentaSeleccionada = '1';
            }
          }
        },
        error: err => {
          if (version === this.version) {
            this.error = err?.error?.message
              ?? err?.error?.mensaje
              ?? 'No fue posible consultar el dashboard contable.';
          }
        }
      });
  }

  /** Consulta las referencias sin bloquear el informe principal si falta algún período. */
  private consultarComparaciones(version: number): void {
    const filtro = { ...this.filtro };
    const mesAnterior = this.mesAnterior;
    const seguro = (anio: number, mes: number, tipoDashboard: TipoDashboard) =>
      this.api.consultarReferencia({ ...filtro, anio, mes, tipoDashboard }).pipe(
        catchError(() => of(null))
      );

    this.comparacionesCargando = true;
    forkJoin({
      mes: seguro(mesAnterior.anio, mesAnterior.mes, filtro.tipoDashboard),
      anio: seguro(filtro.anio - 1, filtro.mes, filtro.tipoDashboard),
      evolucionActual: filtro.tipoDashboard === 'RESULTADOS'
        ? seguro(filtro.anio, filtro.mes, 'EVOLUCION') : of(null),
      evolucionAnterior: filtro.tipoDashboard === 'RESULTADOS'
        ? seguro(filtro.anio - 1, filtro.mes, 'EVOLUCION') : of(null)
    }).subscribe({
      next: datos => {
        if (version !== this.version) { return; }
        this.comparacionMes = datos.mes;
        this.comparacionAnio = datos.anio;
        this.evolucionActual = datos.evolucionActual;
        this.evolucionAnterior = datos.evolucionAnterior;
        this.comparacionesCargando = false;
      },
      error: () => {
        if (version === this.version) { this.comparacionesCargando = false; }
      }
    });
  }

  // Informe 6: todos los indicadores visibles, sin selector.
  readonly indicadoresAgencias: {
    codigo: 'totalActivo' | 'totalPasivo' | 'totalPatrimonio' |
      'totalIngresos' | 'totalGastos' | 'totalCostos' | 'resultadoEjercicio';
    nombre: string;
  }[] = [
    { codigo: 'totalActivo', nombre: 'Activo' },
    { codigo: 'totalPasivo', nombre: 'Pasivo' },
    { codigo: 'totalPatrimonio', nombre: 'Patrimonio' },
    { codigo: 'totalIngresos', nombre: 'Ingresos' },
    { codigo: 'totalGastos', nombre: 'Gastos' },
    { codigo: 'totalCostos', nombre: 'Costos' },
    { codigo: 'resultadoEjercicio', nombre: 'Resultado del ejercicio' }
  ];

  // La escala se calcula de forma independiente para cada indicador.
  comparativoAgenciasPorIndicador(
    codigo: typeof this.indicadoresAgencias[number]['codigo']
  ): {
    nombre: string; valor: number; porcentajeBarra: number;
    estado: string; negativo: boolean;
  }[] {
    const agencias = this.resultado?.agencias ?? [];
    const valores = agencias.map(agencia => Number(agencia[codigo] ?? 0));
    const maximo = Math.max(0, ...valores.map(valor => Math.abs(valor)));

    return agencias.map((agencia, indice) => ({
      nombre: `${agencia.codigoAgencia} - ${agencia.nombreAgencia}`,
      valor: valores[indice],
      porcentajeBarra: maximo === 0 ? 0 : Math.abs(valores[indice]) / maximo * 100,
      estado: agencia.estadoPeriodo ?? 'SIN INFORMACIÓN',
      negativo: valores[indice] < 0
    }));
  }

  get participacionAgencias(): {
    nombre: string; porcentaje: number | null; activo: number;
  }[] {
    return (this.resultado?.agencias ?? []).map(a => ({
      nombre: `${a.codigoAgencia} - ${a.nombreAgencia}`,
      porcentaje: a.participacionActivo ?? null,
      activo: a.totalActivo ?? 0
    }));
  }

  limitarPorcentaje(valor: number): number {
    return Math.max(0, Math.min(100, valor));
  }

  dinero(valor: number | null | undefined): string {
    return valor == null ? '—' : '$ ' + this.moneda.format(valor);
  }

  porcentaje(valor: number | null | undefined): string {
    return valor == null ? '—' : this.moneda.format(valor) + ' %';
  }

  /** Altura relativa, sin eliminar el signo de los valores en las tablas. */
  altura(valor: number, maximo: number): number {
    return maximo > 0 ? Math.max(2, Math.abs(valor) / maximo * 100) : 0;
  }

  // Evolución financiera: selector de indicador y meses en español.
  readonly indicadoresEvolucion = [
    { codigo: 'activo', nombre: 'Activo' },
    { codigo: 'pasivo', nombre: 'Pasivo' },
    { codigo: 'patrimonio', nombre: 'Patrimonio' },
    { codigo: 'ingresos', nombre: 'Ingresos acumulados' },
    { codigo: 'gastos', nombre: 'Gastos acumulados' },
    { codigo: 'costos', nombre: 'Costos acumulados' },
    { codigo: 'resultado', nombre: 'Resultado acumulado' },
    { codigo: 'resultadoMes', nombre: 'Resultado del mes' }
  ];

  indicadorEvolucion = 'activo';

  private readonly camposEvolucion: Record<string, string> = {
    activo: 'totalActivo',
    pasivo: 'totalPasivo',
    patrimonio: 'totalPatrimonio',
    ingresos: 'totalIngresos',
    gastos: 'totalGastos',
    costos: 'totalCostos',
    resultado: 'resultadoEjercicio',
    resultadoMes: 'resultadoMes'
  };

  valorEvolucion(item: NonNullable<DashboardContableResponse['evolucion']>[number]): number {
    const campo = this.camposEvolucion[this.indicadorEvolucion] ?? 'totalActivo';
    const valores: Record<string, number | null | undefined> = {
      totalActivo: item.totalActivo,
      totalPasivo: item.totalPasivo,
      totalPatrimonio: item.totalPatrimonio,
      totalIngresos: item.totalIngresos,
      totalGastos: item.totalGastos,
      totalCostos: item.totalCostos,
      resultadoEjercicio: item.resultadoEjercicio,
      resultadoMes: item.resultadoMes
    };
    return valores[campo] ?? 0;
  }

  etiquetaPeriodoEvolucion(anio: number, mes: number): string {
    const abreviaturas = ABREVIATURAS_MESES;
    return `${abreviaturas[mes - 1] ?? '—'} ${anio}`;
  }

  // Coordenadas SVG para la gráfica de líneas: admite valores negativos.
  get nombreIndicadorEvolucion(): string {
    return this.indicadoresEvolucion.find(i => i.codigo === this.indicadorEvolucion)?.nombre ?? 'Activo';
  }

  private get escalaEvolucion(): { minimo: number; maximo: number } {
    const valores = (this.resultado?.evolucion ?? []).map(item => this.valorEvolucion(item));
    if (!valores.length) {
      return { minimo: 0, maximo: 1 };
    }
    const minimoReal = Math.min(...valores);
    const maximoReal = Math.max(...valores);
    const rango = maximoReal - minimoReal;
    const margen = rango > 0 ? rango * 0.12 : Math.max(Math.abs(maximoReal) * 0.1, 1);
    return { minimo: minimoReal - margen, maximo: maximoReal + margen };
  }

  get puntosEvolucion(): {
    x: number; y: number; valor: number; mes: string;
    periodo: string; estado: string; definitivo: boolean;
  }[] {
    const items = this.resultado?.evolucion ?? [];
    const escala = this.escalaEvolucion;
    const rango = escala.maximo - escala.minimo;
    return items.map((item, indice) => {
      const valor = this.valorEvolucion(item);
      return {
        x: items.length === 1 ? 545 : 135 + (820 * indice / (items.length - 1)),
        y: 245 - (valor - escala.minimo) / rango * 215,
        valor,
        mes: this.etiquetaPeriodoEvolucion(item.anio, item.mes).split(' ')[0],
        periodo: this.etiquetaPeriodoEvolucion(item.anio, item.mes),
        estado: item.estadoPeriodo,
        definitivo: item.definitivo
      };
    });
  }

  get trazadoEvolucion(): string {
    return this.puntosEvolucion.map(punto => `${punto.x},${punto.y}`).join(' ');
  }

  get marcasEvolucion(): { y: number; valor: number }[] {
    const escala = this.escalaEvolucion;
    return Array.from({ length: 5 }, (_, indice) => ({
      y: 30 + indice * 53.75,
      valor: escala.maximo - (escala.maximo - escala.minimo) * indice / 4
    }));
  }

  etiquetaEscalaEvolucion(valor: number): string {
    const absoluto = Math.abs(valor);
    const unidad = absoluto >= 1_000_000_000 ? 1_000_000_000
      : absoluto >= 1_000_000 ? 1_000_000 : 1;
    const sufijo = unidad === 1_000_000_000 ? ' mil millones'
      : unidad === 1_000_000 ? ' millones' : '';
    return new Intl.NumberFormat('es-CO', { maximumFractionDigits: 2 })
      .format(valor / unidad) + sufijo;
  }

  get maximoEvolucion(): number {
    return Math.max(
      1,
      ...(this.resultado?.evolucion ?? []).map(item => Math.abs(this.valorEvolucion(item)))
    );
  }

  get maximoComposicion(): number {
    return Math.max(1, ...(this.resultado?.composicion ?? []).map(e => Math.abs(e.saldoPresentacion)));
  }
}
