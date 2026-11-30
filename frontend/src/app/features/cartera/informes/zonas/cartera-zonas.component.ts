import { Component, inject, DestroyRef, ChangeDetectorRef, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { forkJoin, finalize, timeout } from 'rxjs';
import { CarteraZonasApi } from './cartera-zonas.api';
import { Agencia, Corte, Resultado, Opcion } from './cartera-zonas.models';
import { total, resumenes } from './cartera-zonas-resumen';
@Component({selector:'app-cartera-zonas',standalone:true,imports:[CommonModule,FormsModule],templateUrl:'./cartera-zonas.component.html',styleUrls:['./cartera-zonas.component.scss'], changeDetection: ChangeDetectionStrategy.Eager})
export class CarteraZonasComponent {
  private api=inject(CarteraZonasApi);
  private cdr = inject(ChangeDetectorRef);
  private destroy=inject(DestroyRef);
  agencias:Agencia[]=[]; cortes:Corte[]=[]; agencia:number|null=null; corte=''; modalidad='ACTUAL';
  clasificacion=""; linea=""; garantia=""; clasificaciones:Opcion[]=[]; lineas:Opcion[]=[];
  zona=""; subzona=""; municipio=""; zonas:Opcion[]=[]; subzonas:Opcion[]=[]; municipios:Opcion[]=[];
  get subzonasDisponibles(){return this.subzonas.filter(o=>o.zona===this.zona);}
  cambiarZona(){this.subzona="";this.invalidar();}
  resultado:Resultado|null=null; ocupado=false; cargando=true; exportando=false; error='';
  global=total([]); bloques=resumenes([]);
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
    this.api.consultar(this.corte,this.agencia,this.modalidad,this.clasificacion,this.linea,this.garantia,this.zona,this.subzona,this.municipio).pipe(timeout(120000),takeUntilDestroyed(this.destroy),finalize(()=>{this.ocupado=false;this.cdr.markForCheck();})).subscribe({next:r=>{this.resultado=r;this.global=total(r.detalle);this.bloques=resumenes(r.detalle);this.cdr.markForCheck();},error:e=>this.error=e.error?.message??e.error?.mensaje??'No fue posible consultar cartera por zonas y subzonas.'});}
  altura(n:number,filas:{saldo:number}[]){return n/Math.max(1,...filas.map(f=>f.saldo))*100;}
  async excel(){const a=this.agencias.find(a=>a.id_agencia===this.agencia);if(!a||!this.resultado||this.exportando)return;this.exportando=true;try{const m=await import('./cartera-zonas-excel');await m.exportar(this.resultado,a);}catch{this.error='No fue posible generar el Excel.';}finally{this.exportando=false;this.cdr.markForCheck();}}
}
