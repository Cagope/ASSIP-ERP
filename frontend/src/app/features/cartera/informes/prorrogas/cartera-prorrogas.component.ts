import { Component, inject, DestroyRef, ChangeDetectorRef, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { forkJoin, finalize, timeout } from 'rxjs';
import { CarteraProrrogasApi } from './cartera-prorrogas.api';
import { Agencia, Corte, Resultado, Opcion } from './cartera-prorrogas.models';
import { total, resumenes, comparar, comparativos } from './cartera-prorrogas-resumen';
@Component({selector:'app-cartera-prorrogas',standalone:true,imports:[CommonModule,FormsModule],templateUrl:'./cartera-prorrogas.component.html',styleUrls:['./cartera-prorrogas.component.scss'], changeDetection: ChangeDetectionStrategy.Eager})
export class CarteraProrrogasComponent {
  private api=inject(CarteraProrrogasApi);
  private cdr = inject(ChangeDetectorRef);
  private destroy=inject(DestroyRef);
  agencias:Agencia[]=[];  agencia:number|null=null; desde=''; hasta=''; modalidad='REALIZADAS'; estado=''; cantidad=0;
  clasificacion=""; linea=""; garantia=""; clasificaciones:Opcion[]=[]; lineas:Opcion[]=[];
  zona=""; subzona=""; municipio=""; zonas:Opcion[]=[]; subzonas:Opcion[]=[]; municipios:Opcion[]=[];
  get subzonasDisponibles(){return this.subzonas.filter(o=>o.zona===this.zona);}
  cambiarZona(){this.subzona="";this.invalidar();}
  resultado:Resultado|null=null; ocupado=false; cargando=true; exportando=false; error='';
  comparacion=comparar([]); comparativos=comparativos([]);
  global=total([],false); bloques=resumenes([],false);
  get actual(){return this.modalidad==='CREDITOS';}
  constructor() {
    this.cargarFiltros();
  }

  cargarFiltros(): void {
    this.cargando = true;
    this.error = '';
    forkJoin({ agencias: this.api.agencias(), filtros: this.api.filtros() })
      .pipe(timeout(30000), takeUntilDestroyed(this.destroy), finalize(() => {
        this.cargando = false;
        this.cdr.markForCheck();
      }))
      .subscribe({
        next: r => {
          this.agencias = r.agencias; this.clasificaciones=r.filtros.clasificaciones; this.lineas=r.filtros.lineas; this.zonas=r.filtros.zonas; this.subzonas=r.filtros.subzonas; this.municipios=r.filtros.municipios;
          if (!this.agencias.length) this.error = 'No hay agencias autorizadas.';
          this.cdr.markForCheck();
        },
        error: e => {
          this.error = e.error?.message || e.error?.mensaje || 'No fue posible cargar agencias y filtros. Reintente.';
          this.cdr.markForCheck();
        }
      });
  }

  limpiar(): void {
    this.agencia = null;
    this.desde=''; this.hasta=''; this.estado=''; this.cantidad=0;
    this.modalidad = 'REALIZADAS'; this.clasificacion=''; this.linea=''; this.garantia=''; this.zona=''; this.subzona=''; this.municipio='';
    this.invalidar();
  }

  invalidar(){this.resultado=null;this.error='';}
  consultar(){if(this.agencia===null||this.ocupado||this.cargando||this.exportando||(!this.actual&&(!this.desde||!this.hasta||this.desde>this.hasta)))return;this.invalidar();this.ocupado=true;
    this.api.consultar(this.desde,this.hasta,this.agencia,this.modalidad,this.clasificacion,this.linea,this.garantia,this.zona,this.estado,this.cantidad ?? 0).pipe(timeout(120000),takeUntilDestroyed(this.destroy),finalize(()=>{this.ocupado=false;this.cdr.markForCheck();})).subscribe({next:r=>{this.resultado=r;this.global=total(r.detalle,this.actual);this.bloques=resumenes(r.detalle,this.actual);
      if(this.actual){this.comparacion=comparar(r.universo);this.comparativos=comparativos(r.universo);this.bloques=this.bloques.filter(b=>b.titulo==='CANTIDAD PRORROGAS');}this.cdr.markForCheck();},error:e=>this.error=e.error?.message??e.error?.mensaje??'No fue posible consultar prórrogas de cartera.'});}
  altura(n:number,filas:{prorrogas:number;creditos:number}[]){return n/Math.max(1,...filas.map(f=>Math.max(f.prorrogas,f.creditos)))*100;}
  async excel(){const a=this.agencias.find(a=>a.id_agencia===this.agencia);if(!a||!this.resultado||this.exportando)return;this.exportando=true;try{const m=await import('./cartera-prorrogas-excel');await m.exportar(this.resultado,a);}catch{this.error='No fue posible generar el Excel.';}finally{this.exportando=false;this.cdr.markForCheck();}}
}
