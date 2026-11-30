import { Component, inject, DestroyRef, ChangeDetectorRef, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { forkJoin, finalize, timeout } from 'rxjs';
import { CarteraSegurosInformeApi } from './cartera-seguros-informe.api';
import { Agencia, Corte, Resultado, Opcion } from './cartera-seguros-informe.models';
import { total, resumenes, pendientes, asociados, extraprimas, estados } from './cartera-seguros-informe-resumen';
@Component({selector:'app-cartera-seguros-informe',standalone:true,imports:[CommonModule,FormsModule],templateUrl:'./cartera-seguros-informe.component.html',styleUrls:['./cartera-seguros-informe.component.scss'], changeDetection: ChangeDetectionStrategy.Eager})
export class CarteraSegurosInformeComponent {
  private api=inject(CarteraSegurosInformeApi);
  private cdr = inject(ChangeDetectorRef);
  private destroy=inject(DestroyRef);
  agencias:Agencia[]=[]; cortes:Corte[]=[]; agencia:number|null=null; corte=''; modalidad='ACTUAL';
  clasificacion=""; linea=""; garantia=""; clasificaciones:Opcion[]=[]; lineas:Opcion[]=[];
  zona=""; subzona=""; municipio=""; zonas:Opcion[]=[]; subzonas:Opcion[]=[]; municipios:Opcion[]=[];
  get subzonasDisponibles(){return this.subzonas.filter(o=>o.zona===this.zona);}
  cambiarZona(){this.subzona="";this.invalidar();}
  resultado:Resultado|null=null; ocupado=false; cargando=true; exportando=false; error='';
  global=total([]); bloques=resumenes([],true);
  get porEstado(){return estados(this.resultado?.detalle??[]);}
  get saldos(){return pendientes(this.resultado?.detalle??[]);}
  get personas(){return asociados(this.resultado?.detalle??[],this.modalidad==='ACTUAL');}
  get primas(){return extraprimas(this.resultado?.detalle??[]);}
  get detalle(){return (this.resultado?.detalle??[]).filter(f=>Number(f['saldo_seguro'])!==0 || (this.modalidad==='ACTUAL' && f['configuracion']!=='SIN CONFIGURACION'));}
  constructor() {
    this.cargarFiltros();
  }

  cargarFiltros(): void {
    this.cargando = true;
    this.error = '';
    forkJoin({ agencias: this.api.agencias(), cortes: this.api.cortes(), filtros: this.api.filtros() })
      .pipe(timeout(30000), takeUntilDestroyed(this.destroy), finalize(() => {
        this.cargando = false;
        this.cdr.markForCheck();
      }))
      .subscribe({
        next: r => {
          this.agencias = r.agencias; this.clasificaciones=r.filtros.clasificaciones; this.lineas=r.filtros.lineas; this.zonas=r.filtros.zonas; this.subzonas=r.filtros.subzonas; this.municipios=r.filtros.municipios;
          this.cortes = [...r.cortes].sort((a, b) => b.fecha_corte.localeCompare(a.fecha_corte));
          if (!this.agencias.length) this.error = 'No hay agencias autorizadas.';
          this.cdr.markForCheck();
        },
        error: e => {
          this.error = e.error?.message || e.error?.mensaje || 'No fue posible cargar agencias y cortes. Reintente.';
          this.cdr.markForCheck();
        }
      });
  }

  limpiar(): void {
    this.agencia = null;
    this.corte = '';
    this.modalidad = 'ACTUAL'; this.clasificacion=''; this.linea=''; this.garantia=''; this.zona=''; this.subzona=''; this.municipio='';
    this.invalidar();
  }

  invalidar(){this.resultado=null;this.error='';}
  consultar(){if(this.agencia===null||this.ocupado||this.cargando||this.exportando||(this.modalidad==='CORTE'&&!this.corte))return;this.invalidar();this.ocupado=true;
    this.api.consultar(this.corte,this.agencia,this.modalidad,this.clasificacion,this.linea,this.garantia,this.zona,this.subzona,this.municipio).pipe(timeout(120000),takeUntilDestroyed(this.destroy),finalize(()=>{this.ocupado=false;this.cdr.markForCheck();})).subscribe({next:r=>{this.resultado=r;this.global=total(r.detalle,r.modalidad==='ACTUAL');this.bloques=resumenes(r.detalle,r.modalidad==='ACTUAL');this.cdr.markForCheck();},error:e=>this.error=e.error?.message??e.error?.mensaje??'No fue posible consultar seguros de cartera.'});}
  altura(n:number,filas:number[]){return n/Math.max(1,...filas)*100;}
  async excel(){const a=this.agencias.find(a=>a.id_agencia===this.agencia);if(!a||!this.resultado||this.exportando)return;this.exportando=true;try{const m=await import('./cartera-seguros-informe-excel');await m.exportar(this.resultado,a);}catch{this.error='No fue posible generar el Excel.';}finally{this.exportando=false;this.cdr.markForCheck();}}
}
