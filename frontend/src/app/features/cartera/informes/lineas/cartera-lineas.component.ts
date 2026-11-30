import { Component, inject, DestroyRef, ChangeDetectorRef, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { forkJoin, finalize, timeout } from 'rxjs';
import { CarteraLineasApi } from './cartera-lineas.api';
import { Agencia, Corte, Resultado, Opcion } from './cartera-lineas.models';
import { total, resumenes } from './cartera-lineas-resumen';
@Component({selector:'app-cartera-lineas',standalone:true,imports:[CommonModule,FormsModule],templateUrl:'./cartera-lineas.component.html',styleUrls:['./cartera-lineas.component.scss'], changeDetection: ChangeDetectionStrategy.Eager})
export class CarteraLineasComponent {
  private api=inject(CarteraLineasApi);
  private cdr = inject(ChangeDetectorRef);
  private destroy=inject(DestroyRef);
  agencias:Agencia[]=[]; cortes:Corte[]=[]; agencia:number|null=null; corte=''; modalidad='ACTUAL';
  clasificacion=""; linea=""; garantia=""; clasificaciones:Opcion[]=[]; lineas:Opcion[]=[];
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
          this.agencias = r.agencias; this.clasificaciones=r.filtros.clasificaciones; this.lineas=r.filtros.lineas;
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
    this.modalidad = 'ACTUAL'; this.clasificacion=''; this.linea=''; this.garantia='';
    this.invalidar();
  }

  invalidar(){this.resultado=null;this.error='';}
  consultar(){if(this.agencia===null||this.ocupado||this.cargando||this.exportando||(this.modalidad==='CORTE'&&!this.corte))return;this.invalidar();this.ocupado=true;
    this.api.consultar(this.corte,this.agencia,this.modalidad,this.clasificacion,this.linea,this.garantia).pipe(timeout(120000),takeUntilDestroyed(this.destroy),finalize(()=>{this.ocupado=false;this.cdr.markForCheck();})).subscribe({next:r=>{this.resultado=r;this.global=total(r.detalle);this.bloques=resumenes(r.detalle);this.cdr.markForCheck();},error:e=>this.error=e.error?.message??e.error?.mensaje??'No fue posible consultar cartera por líneas.'});}
  altura(n:number,filas:{saldo:number}[]){return n/Math.max(1,...filas.map(f=>f.saldo))*100;}
  async excel(){const a=this.agencias.find(a=>a.id_agencia===this.agencia);if(!a||!this.resultado||this.exportando)return;this.exportando=true;try{const m=await import('./cartera-lineas-excel');await m.exportar(this.resultado,a);}catch{this.error='No fue posible generar el Excel.';}finally{this.exportando=false;this.cdr.markForCheck();}}
}
