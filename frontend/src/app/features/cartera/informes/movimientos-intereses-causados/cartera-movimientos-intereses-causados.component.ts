import { Component, inject, DestroyRef, ChangeDetectorRef, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { forkJoin, finalize, timeout } from 'rxjs';
import { CarteraMovimientosInteresesCausadosApi } from './cartera-movimientos-intereses-causados.api';
import { Agencia, Resultado, Opcion } from './cartera-movimientos-intereses-causados.models';
import { total, resumenes, columnas } from './cartera-movimientos-intereses-causados-resumen';
@Component({selector:'app-cartera-movimientos-intereses-causados',standalone:true,imports:[CommonModule,FormsModule],templateUrl:'./cartera-movimientos-intereses-causados.component.html',styleUrls:['./cartera-movimientos-intereses-causados.component.scss'],changeDetection:ChangeDetectionStrategy.Eager})
export class CarteraMovimientosInteresesCausadosComponent {
  private api=inject(CarteraMovimientosInteresesCausadosApi);
  private cdr=inject(ChangeDetectorRef);
  private destroy=inject(DestroyRef);
  agencias:Agencia[]=[];
  opciones:Record<string,Opcion[]>={};
  agencia:number|null=null;
  desde=''; hasta=''; tipo=''; estado=''; clasificacion=''; linea=''; garantia=''; zona=''; subzona=''; municipio='';
  resultado:Resultado|null=null;
  ocupado=false; cargando=true; exportando=false; error='';
  global=total([]); bloques=resumenes([]); columnas=columnas;
  get subzonasDisponibles(){return (this.opciones['subzonas']??[]).filter(o=>o.zona===this.zona);}
  constructor(){this.cargarFiltros();}
  cargarFiltros(){
    this.cargando=true; this.error='';
    forkJoin({agencias:this.api.agencias(),filtros:this.api.filtros()}).pipe(timeout(30000),takeUntilDestroyed(this.destroy),finalize(()=>{this.cargando=false;this.cdr.markForCheck();})).subscribe({next:r=>{this.agencias=r.agencias;this.opciones=r.filtros;if(!r.agencias.length)this.error='No hay agencias autorizadas.';},error:e=>this.error=e.error?.message||e.error?.mensaje||'No fue posible cargar los filtros.'});
  }
  invalidar(){this.resultado=null;this.error='';}
  cambiarZona(){this.subzona='';this.invalidar();}
  limpiar(){this.agencia=null;this.desde=this.hasta=this.tipo=this.estado=this.clasificacion=this.linea=this.garantia=this.zona=this.subzona=this.municipio='';this.invalidar();}
  consultar(){
    if(this.agencia===null||this.ocupado||this.cargando||this.exportando)return;
    this.invalidar();
    if(!this.desde||!this.hasta||this.desde>this.hasta){this.error='Seleccione un período válido.';return;}
    this.ocupado=true;
    this.api.consultar({idAgencia:this.agencia,desde:this.desde,hasta:this.hasta,tipo:this.tipo,estado:this.estado,clasificacion:this.clasificacion,linea:this.linea,garantia:this.garantia,zona:this.zona,subzona:this.subzona,municipio:this.municipio}).pipe(timeout(120000),takeUntilDestroyed(this.destroy),finalize(()=>{this.ocupado=false;this.cdr.markForCheck();})).subscribe({next:r=>{this.resultado=r;this.global=total(r.detalle);this.bloques=resumenes(r.detalle);},error:e=>this.error=e.error?.message||e.error?.mensaje||'No fue posible consultar los movimientos.'});
  }
  altura(n:number,fs:{creditos:number;debito:number;credito:number}[],k:'debito'|'credito'){return n/Math.max(1,...fs.flatMap(f=>[f.debito,f.credito]))*100;}
  async excel(){const a=this.agencias.find(a=>a.id_agencia===this.agencia);if(!a||!this.resultado||this.exportando)return;this.exportando=true;try{const m=await import('./cartera-movimientos-intereses-causados-excel');await m.exportar(this.resultado,a);}catch{this.error='No fue posible generar el Excel.';}finally{this.exportando=false;this.cdr.markForCheck();}}
}
