import { CommonModule } from '@angular/common';
import { Component, ChangeDetectorRef, DestroyRef, inject, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize, timeout } from 'rxjs';
import { CuentasCompensatoriasApi } from './cuentas-compensatorias.api';
import { Agencia, Diario, Fila, Filtro, Respuesta } from './cuentas-compensatorias.models';

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './cuentas-compensatorias.component.html',
  styleUrl: './cuentas-compensatorias.component.scss'
})
export class CuentasCompensatoriasComponent implements OnInit {
  private readonly api = inject(CuentasCompensatoriasApi);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly destroy = inject(DestroyRef);
  agencias: Agencia[] = [];
  hoy = this.fechaLocal(new Date());
  filtro: Filtro = {
    idAgencia: 0,
    fechaInicial: this.hoy.slice(0, 7) + '-01',
    fechaFinal: this.hoy,
    grupo: 'TODAS',
    modalidad: 'RESUMIDO'
  };
  datos?: Respuesta;
  consultado?: Filtro;
  ocupado = false;
  cargandoAgencias = true;
  error = '';
  seleccionado?: Fila;
  serie: Diario[] = [];
  series: { nombre: string; color: string; puntos: string }[] = [];
  linea = '';
  promedioY = 0;
  bancos: { nombre: string; promedio: number; final: number }[] = [];
  escala = 1;

  private fechaLocal(d: Date): string {
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  }

  ngOnInit(): void {
    this.api.agencias().pipe(timeout(120000), takeUntilDestroyed(this.destroy),
      finalize(() => { this.cargandoAgencias = false; this.cdr.markForCheck(); })
    ).subscribe({
      next: agencias => { this.agencias = agencias; },
      error: e => { this.error = this.mensaje(e); }
    });
  }

  invalidar(): void {
    this.datos = undefined;
    this.consultado = undefined;
    this.seleccionado = undefined;
    this.error = '';
  }

  consultar(): void {
    if (this.ocupado || this.cargandoAgencias) return;
    this.invalidar();
    const f = { ...this.filtro };
    const dias = (Date.parse(f.fechaFinal) - Date.parse(f.fechaInicial)) / 86400000 + 1;
    if (!Number.isFinite(dias) || dias < 1 || dias > 366 || f.fechaFinal > this.hoy) {
      this.error = 'Seleccione un período válido de máximo 366 días, sin fechas futuras.';
      return;
    }
    this.ocupado = true;
    this.api.consultar(f).pipe(timeout(120000), takeUntilDestroyed(this.destroy),
      finalize(() => { this.ocupado = false; this.cdr.markForCheck(); })
    ).subscribe({
      next: datos => {
        this.datos = datos;
        this.consultado = f;
        this.prepararGraficos(datos);
      },
      error: e => { this.error = this.mensaje(e); }
    });
  }

  // La serie ya viene en la respuesta: abrir el detalle no repite la consulta HTTP.
  abrir(fila: Fila): void {
    if (!this.datos) return;
    const mapa = new Map<string, Diario>();
    for (const d of this.datos.diarios) {
      const coincide = this.datos.modalidad === 'DETALLADO'
        ? d.codigo_agencia === fila.codigo_agencia && d.id_catalogo_cuenta === fila.id_catalogo_cuenta
        : d.codigo_cuenta === fila.codigo_cuenta;
      if (!coincide) continue;
      const r = mapa.get(d.fecha) ?? { fecha: d.fecha, saldo_inicial: 0, debitos: 0, creditos: 0, saldo: 0 };
      r.debitos += Number(d.debitos);
      r.creditos += Number(d.creditos);
      r.saldo += Number(d.saldo);
      mapa.set(d.fecha, r);
    }
    this.serie = [...mapa.values()].sort((a, b) => a.fecha.localeCompare(b.fecha));
    for (let i = 0; i < this.serie.length; i++) {
      this.serie[i].saldo_inicial = i === 0 ? fila.saldo_inicial : this.serie[i - 1].saldo;
    }
    this.seleccionado = fila;
  }

  private prepararGraficos(datos: Respuesta): void {
    const valores = datos.evolucion.map(d => Number(d.saldo));
    const min = Math.min(0, ...valores);
    const max = Math.max(0, ...valores);
    const y = (v: number) => 190 - 170 * (v - min) / (max - min || 1);
    this.linea = valores.map((v, i) => `${20 + 960 * i / Math.max(1, valores.length - 1)},${y(v)}`).join(' ');
    this.promedioY = y(Number(datos.total.saldo_promedio));
    // Consolidar entradas y salidas por cuenta, sin clasificar comprobantes.
    const mapa = new Map<string, { nombre: string; promedio: number; final: number }>();
    const nombres: Record<string, string> = {
      '11101001002': 'Tarjetas',
      '11101001005': 'Corriente BRE-B',
      '11101001006': 'Banco República'
    };
    for (const f of datos.filas) {
      const b = mapa.get(f.codigo_cuenta) ?? {
        nombre: nombres[f.codigo_cuenta] ?? f.codigo_cuenta,
        promedio: 0,
        final: 0
      };
      b.promedio += Number(f.entradas);
      b.final += Number(f.salidas);
      mapa.set(f.codigo_cuenta, b);
    }
    this.bancos = [...mapa.values()];
    this.escala = Math.max(1, ...this.bancos.flatMap(b => [Math.abs(b.promedio), Math.abs(b.final)]));

    // Series consolidadas por código contable y fecha.
    const series = new Map<string, Map<string, number>>();
    for (const d of datos.diarios) {
      if (!d.codigo_cuenta) continue;
      const dias = series.get(d.codigo_cuenta) ?? new Map<string, number>();
      dias.set(d.fecha, (dias.get(d.fecha) ?? 0) + Number(d.saldo));
      series.set(d.codigo_cuenta, dias);
    }
    const todos = [...series.values()].flatMap(m => [...m.values()]);
    const minimo = Math.min(0, ...todos);
    const maximo = Math.max(0, ...todos);
    const colores: Record<string, string> = {
      '11101001002': '#1e6095',
      '11101001005': '#16a085',
      '11101001006': '#d99a36'
    };
    this.series = [...series].map(([codigo, dias]) => ({
      nombre: nombres[codigo] ?? codigo,
      color: colores[codigo] ?? '#64748b',
      puntos: datos.evolucion.map((d, i) => {
        const x = 20 + 960 * i / Math.max(1, datos.evolucion.length - 1);
        const y = 190 - 170 * ((dias.get(d.fecha) ?? 0) - minimo) / (maximo - minimo || 1);
        return `${x},${y}`;
      }).join(' ')
    }));
  }

  exportar(diarios: boolean): void {
    if (!this.consultado || this.ocupado) return;
    const f = { ...this.consultado };
    this.ocupado = true;
    this.error = '';
    this.api.exportar(f, diarios).pipe(timeout(120000), takeUntilDestroyed(this.destroy),
      finalize(() => { this.ocupado = false; this.cdr.markForCheck(); })
    ).subscribe({
      next: blob => {
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `${diarios ? 'cuentas_compensatorias_detalle' : 'cuentas_compensatorias'}_${f.fechaInicial}_${f.fechaFinal}.xlsx`;
        a.click();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
      },
      error: e => { this.error = this.mensaje(e); }
    });
  }

  private mensaje(e: any): string {
    return e?.error?.message || e?.error?.detail || (e?.name === 'TimeoutError'
      ? 'La operación superó el tiempo de espera.' : 'No fue posible completar la operación.');
  }
}
