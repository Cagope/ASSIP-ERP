import { Component, ChangeDetectionStrategy, inject, DestroyRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { NumericFormatDirective } from '../../../../shared/utils/numeric-format.directive';
import { interpretarNumeroColombiano } from '../../../../shared/utils/numero-colombiano';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize, firstValueFrom } from 'rxjs';
import { MovimientosPorValorApi } from './cdatmovimientos-por-valor.api';
import { Agencia, Solicitud, Resultado, campos, etiquetas } from './cdatmovimientos-por-valor.models';
import { total } from './cdatmovimientos-por-valor.resumen';
import { exportar, descargar } from './cdatmovimientos-por-valor.excel';
@Component({selector:'app-movimientos-por-valor',standalone:true,imports:[CommonModule,FormsModule,NumericFormatDirective],templateUrl:'./cdatmovimientos-por-valor.component.html',styleUrls:['./cdatmovimientos-por-valor.component.scss'],changeDetection:ChangeDetectionStrategy.Eager})
export class MovimientosPorValorComponent {
  private api=inject(MovimientosPorValorApi);
  private destroy=inject(DestroyRef);
  agencias: Agencia[]=[];
  filtros: Solicitud={desde:'',hasta:'',idAgencia:null,valor:null};
  resultado: Resultado|null=null;
  campos=campos; etiquetas=etiquetas;
  global=total([]);
  cargando=false; exportando=false; error=''; listo=false;
  constructor(){this.api.agencias().pipe(takeUntilDestroyed(this.destroy)).subscribe({next:a=>{this.agencias=a;this.listo=a.length>0;},error:()=>this.error='No fue posible cargar las agencias.'});}
  cambiarValor(valor: string | number | null): void {
    this.filtros.valor = typeof valor === 'number' ? valor : interpretarNumeroColombiano(valor ?? '');
    this.invalidar();
  }
  invalidar() {
    this.resultado = null;
    this.global = total([]);
    this.error = '';
  }
  limpiar(){this.filtros={desde:'',hasta:'',idAgencia:null,valor:null};this.invalidar();}
  consultar(){
    this.invalidar();
    if(!this.filtros.desde||!this.filtros.hasta||this.filtros.desde>this.filtros.hasta){this.error='Seleccione un rango válido.';return;}
    if(this.filtros.valor == null || !Number.isFinite(this.filtros.valor) || this.filtros.valor <= 0){this.error='Ingrese un valor mayor que cero.';return;}
    this.cargando=true;
    this.api.consultar({...this.filtros}).pipe(takeUntilDestroyed(this.destroy),finalize(()=>this.cargando=false)).subscribe({next:r=>{this.resultado=r;this.global=total(r.actual);},error:e=>this.error=e.error?.message||'No fue posible consultar.'});
  }
  async excel() {
    if (!this.resultado || this.exportando) return;
    const resultado = this.resultado;
    this.exportando = true;
    this.error = '';
    try {
      await exportar(
        resultado,
        this.agencias.find(a => a.id_agencia === resultado.solicitud.idAgencia)?.nombre_agencia
          || 'TODAS AUTORIZADAS'
      );
      try {
        await firstValueFrom(this.api.auditarExcel(resultado.solicitud));
      } catch {
        this.error = 'Excel generado, pero no fue posible registrar la auditoría.';
      }
    } catch {
      this.error = 'No fue posible exportar Excel.';
    } finally {
      this.exportando = false;
    }
  }
  async pdf(){if(!this.resultado)return;this.exportando=true;try{descargar(await firstValueFrom(this.api.pdf(this.resultado.solicitud)),'MOVIMIENTOS_POR_VALOR_CDAT.pdf');}catch{this.error='No fue posible generar PDF.';}finally{this.exportando=false;}}
}
