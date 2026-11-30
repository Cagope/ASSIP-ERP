import { Component, inject, DestroyRef, ChangeDetectorRef, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { forkJoin, finalize, timeout } from 'rxjs';
import { CarteraRecuperacionApi } from './cartera-recuperacion.api';
import { Agencia, Filtros, Resultado } from './cartera-recuperacion.models';
import { total, resumenes, Bloque, Resumen } from './cartera-recuperacion-resumen';
@Component({selector:'app-cartera-recuperacion', standalone:true, imports:[CommonModule,FormsModule],
  templateUrl:'./cartera-recuperacion.component.html', styleUrls:['./cartera-recuperacion.component.scss'], changeDetection:ChangeDetectionStrategy.Eager})
export class CarteraRecuperacionComponent {
  private api=inject(CarteraRecuperacionApi);
  private destroy=inject(DestroyRef);
  private cdr=inject(ChangeDetectorRef);
  agencias: Agencia[]=[];
  filtros: Filtros={clasificaciones:[],lineas:[]};
  agencia: number|null=null;
  desde=''; hasta=''; clasificacion=''; linea=''; garantia='';
  resultado: Resultado|null=null;
  global: Resumen|null=null;
  bloques: Bloque[]=[];
  cargando=false; ocupado=false; exportando=false; error='';
  constructor(){ this.cargarFiltros(); }
  cargarFiltros(){
    this.cargando=true; this.error='';
    forkJoin({agencias:this.api.agencias(),filtros:this.api.filtros()}).pipe(timeout(30000),takeUntilDestroyed(this.destroy),finalize(()=>{this.cargando=false;this.cdr.markForCheck();})).subscribe({
      next:r=>{this.agencias=r.agencias;this.filtros=r.filtros;if(!r.agencias.length)this.error='No hay agencias autorizadas.';this.cdr.markForCheck();},
      error:e=>{this.error=e.error?.message||e.error?.mensaje||'No fue posible cargar los filtros.';this.cdr.markForCheck();}
    });
  }
  invalidar(){this.resultado=null;this.global=null;this.bloques=[];this.error='';}
  limpiar(){this.agencia=null;this.desde='';this.hasta='';this.clasificacion='';this.linea='';this.garantia='';this.invalidar();}
  consultar(){
    if(this.agencia===null||!this.desde||!this.hasta||this.ocupado)return;
    this.invalidar();
    if(this.hasta<this.desde||this.desde.slice(0,4)!==this.hasta.slice(0,4)){this.error='Seleccione un intervalo válido dentro del mismo año.';return;}
    this.ocupado=true;
    this.api.consultar(this.desde,this.hasta,this.agencia,this.clasificacion,this.linea,this.garantia).pipe(timeout(120000),takeUntilDestroyed(this.destroy),finalize(()=>{this.ocupado=false;this.cdr.markForCheck();})).subscribe({
      next:r=>{this.resultado=r;this.global=total(r);this.bloques=resumenes(r);this.cdr.markForCheck();},
      error:e=>{this.error=e.error?.message||e.error?.mensaje||'No fue posible consultar la recuperación.';this.cdr.markForCheck();}
    });
  }
  altura(n:number,b:Bloque){return 100*Math.abs(n)/Math.max(1,...b.filas.flatMap(x=>[Math.abs(x.valor),Math.abs(x.referencia)]));}
  async excel(){
    const a=this.agencias.find(x=>x.id_agencia===this.agencia);if(!a||!this.resultado||this.exportando)return;
    this.exportando=true;
    try{const m=await import('./cartera-recuperacion-excel');await m.exportar(this.resultado,a);}catch{this.error='No fue posible generar el Excel.';}finally{this.exportando=false;this.cdr.markForCheck();}
  }
}
