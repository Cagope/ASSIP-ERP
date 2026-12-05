import { Component, ChangeDetectionStrategy, inject, DestroyRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize, firstValueFrom } from 'rxjs';
import { InteresesRetencionApi } from './cdatintereses-retencion.api';
import { Agencia, Solicitud, Resultado, campos, etiquetas, Grupo, Campo } from './cdatintereses-retencion.models';
import { bloques, detalle, total, titulares } from './cdatintereses-retencion.resumen';
import { exportar, descargar } from './cdatintereses-retencion.excel';
@Component({selector:'app-intereses-retencion',standalone:true,imports:[CommonModule,FormsModule],templateUrl:'./cdatintereses-retencion.component.html',styleUrls:['./cdatintereses-retencion.component.scss'],changeDetection:ChangeDetectionStrategy.Eager})
export class InteresesRetencionComponent {
  private api=inject(InteresesRetencionApi);
  private destroy=inject(DestroyRef);
  agencias: Agencia[]=[];
  filtros: Solicitud={desde:'',hasta:'',idAgencia:null,comparar:true};
  resultado: Resultado|null=null;
  campos=campos; etiquetas=etiquetas;
  global=total([]); bloques: ReturnType<typeof bloques>=[]; detalle: ReturnType<typeof detalle>=[];
  titulares: ReturnType<typeof titulares>=[];
  cargando=false; exportando=false; error=''; listo=false;
  concepto: Campo='causado';
  constructor(){this.api.agencias().pipe(takeUntilDestroyed(this.destroy)).subscribe({next:a=>{this.agencias=a;this.listo=a.length>0;},error:()=>this.error='No fue posible cargar las agencias.'});}
  invalidar(){this.resultado=null;this.error='';}
  limpiar(){this.filtros={desde:'',hasta:'',idAgencia:null,comparar:true};this.invalidar();}
  consultar(){
    this.invalidar();
    if(!this.filtros.desde||!this.filtros.hasta||this.filtros.desde>this.filtros.hasta){this.error='Seleccione un rango válido.';return;}
    this.cargando=true;
    this.api.consultar({...this.filtros}).pipe(takeUntilDestroyed(this.destroy),finalize(()=>this.cargando=false)).subscribe({next:r=>{this.resultado=r;this.global=total(r.actual);this.bloques=bloques(r);this.detalle=detalle(r.actual);this.titulares=titulares(r.actual);},error:e=>this.error=e.error?.message||'No fue posible consultar.'});
  }
  escala(filas: (Grupo & {anterior:Grupo})[]) {
    return filas.reduce((max,x)=>Math.max(max,Math.abs(x[this.concepto]),Math.abs(x.anterior[this.concepto])),1);
  }
  altura(valor:number,escala:number) { return 50*Math.abs(valor)/escala; }
  async excel() {
    const resultado = this.resultado;
    if (!resultado || this.exportando) return;

    this.exportando = true;
    this.error = '';
    try {
      const agencia = this.agencias.find(
        a => a.id_agencia === resultado.solicitud.idAgencia
      )?.nombre_agencia || 'TODAS AUTORIZADAS';

      await exportar(resultado, agencia);
      try {
        await firstValueFrom(this.api.auditarExcel(resultado.solicitud));
      } catch {
        this.error = 'Excel generado, pero no fue posible registrar su auditoría.';
      }
    } catch {
      this.error = 'No fue posible exportar Excel.';
    } finally {
      this.exportando = false;
    }
  }
  async pdf(){if(!this.resultado)return;this.exportando=true;try{descargar(await firstValueFrom(this.api.pdf(this.resultado.solicitud)),'INTERESES_RETENCION_CDAT.pdf');}catch{this.error='No fue posible generar PDF.';}finally{this.exportando=false;}}
}
