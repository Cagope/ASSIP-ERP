import { Component, OnInit, inject, ChangeDetectionStrategy, ChangeDetectorRef, DestroyRef } from '@angular/core';
import { finalize, forkJoin, timeout, firstValueFrom } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { CausacionMensualInteresesApi } from './cdatcausacion-mensual-intereses.api';
import { Agencia, Periodo, Resultado, total } from './cdatcausacion-mensual-intereses.models';
import { descargar, exportar } from './cdatcausacion-mensual-intereses.excel';
@Component({standalone:true, changeDetection: ChangeDetectionStrategy.Eager, imports:[CommonModule,FormsModule], templateUrl:'./cdatcausacion-mensual-intereses.component.html', styleUrls:['./cdatcausacion-mensual-intereses.component.scss']})
export class CausacionMensualInteresesComponent implements OnInit {
  private api=inject(CausacionMensualInteresesApi);
  private cdr = inject(ChangeDetectorRef);
  private destroy = inject(DestroyRef);
  agencias: Agencia[]=[];
  periodos: Periodo[]=[];
  agencia: number|null=null;
  anio: number|null=null;
  mes: number|null=null;
  resultado: Resultado|null=null;
  ocupado=false;
  error='';
  nombres=['Enero','Febrero','Marzo','Abril','Mayo','Junio','Julio','Agosto','Septiembre','Octubre','Noviembre','Diciembre'];
  get anios() { return [...new Set(this.periodos.map(p=>p.anio))]; }
  get meses() { return this.periodos.filter(p=>p.anio===this.anio).map(p=>p.mes); }
  get pendientes() {
    return (this.resultado?.cobertura ?? []).filter(a => !a.generado);
  }
  get generadas() {
    return (this.resultado?.cobertura ?? []).filter(a => a.generado);
  }
  get totales() { return total(this.resultado?.detalle ?? []); }
  ngOnInit() {
    this.ocupado = true;
    forkJoin({ agencias: this.api.agencias(), periodos: this.api.periodos(null) })
      .pipe(timeout(30000), takeUntilDestroyed(this.destroy), finalize(() => this.terminar()))
      .subscribe({
        next: ({ agencias, periodos }) => {
          this.agencias = agencias;
          this.periodos = periodos;
        },
        error: e => this.fallo(e)
      });
  }
  private terminar() {
    this.ocupado = false;
    this.cdr.markForCheck();
  }
  fallo(e: any) { this.error=e?.error?.message || (e?.name === 'TimeoutError' ? 'El servidor no respondió en 30 segundos.' : 'No fue posible completar la operación.'); this.terminar(); }
  cargarPeriodos() {
    this.resultado=null; this.anio=null; this.mes=null; this.periodos=[]; this.error=''; this.ocupado=true;
    this.api.periodos(this.agencia)
      .pipe(timeout(30000), takeUntilDestroyed(this.destroy), finalize(() => this.terminar()))
      .subscribe({ next: p => this.periodos = p, error: e => this.fallo(e) });
  }
  cambiarAnio() { this.mes=null; this.resultado=null; }
  consultar() {
    if(this.anio===null || this.mes===null)return;
    this.ocupado=true; this.error=''; this.resultado=null;
    this.api.consultar({idAgencia:this.agencia,anio:this.anio,mes:this.mes}).pipe(timeout(60000), takeUntilDestroyed(this.destroy), finalize(() => this.terminar()))
      .subscribe({next:r=>this.resultado=r,error:e=>this.fallo(e)});
  }
  limpiar() { this.agencia=null; this.cargarPeriodos(); }
  async excel() {
    const resultado = this.resultado;
    if (!resultado || this.ocupado) return;
    this.ocupado = true;
    this.error = '';
    try {
      await exportar(resultado);
      try {
        await firstValueFrom(this.api.auditarExcel(resultado.solicitud)
          .pipe(timeout(60000), takeUntilDestroyed(this.destroy)));
      } catch {
        this.error = 'Excel generado, pero no fue posible registrar la auditoría.';
      }
    } catch (e) {
      this.fallo(e);
    } finally {
      this.terminar();
    }
  }
  pdf() { if(!this.resultado)return; this.ocupado=true; this.api.pdf(this.resultado.solicitud).pipe(timeout(60000), takeUntilDestroyed(this.destroy), finalize(() => this.terminar()))
      .subscribe({next:b=>descargar(b,'CAUSACION_MENSUAL_CDAT.pdf'),error:e=>this.fallo(e)}); }
}
