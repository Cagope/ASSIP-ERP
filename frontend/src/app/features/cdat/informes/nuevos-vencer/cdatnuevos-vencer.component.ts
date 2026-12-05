import { CommonModule } from '@angular/common';
import { Component, ChangeDetectorRef, DestroyRef, inject, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize, timeout, firstValueFrom } from 'rxjs';
import { CdatNuevosVencerApi } from './cdatnuevos-vencer.api';
import { Agencia, Solicitud, Resultado, Panel, paneles } from './cdatnuevos-vencer.models';
import { exportar, descargar } from './cdatnuevos-vencer.excel';
@Component({ standalone:true, imports:[CommonModule,FormsModule], templateUrl:'./cdatnuevos-vencer.component.html', styleUrls:['./cdatnuevos-vencer.component.scss'] })
export class CdatNuevosVencerComponent implements OnInit {
  private api=inject(CdatNuevosVencerApi);
  private cdr=inject(ChangeDetectorRef);
  private destroy=inject(DestroyRef);
  agencias: Agencia[]=[];
  filtros=this.inicial();
  resultado: Resultado|null=null;
  paneles: Panel[]=[];
  ocupado=false;
  error='';
  tipos=[['NUEVOS','NUEVOS'],['CANCELADOS','CANCELADOS'],['POR_VENCER','POR VENCER'],['VENCIDOS','VENCIDOS']];
  inicial(): Solicitud {
    const hoy=new Intl.DateTimeFormat('en-CA',{timeZone:'America/Bogota',year:'numeric',month:'2-digit',day:'2-digit'}).format(new Date());
    return {idAgencia:null,tipo:'NUEVOS',desde:hoy.slice(0,7)+'-01',hasta:hoy,comparar:false,incluirVencidos:true};
  }
  ngOnInit(){ this.cargar(); }
  cargar(){ this.ocupado=true; this.api.agencias().pipe(timeout(30000),takeUntilDestroyed(this.destroy),finalize(()=>this.fin())).subscribe({next:a=>this.agencias=a,error:e=>this.fallo(e)}); }
  fin(){ this.ocupado=false; this.cdr.markForCheck(); }
  fallo(e:any){ this.error=e?.error?.message || 'No fue posible completar la operación.'; this.cdr.markForCheck(); }
  invalidar(){ this.resultado=null; this.paneles=[]; this.error=''; if(!this.comparable) this.filtros.comparar=false; }
  get comparable(){return ['NUEVOS','CANCELADOS'].includes(this.filtros.tipo);}
  limpiar(){this.filtros=this.inicial();this.invalidar();if(!this.agencias.length)this.cargar();}
  consultar(){if(this.ocupado || !this.agencias.length)return; this.invalidar(); if(!this.filtros.desde || !this.filtros.hasta || this.filtros.desde>this.filtros.hasta){this.error='Rango de fechas inválido.';return;} this.ocupado=true;
    this.api.consultar({...this.filtros}).pipe(timeout(60000),takeUntilDestroyed(this.destroy),finalize(()=>this.fin())).subscribe({next:r=>{this.resultado=r;this.paneles=paneles(r);},error:e=>this.fallo(e)});
  }
  async excel(){if(!this.resultado || this.ocupado)return;this.ocupado=true;try{await exportar(this.resultado,this.paneles);
      try {
        await firstValueFrom(this.api.auditarExcel(this.resultado.solicitud).pipe(timeout(60000)));
      } catch {
        this.error = 'Excel generado, pero no fue posible registrar la auditoría.';
      }}catch(e){this.fallo(e);}finally{this.fin();}}
  pdf(){if(!this.resultado || this.ocupado)return;this.ocupado=true;this.api.pdf(this.resultado.solicitud).pipe(timeout(120000),takeUntilDestroyed(this.destroy),finalize(()=>this.fin())).subscribe({next:b=>descargar(b,'NUEVOS_VENCER_CDAT.pdf'),error:e=>this.fallo(e)});}
  altura(valor:number,maximo:number){return Math.max(0,valor/maximo*100);}
  maximo(a:number,b:number){return Math.max(1,a,b);}
}
