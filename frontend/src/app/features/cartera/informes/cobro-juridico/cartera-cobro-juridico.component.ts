import { Component, inject, DestroyRef, ChangeDetectorRef, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { forkJoin, finalize, timeout } from 'rxjs';
import { CarteraCobroJuridicoApi } from './cartera-cobro-juridico.api';
import { Agencia, Corte, Resultado, Opcion } from './cartera-cobro-juridico.models';
import { total, resumenes, asociados, concentracion } from './cartera-cobro-juridico-resumen';
@Component({selector:'app-cartera-cobro-juridico',standalone:true,imports:[CommonModule,FormsModule],templateUrl:'./cartera-cobro-juridico.component.html',styleUrls:['./cartera-cobro-juridico.component.scss'], changeDetection: ChangeDetectionStrategy.Eager})
export class CarteraCobroJuridicoComponent {
  private api=inject(CarteraCobroJuridicoApi);
  private cdr = inject(ChangeDetectorRef);
  private destroy=inject(DestroyRef);
  agencias:Agencia[]=[]; cortes:Corte[]=[]; agencia:number|null=null; corte=''; modalidad='ACTUAL';
  estado="A"; juridico=""; edad=""; documento="";
  clasificacion=""; linea=""; garantia=""; clasificaciones:Opcion[]=[]; lineas:Opcion[]=[];
  zona=""; subzona=""; municipio=""; zonas:Opcion[]=[]; subzonas:Opcion[]=[]; municipios:Opcion[]=[];
  get subzonasDisponibles(){return this.subzonas.filter(o=>o.zona===this.zona);}
  cambiarZona(){this.subzona="";this.invalidar();}
  resultado:Resultado|null=null; ocupado=false; cargando=true; exportando=false; error='';
  global=total([]); bloques=resumenes([],true);
  get concentracion(){return concentracion(this.detalle);}
  get personas(){return asociados(this.resultado?.detalle??[],this.modalidad==='ACTUAL');}
  campos = ["codigo_agencia", "pagare", "documento", "asociado", "estado", "estado_juridico", "fecha_estado_juridico", "clasificacion", "descripcion_linea_credito", "tipo_garantia", "edad_de_mora", "edad_de_riesgo", "valor_desembolsado", "saldo_actual", "saldo_costas", "municipio", "zona", "subzona", "direccion", "telefono", "celular_uno", "correo"];
  get columnas(){return [...this.campos, ...(this.modalidad === "ACTUAL" ? ["codeudores", "bienes_codeudores"] : ["deterioro_capital", "deterioro_intereses", "deterioro_otros"])];}
  get detalle(){return this.resultado?.detalle??[];}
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
    this.estado='A'; this.juridico=''; this.edad=''; this.documento=''; this.modalidad = 'ACTUAL'; this.clasificacion=''; this.linea=''; this.garantia=''; this.zona=''; this.subzona=''; this.municipio='';
    this.invalidar();
  }

  invalidar(){this.resultado=null;this.error='';}
  consultar(){if(this.agencia===null||this.ocupado||this.cargando||this.exportando||(this.modalidad==='CORTE'&&!this.corte))return;this.invalidar();this.ocupado=true;
    this.api.consultar(this.corte,this.agencia,this.modalidad,this.clasificacion,this.linea,this.garantia,this.zona,this.subzona,this.municipio,this.estado,this.juridico,this.edad,this.documento).pipe(timeout(120000),takeUntilDestroyed(this.destroy),finalize(()=>{this.ocupado=false;this.cdr.markForCheck();})).subscribe({next:r=>{this.resultado=r;this.global=total(r.detalle,r.modalidad==='ACTUAL');this.bloques=resumenes(r.detalle,r.modalidad==='ACTUAL');this.cdr.markForCheck();},error:e=>this.error=e.error?.message??e.error?.mensaje??'No fue posible consultar cobro jurídico.'});}
  altura(n:number,filas:number[]){return n/Math.max(1,...filas)*100;}
  async excel(){const a=this.agencias.find(a=>a.id_agencia===this.agencia);if(!a||!this.resultado||this.exportando)return;this.exportando=true;try{const m=await import('./cartera-cobro-juridico-excel');await m.exportar(this.resultado,a);}catch{this.error='No fue posible generar el Excel.';}finally{this.exportando=false;this.cdr.markForCheck();}}
}
