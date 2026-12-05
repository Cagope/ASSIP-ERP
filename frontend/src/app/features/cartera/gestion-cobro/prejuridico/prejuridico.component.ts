import { Component, inject, DestroyRef, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize, forkJoin } from 'rxjs';
import { PrejuridicoApi } from './prejuridico.api';
import { Agencia, Abogado, Credito, Persona, Archivo, Seleccion } from './prejuridico.models';

@Component({
  selector: 'app-prejuridico', standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './prejuridico.component.html',
  styleUrls: ['./prejuridico.component.scss']
})
export class PrejuridicoComponent {
  private readonly api = inject(PrejuridicoApi);
  private readonly destroy = inject(DestroyRef);
  private readonly cdr = inject(ChangeDetectorRef);
  agencias: Agencia[] = [];
  abogados: Abogado[] = [];
  agencia: number | null = null;
  abogado: number | null = null;
  actuacion = '08';
  corte = new Intl.DateTimeFormat('en-CA', { timeZone: 'America/Bogota', year: 'numeric', month: '2-digit', day: '2-digit' }).format(new Date());
  plazo = '';
  buscar = '';
  estado = '';
  filas: Credito[] = [];
  seleccion = new Set<string>();
  archivos: Archivo[] = [];
  ocupado = false;
  error = '';
  mensaje = '';

  constructor() {
    this.ocupado = true;
    forkJoin({ agencias: this.api.agencias(), abogados: this.api.abogados() }).pipe(
      takeUntilDestroyed(this.destroy), finalize(() => this.terminar())
    ).subscribe({ next: datos => {
      this.agencias = datos.agencias;
      this.abogados = datos.abogados;
      if (this.agencias.length === 1) this.agencia = this.agencias[0].id_agencia;
      if (this.abogados.length === 1) this.abogado = this.abogados[0].id_abogado;
    }, error: e => this.fallo(e) });
  }
  private terminar(): void { this.ocupado = false; this.cdr.markForCheck(); }
  private fallo(e: any): void {
    this.error = e.error?.message || e.error?.mensaje || 'No fue posible confirmar la operación. Consulte antes de reintentar.';
  }
  invalidar(): void { this.filas = []; this.seleccion.clear(); this.mensaje = ''; this.error = ''; }
  consultar(): void {
    if (this.agencia === null || this.ocupado) return;
    this.invalidar();
    this.ocupado = true;
    this.api.consultar(this.corte, this.agencia, this.actuacion, this.buscar.trim()).pipe(
      takeUntilDestroyed(this.destroy), finalize(() => this.terminar())
    ).subscribe({ next: filas => this.filas = filas, error: e => this.fallo(e) });
  }
  personas(f: Credito): Persona[] {
    return this.actuacion === '08' ? [f] : Array.from(new Map([f, ...(f.codeudores || [])].map(p => [p.id_datos_personal, p])).values());
  }
  valido(f: Credito): boolean { return !f.alerta_calculo && f.total_vencido != null && f.total_obligacion != null; }
  clave(f: Credito, p: Persona): string { return `${f.id_cartera_credito}:${p.id_datos_personal}`; }
  get visibles(): Credito[] { return this.filas.filter(f => !this.estado || (this.estado === 'validos' ? this.valido(f) : !this.valido(f))); }
  get errores(): number { return this.filas.filter(f => !this.valido(f)).length; }
  marcar(f: Credito, p: Persona, valor: boolean): void {
    const clave = this.clave(f, p);
    if (valor && this.valido(f) && !p.gestionado_hoy) this.seleccion.add(clave);
    else this.seleccion.delete(clave);
  }
  marcarTodos(valor: boolean): void {
    this.visibles.forEach(f => this.personas(f).forEach(p => this.marcar(f, p, valor)));
  }
  get listo(): boolean {
    return !this.ocupado && this.agencia !== null && this.abogado !== null &&
      (this.actuacion === '08' || (this.plazo > this.corte && !!this.abogados.find(a => a.id_abogado === this.abogado)?.firma));
  }
  generar(fila?: Credito, persona?: Persona): void {
    if (!this.listo || this.agencia === null || this.abogado === null) return;
    const destinos: { f: Credito; p: Persona }[] = [];
    for (const f of this.filas) {
      for (const p of this.personas(f)) {
        if (this.valido(f) && !p.gestionado_hoy && (fila && persona ? f === fila && p === persona : this.seleccion.has(this.clave(f, p)))) destinos.push({ f, p });
      }
    }
    if (!destinos.length || !window.confirm(`¿Generar y registrar ${destinos.length} gestión(es)?`)) return;
    const seleccion: Seleccion[] = destinos.map(({ f, p }) => ({ credito: f.id_cartera_credito, persona: p.id_datos_personal, pagare: f.pagare }));
    this.ocupado = true;
    this.error = ''; this.mensaje = ''; this.archivos = [];
    this.api.generar({ idAgencia: this.agencia, idAbogado: this.abogado, actuacion: this.actuacion, corte: this.corte, plazo: this.actuacion === '05' ? this.plazo : null, seleccion }, !!fila).pipe(
      takeUntilDestroyed(this.destroy), finalize(() => this.terminar())
    ).subscribe({ next: r => {
      this.archivos = r.archivos;
      destinos.forEach(({ f, p }) => { p.gestionado_hoy = true; this.seleccion.delete(this.clave(f, p)); });
      this.mensaje = `${r.cantidad} gestiones registradas en ${r.creditos} créditos.`;
      this.archivos.forEach(a => this.descargar(a));
    }, error: e => this.fallo(e) });
  }
  descargar(a: Archivo): void {
    try {
      const bytes = Uint8Array.from(atob(a.contenido), c => c.charCodeAt(0));
      const url = URL.createObjectURL(new Blob([bytes], { type: a.tipoContenido }));
      const enlace = document.createElement('a');
      enlace.href = url; enlace.download = a.nombre;
      document.body.appendChild(enlace); enlace.click(); enlace.remove();
      setTimeout(() => URL.revokeObjectURL(url), 30000);
    } catch { this.error = 'No fue posible descargar ' + a.nombre; }
  }
}
