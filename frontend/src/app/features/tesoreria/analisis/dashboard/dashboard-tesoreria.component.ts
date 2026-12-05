import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, DestroyRef, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize, map, timeout } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { DashboardTesoreriaApi } from './dashboard-tesoreria.api';
import { Agencia, DashboardRequest, DashboardResponse, Fila, DisponibilidadDashboard, CuentaDisponibilidadDashboard } from './dashboard-tesoreria.models';

interface Indicador {
  nombre: string;
  actual: number;
  promedio: number | null;
  minimo: number | null;
  maximo: number | null;
  variacion: number | null;
  meses: number;
}

interface ComparativoDisponibilidad {
  nombre: string;
  actual: number | null;
  anterior: number | null;
  participacion: number | null;
  variacion: number | null;
}

interface Serie {
  nombre: string;
  valores: { etiqueta: string; saldo: number | null }[];
  escala: number;
}

@Component({
  selector: 'app-dashboard-tesoreria',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './dashboard-tesoreria.component.html',
  styleUrl: './dashboard-tesoreria.component.scss'
})
export class DashboardTesoreriaComponent implements OnInit {
  private readonly api = inject(DashboardTesoreriaApi);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly destroyRef = inject(DestroyRef);

  // Navegación local: cambiar de sección no ejecuta consultas HTTP.
  readonly pestanas = [
    { codigo: 'general', nombre: 'General' },
    { codigo: 'disponibilidad', nombre: 'Disponibilidad' },
    { codigo: 'bancos', nombre: 'Bancos' },
    { codigo: 'liquidez', nombre: 'Fondo de liquidez' },
    { codigo: 'cajas', nombre: 'Control de cajas' },
    { codigo: 'pendientes', nombre: 'Operaciones pendientes' },
    { codigo: 'alertas', nombre: 'Alertas' },
  ];
  pestanaActiva = 'general';

  readonly hoy = this.fechaLocal(new Date());
  readonly grupos = [
    { codigo: 'CAJA', nombre: '1105 — Cajas' },
    { codigo: 'BANCOS', nombre: '1110 — Bancos' },
    { codigo: 'EQUIVALENTES', nombre: '1115 — Equivalentes al efectivo' },
    { codigo: 'RESTRINGIDO', nombre: '1120 — Efectivo restringido' },
    { codigo: 'OTROS', nombre: 'Otros del grupo 11' }
  ];
  agencias: Agencia[] = [];
  filtro: DashboardRequest = { idAgencia: null, fechaCorte: this.hoy, fechaInicial: null };
  resultado: DashboardResponse | null = null;
  cargando = false;
  error = '';
  avisos: string[] = [];
  indicadores: Indicador[] = [];
  bancos: Indicador[] = [];
  cajas: Indicador[] = [];
  series: Serie[] = [];
  cuentas: Fila[] = [];
  gruposDisponibilidad: ComparativoDisponibilidad[] = [];
  agenciasDisponibilidad: ComparativoDisponibilidad[] = [];
  escalaDisponibilidad = 1;
  meses: string[] = [];
  mesesValidos: string[] = [];

  ngOnInit(): void {
    this.cargando = true;
    this.api.agencias().pipe(
      timeout(30000),
      takeUntilDestroyed(this.destroyRef),
      finalize(() => {
        this.cargando = false;
        this.cdr.markForCheck();
      })
    ).subscribe({
      next: agencias => {
        this.agencias = agencias;
      },
      error: () => {
        this.error = 'No fue posible consultar las agencias.';
      }
    });
  }

  consultar(): void {
    if (this.cargando) {
      return;
    }

    this.error = '';
    this.resultado = null;

    if (!this.filtro.fechaCorte || this.filtro.fechaCorte > this.hoy) {
      this.error = 'Seleccione una fecha de corte válida.';
      return;
    }

    this.cargando = true;

    // Procesar la respuesta dentro del flujo para capturar errores de datos.
    this.api.consultar(this.filtro).pipe(
      timeout(120000),
      map(respuesta => {
        this.preparar(respuesta);
        return respuesta;
      }),
      takeUntilDestroyed(this.destroyRef),
      finalize(() => {
        this.cargando = false;
        this.cdr.markForCheck();
      })
    ).subscribe({
      next: respuesta => {
        this.resultado = respuesta;
        this.cdr.markForCheck();
      },
      error: error => {
        console.error('Error al consultar el Dashboard de Tesorería:', error);
        this.error = error?.error?.message
          || error?.error?.mensaje
          || 'No fue posible completar o procesar la consulta de Tesorería.';
      }
    });
  }

  private fechaLocal(d: Date): string {
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  }

  moneda(v: number | null): string {
    return v === null ? 'Sin dato' : new Intl.NumberFormat('es-CO', {
      style: 'currency', currency: 'COP', minimumFractionDigits: 2
    }).format(v);
  }

  monedaCuenta(f: Fila): string {
    return this.moneda(f['saldo'] == null ? null : Number(f['saldo']));
  }

  valorMonetario(v: unknown): string {
    return this.moneda(v == null ? null : Number(v));
  }

  porcentajeBarra(v: unknown, total: unknown): number {
    const base = Number(total);
    return base > 0 ? Math.max(0, Math.min(100, Number(v) * 100 / base)) : 0;
  }

  agencia(v: unknown): string {
    return this.agencias.find(a => a.id_agencia === Number(v))?.codigo_agencia ?? '—';
  }

  private suma(filas: Fila[]): number {
    return filas.reduce((s, f) => s + Number(f['saldo'] ?? 0), 0);
  }

  private mes(f: Fila): string {
    return `${f['ano']}-${String(f['mes']).padStart(2, '0')}`;
  }

  private indicador(nombre: string, actual: number, historico: Fila[]): Indicador {
    const valores = this.mesesValidos.map(m => this.suma(historico.filter(f => this.mes(f) === m)));
    const promedio = valores.length ? valores.reduce((s, v) => s + v, 0) / valores.length : null;
    return {
      nombre, actual, promedio,
      minimo: valores.length ? Math.min(...valores) : null,
      maximo: valores.length ? Math.max(...valores) : null,
      variacion: promedio !== null && promedio !== 0 ? (actual - promedio) / Math.abs(promedio) * 100 : null,
      meses: valores.length
    };
  }

  private serie(nombre: string, actual: number, historico: Fila[], corte: string): Serie {
    const valores = this.meses.map(m => ({
      etiqueta: m,
      saldo: this.mesesValidos.includes(m) ? this.suma(historico.filter(f => this.mes(f) === m)) : null
    }));
    valores.push({ etiqueta: corte.slice(0, 7), saldo: actual });
    return { nombre, valores, escala: Math.max(1, ...valores.map(v => Math.abs(v.saldo ?? 0))) };
  }

  private preparar(r: DashboardResponse): void {
    this.prepararDisponibilidad(r.resumenEjecutivo?.disponibilidad ?? null);
    const h = r.historico;
    this.avisos = [];
    this.meses = Array.from({ length: 12 }, (_, i) => {
      const d = new Date(r.fechaCorte + 'T12:00:00');
      d.setDate(1);
      d.setMonth(d.getMonth() - 12 + i);
      return this.fechaLocal(d).slice(0, 7);
    });
    this.mesesValidos = this.meses.filter(m => r.agencias.every(a =>
      h.some(f => this.mes(f) === m && Number(f['id_agencia']) === a.id_agencia)));
    for (const a of r.agencias) {
      const filas = r.cuentas.filter(f => Number(f['id_agencia']) === a.id_agencia);
      if (!filas.length || filas.some(f => f['saldo'] === null)) {
        this.avisos.push(`Agencia ${a.codigo_agencia}: no existe saldo base para calcular el corte.`);
      }
    }
    if (this.mesesValidos.length < 12) {
      this.avisos.push(`Histórico: ${this.mesesValidos.length} de 12 meses con cierre de todas las agencias seleccionadas.`);
    }
    this.cuentas = r.cuentas.filter(f => f['saldo'] !== null && Number(f['saldo']) !== 0);
    this.indicadores = [this.indicador('11 — Total efectivo', r.recursosConocidos, h)];
    this.series = [this.serie('11 — Total efectivo', r.recursosConocidos, h, r.fechaCorte)];
    for (const g of this.grupos) {
      const actual = this.suma(this.cuentas.filter(f => f['grupo'] === g.codigo));
      const hist = h.filter(f => f['grupo'] === g.codigo);
      if (actual !== 0) this.indicadores.push(this.indicador(g.nombre, actual, hist));
      if (actual !== 0 || hist.some(f => Number(f['saldo']) !== 0)) {
        this.series.push(this.serie(g.nombre, actual, hist, r.fechaCorte));
      }
    }
    const cuentasBanco = this.cuentas.filter(f => f['grupo'] === 'BANCOS');
    this.bancos = [...new Set(cuentasBanco.map(f => String(f['codigo_banco_contable'])))].map(c => {
      const filas = cuentasBanco.filter(f => f['codigo_banco_contable'] === c);
      return this.indicador(String(filas[0]['nombre_banco']), this.suma(filas),
        h.filter(f => f['grupo'] === 'BANCOS' && f['codigo'] === c));
    }).filter(i => i.actual !== 0);
    this.cajas = r.agencias.map(a => this.indicador(a.nombre_agencia,
      this.suma(this.cuentas.filter(f => f['grupo'] === 'CAJA' && Number(f['id_agencia']) === a.id_agencia)),
      h.filter(f => f['grupo'] === 'CAJA' && Number(f['id_agencia']) === a.id_agencia)))
      .filter(i => i.actual !== 0);
  }

  // Los saldos actuales omiten ceros; el comparativo conserva filas sin base.
  private prepararDisponibilidad(d: DisponibilidadDashboard | null): void {
    this.gruposDisponibilidad = [];
    this.agenciasDisponibilidad = [];
    this.escalaDisponibilidad = 1;
    if (!d) return;

    const sumar = (filas: CuentaDisponibilidadDashboard[]): number =>
      filas.reduce((s, f) => s + Math.round(Number(f.saldo ?? 0) * 100), 0) / 100;
    const anteriorCompleto = d.agencias.every(a => {
      const filas = d.cuentasComparativas.filter(c => c.id_agencia === a.id_agencia);
      return filas.length > 0 && filas.every(c => c.saldo != null);
    });
    const construir = (nombre: string, filtro: (c: CuentaDisponibilidadDashboard) => boolean,
      baseActual: boolean, baseAnterior: boolean): ComparativoDisponibilidad => {
      const actual = baseActual ? sumar(d.cuentas.filter(filtro)) : null;
      const anterior = baseAnterior ? sumar(d.cuentasComparativas.filter(filtro)) : null;
      return {
        nombre, actual, anterior,
        participacion: actual !== null && d.estado !== 'SIN_BASE' && d.total !== 0
          ? actual / d.total : null,
        variacion: actual !== null && anterior !== null && anterior !== 0
          ? (actual - anterior) / Math.abs(anterior) : null
      };
    };
    const grupos = [
      { codigo: '1105', nombre: 'Cajas' },
      { codigo: '1110', nombre: 'Bancos' },
      { codigo: '1115', nombre: 'Equivalentes al efectivo' },
      { codigo: '1120', nombre: 'Efectivo restringido' }
    ];
    this.gruposDisponibilidad = grupos.map(g => construir(g.nombre,
      c => c.codigo_cuenta.startsWith(g.codigo), d.estado !== 'SIN_BASE', anteriorCompleto));
    this.gruposDisponibilidad.push(construir('Otros del grupo 11',
      c => !grupos.some(g => c.codigo_cuenta.startsWith(g.codigo)),
      d.estado !== 'SIN_BASE', anteriorCompleto));
    this.agenciasDisponibilidad = d.agencias.map(a => {
      const filtro = (c: CuentaDisponibilidadDashboard) => c.id_agencia === a.id_agencia;
      const previas = d.cuentasComparativas.filter(filtro);
      const sinBase = d.alertas.some(t => t.startsWith(`Agencia ${a.codigo_agencia}: sin base`));
      return construir(a.codigo_agencia + ' — ' + a.nombre_agencia, filtro,
        !sinBase && (d.estado !== 'SIN_BASE' || d.alertas.length > 0),
        previas.length > 0 && previas.every(c => c.saldo != null));
    });
    this.escalaDisponibilidad = Math.max(1, ...this.gruposDisponibilidad.concat(this.agenciasDisponibilidad)
      .flatMap(f => [Math.abs(f.actual ?? 0), Math.abs(f.anterior ?? 0)]));
  }

  alturaDisponibilidad(valor: number | null): number {
    return Math.abs(valor ?? 0) / this.escalaDisponibilidad * 100;
  }

  escala(filas: Indicador[]): number {
    return Math.max(1, ...filas.flatMap(f => [Math.abs(f.actual), Math.abs(f.promedio ?? 0)]));
  }

  observacion(i: Indicador): string {
    if (i.minimo === null || i.maximo === null) return 'Sin referencia histórica.';
    if (i.actual > i.maximo) return 'Superior al máximo histórico.';
    if (i.actual < i.minimo) return 'Inferior al mínimo histórico.';
    return 'Dentro del rango histórico.';
  }
}
