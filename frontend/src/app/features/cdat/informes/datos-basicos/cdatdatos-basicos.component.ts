import { Component, OnInit, inject, ChangeDetectorRef, DestroyRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { finalize, timeout, firstValueFrom } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { CdatDatosBasicosApi } from './cdatdatos-basicos.api';
import { Agencia, Estado, Resultado, resumen } from './cdatdatos-basicos.models';
import { descargar, exportar } from './cdatdatos-basicos.excel';

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './cdatdatos-basicos.component.html',
  styleUrls: ['./cdatdatos-basicos.component.scss']
})
export class CdatDatosBasicosComponent implements OnInit {
  private api = inject(CdatDatosBasicosApi);
  private cdr = inject(ChangeDetectorRef);
  private destroy = inject(DestroyRef);
  agencias: Agencia[] = [];
  agencia: number | null = null;
  estado: Estado = 'A';
  fuente = 'ACTUAL';
  periodo = '';
  comparar = true;
  periodos: {anio:number;mes:number}[] = [];
  get comparativo() {
    const h=this.resultado?.historia ?? [];
    const anio=this.resultado?.solicitud.anio ?? h[h.length-1]?.anio;
    return h.filter(x=>x.anio===anio).flatMap(x=>{const anterior=h.find(y=>y.anio===x.anio-1 && y.mes===x.mes);return anterior?[{actual:x,anterior}]:[];});
  }
  get saldosHistoricos() { return this.resultado?.historia.map(h=>h.saldo) ?? []; }
  get grupos() {
    const filas = this.resultado?.detalle ?? [];
    const campos = ['codigo_agencia','nombre_amortizacion','plazo_meses','tasa_nominal_anual'] as const;
    return campos.map((campo,i) => ({titulo:['Por agencia','Por amortización','Por plazo (meses)','Por tasa nominal anual'][i], filas:[...new Set(filas.map(f=>String(f[campo] ?? 'NO DISPONIBLE')))].sort().map(k=>({label:k,...resumen(filas.filter(f=>String(f[campo] ?? 'NO DISPONIBLE')===k))}))}));
  }
  altura(v:number, valores:number[]) { return Math.max(0,v) / Math.max(1,...valores) * 100; }
  cargarPeriodos() {
    this.invalidar(); this.periodo=''; this.periodos=[];
    if(this.fuente !== 'CIERRE') return;
    this.ocupado=true;
    this.api.periodos(this.agencia).pipe(timeout(30000),takeUntilDestroyed(this.destroy),finalize(()=>this.terminar())).subscribe({next:p=>{this.periodos=p; if(p.length) this.periodo=`${p[0].anio}-${p[0].mes}`;},error:e=>this.fallo(e)});
  }
  resultado: Resultado | null = null;
  totales = resumen([]);
  ocupado = false;
  listo = false;
  error = '';

  ngOnInit() { this.cargarAgencias(); }
  cargarAgencias() {
    this.ocupado = true;
    this.error = '';
    this.api.agencias().pipe(timeout(30000), takeUntilDestroyed(this.destroy), finalize(() => this.terminar()))
      .subscribe({ next: a => { this.agencias = a; this.listo = a.length > 0; if (!this.listo) this.error = 'No hay agencias autorizadas.'; }, error: e => this.fallo(e) });
  }
  private terminar() {
    this.ocupado = false;
    this.cdr.markForCheck();
  }
  private fallo(e: any) {
    this.error = e?.error?.message || (e?.name === 'TimeoutError' ? 'El servidor no respondió a tiempo.' : 'No fue posible completar la operación.');
    this.cdr.markForCheck();
  }
  invalidar() {
    this.resultado = null;
    this.totales = resumen([]);
    this.error = '';
  }
  limpiar() {
    this.agencia = null;
    this.estado = 'A';
    this.fuente = 'ACTUAL'; this.periodo='';
    this.invalidar();
    if (!this.listo) this.cargarAgencias();
  }
  consultar() {
    if (this.ocupado || !this.listo) return;
    this.invalidar();
    this.ocupado = true;
    this.api.consultar({ idAgencia: this.agencia, estado: this.estado, fuente:this.fuente, anio:this.periodo?Number(this.periodo.split("-")[0]):null, mes:this.periodo?Number(this.periodo.split("-")[1]):null, comparar:this.comparar })
      .pipe(timeout(60000), takeUntilDestroyed(this.destroy), finalize(() => this.terminar()))
      .subscribe({ next: r => { this.resultado = r; this.totales = resumen(r.detalle); }, error: e => this.fallo(e) });
  }
  async excel() {
    if (!this.resultado || this.ocupado) return;
    this.ocupado = true;
    this.error = '';
    try {
      const resultado = this.resultado;
      await exportar(resultado, this.agencias);
      try {
        await firstValueFrom(this.api.auditoriaExcel(resultado.solicitud).pipe(
          timeout(60000), takeUntilDestroyed(this.destroy)
        ));
      } catch {
        this.error = 'Excel generado, pero no fue posible registrar su auditoría.';
      }
    }
    catch (e) { this.fallo(e); }
    finally { this.terminar(); }
  }
  pdf() {
    if (!this.resultado || this.ocupado) return;
    this.ocupado = true;
    this.error = '';
    this.api.pdf(this.resultado.solicitud).pipe(timeout(120000), takeUntilDestroyed(this.destroy), finalize(() => this.terminar()))
      .subscribe({ next: b => descargar(b, 'DATOS_BASICOS_CDAT.pdf'), error: e => this.fallo(e) });
  }
}
