import { CommonModule } from '@angular/common';
import { Component, ChangeDetectorRef, DestroyRef, inject, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize, timeout } from 'rxjs';
import { SaldosPromediosApi } from './saldos-promedios.api';
import { Agencia, Diario, Fila, Filtro, Respuesta } from './saldos-promedios.models';

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './saldos-promedios.component.html',
  styleUrl: './saldos-promedios.component.scss'
})
export class SaldosPromediosComponent implements OnInit {
  private readonly api = inject(SaldosPromediosApi);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly destroy = inject(DestroyRef);
  agencias: Agencia[] = [];
  hoy = this.fechaLocal(new Date());
  filtro: Filtro = {
    idAgencia: 0,
    fechaInicial: this.hoy.slice(0, 7) + '-01',
    fechaFinal: this.hoy,
    grupo: '11',
    modalidad: 'RESUMIDO'
  };
  datos?: Respuesta;
  consultado?: Filtro;
  ocupado = false;
  cargandoAgencias = true;
  error = '';
  seleccionado?: Fila;
  serie: Diario[] = [];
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
        : d.codigo_cuenta?.startsWith(fila.codigo_cuenta);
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
    const mapa = new Map<string, { nombre: string; suma: number; final: number }>();
    const nombres: Record<string, string> = { '11100504': 'Banco de Bogotá', '11100505': 'Banco Popular', '11100506': 'Davivienda', '11101001': 'Coopcentral' };
    for (const d of datos.diarios) {
      if (!d.codigo_cuenta?.startsWith('1110')) continue;
      const codigo = d.codigo_cuenta.slice(0, 8);
      const b = mapa.get(codigo) ?? { nombre: nombres[codigo] ?? codigo, suma: 0, final: 0 };
      b.suma += Number(d.saldo);
      if (d.fecha === datos.fechaFinal) b.final += Number(d.saldo);
      mapa.set(codigo, b);
    }
    this.bancos = [...mapa.values()].map(b => ({ nombre: b.nombre, promedio: b.suma / datos.total.dias, final: b.final }))
      .filter(b => b.promedio !== 0 || b.final !== 0);
    this.escala = Math.max(1, ...this.bancos.flatMap(b => [Math.abs(b.promedio), Math.abs(b.final)]));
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
        a.download = `${diarios ? 'saldos_diarios' : 'saldos_promedios'}_${f.fechaInicial}_${f.fechaFinal}.xlsx`;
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
