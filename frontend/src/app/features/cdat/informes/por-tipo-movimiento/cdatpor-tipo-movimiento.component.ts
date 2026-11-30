import { Component, ChangeDetectionStrategy, inject, DestroyRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize, firstValueFrom } from 'rxjs';
import { PorTipoMovimientoApi } from './cdatpor-tipo-movimiento.api';
import { Agencia, Solicitud, Resultado, campos, etiquetas, Grupo, Campo, TipoMovimiento } from './cdatpor-tipo-movimiento.models';
import { bloques, detalle, total, titulares } from './cdatpor-tipo-movimiento.resumen';
import { exportar, descargar } from './cdatpor-tipo-movimiento.excel';
@Component({selector:'app-por-tipo-movimiento',standalone:true,imports:[CommonModule,FormsModule],templateUrl:'./cdatpor-tipo-movimiento.component.html',styleUrls:['./cdatpor-tipo-movimiento.component.scss'],changeDetection:ChangeDetectionStrategy.Eager})
export class PorTipoMovimientoComponent {
  private api=inject(PorTipoMovimientoApi);
  private destroy=inject(DestroyRef);
  agencias: Agencia[]=[];
  tipos: TipoMovimiento[]=[];
  filtros: Solicitud={desde:'',hasta:'',idAgencia:null,comparar:true,tipoMovimiento:''};
  resultado: Resultado|null=null;
  campos=campos; etiquetas=etiquetas;
  global=total([]); bloques: ReturnType<typeof bloques>=[]; detalle: ReturnType<typeof detalle>=[];
  titulares: ReturnType<typeof titulares>=[];
  cargando=false; exportando=false; error=''; listo=false;
  concepto: Campo='debitos';
  constructor(){this.api.tipos().pipe(takeUntilDestroyed(this.destroy)).subscribe({next:t=>this.tipos=t,error:()=>this.error='No fue posible cargar los tipos de movimiento.'});this.api.agencias().pipe(takeUntilDestroyed(this.destroy)).subscribe({next:a=>{this.agencias=a;this.listo=a.length>0;},error:()=>this.error='No fue posible cargar las agencias.'});}
  invalidar(){this.resultado=null;this.error='';}
  limpiar(){this.filtros={desde:'',hasta:'',idAgencia:null,comparar:true,tipoMovimiento:''};this.invalidar();}
  consultar(){
    this.invalidar();
    if(!this.filtros.desde||!this.filtros.hasta||this.filtros.desde>this.filtros.hasta){this.error='Seleccione un rango válido.';return;}
    if(!this.filtros.tipoMovimiento){this.error='Seleccione un tipo de movimiento.';return;}
    this.cargando=true;
    this.api.consultar({...this.filtros}).pipe(takeUntilDestroyed(this.destroy),finalize(()=>this.cargando=false)).subscribe({next:r=>{this.resultado=r;this.global=total(r.actual);this.bloques=bloques(r);this.detalle=detalle(r.actual);this.titulares=titulares(r.actual);},error:e=>this.error=e.error?.message||'No fue posible consultar.'});
  }
  escala(filas: (Grupo & {anterior:Grupo})[]) {
    return filas.reduce((max,x)=>Math.max(max,Math.abs(x[this.concepto]),Math.abs(x.anterior[this.concepto])),1);
  }
  altura(valor:number,escala:number) { return 50*Math.abs(valor)/escala; }
  async excel(){if(!this.resultado)return;this.exportando=true;try{await exportar(this.resultado,this.agencias.find(a=>a.id_agencia===this.filtros.idAgencia)?.nombre_agencia||'TODAS AUTORIZADAS');}catch{this.error='No fue posible exportar Excel.';}finally{this.exportando=false;}}
  async pdf(){if(!this.resultado)return;this.exportando=true;try{descargar(await firstValueFrom(this.api.pdf(this.resultado.solicitud)),'POR_TIPO_MOVIMIENTO_CDAT.pdf');}catch{this.error='No fue posible generar PDF.';}finally{this.exportando=false;}}
}
