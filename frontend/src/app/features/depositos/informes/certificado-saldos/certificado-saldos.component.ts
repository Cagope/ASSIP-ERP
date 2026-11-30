import { Component, inject, OnInit, ChangeDetectionStrategy, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Agencia, Asociado, CertificadoSaldosApi, Filtros, Resultado, Item } from './certificado-saldos.api';
@Component({selector:'app-certificado-saldos',standalone:true,changeDetection:ChangeDetectionStrategy.Eager,imports:[CommonModule,FormsModule],templateUrl:'./certificado-saldos.component.html',styleUrls:['./certificado-saldos.component.scss']})
export class CertificadoSaldosComponent implements OnInit {
  private api=inject(CertificadoSaldosApi);
  private readonly cdr = inject(ChangeDetectorRef);
  agencias:Agencia[]=[]; emisoras:Agencia[]=[]; periodos:string[]=[]; encontrados:Asociado[]=[];
  criterios={documento:'',nombres:'',primero:'',segundo:''};
  seleccionado:Asociado|null=null; resultado:Resultado|null=null; error=''; ocupado=false;
  agencia=0; emisora=0; anio=''; corte=''; expedicion=this.hoy();
  private hoy(){const d=new Date();return `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')}`;}
  private readonly nombresMeses = [
    'ENERO', 'FEBRERO', 'MARZO', 'ABRIL', 'MAYO', 'JUNIO',
    'JULIO', 'AGOSTO', 'SEPTIEMBRE', 'OCTUBRE', 'NOVIEMBRE', 'DICIEMBRE'
  ];

  nombreMes(fecha: string): string {
    return this.nombresMeses[Number(fecha.slice(5, 7)) - 1] ?? '';
  }

  get requisitoPendiente(): string {
    if (!this.seleccionado) return 'Debe seleccionar el asociado.';
    if (!this.emisora) return 'Debe seleccionar la agencia emisora.';
    if (!this.corte) return 'Debe seleccionar el año y el mes.';
    if (!this.expedicion || this.expedicion < this.corte) return 'La expedición debe ser igual o posterior al corte.';
    return '';
  }

  get anios(){return [...new Set(this.periodos.map(p=>p.slice(0,4)))];}
  get meses(){return this.periodos.filter(p=>p.startsWith(this.anio));}
  get listo(){return !!this.seleccionado && !!this.corte && !!this.emisora && this.expedicion>=this.corte && !this.ocupado;}
  invalidar(){this.resultado=null;this.error='';}
  cambiarBusqueda(){this.seleccionado=null;this.encontrados=[];this.invalidar();}
  async ngOnInit(){await this.ejecutar(async()=>{[this.agencias,this.emisoras]=await Promise.all([this.api.agencias(),this.api.emisoras()]);this.emisora=this.emisoras[0]?.id??0;this.periodos=await this.api.periodos(this.agencia);});}
  async cambiarAgencia(){this.invalidar();this.anio='';this.corte='';this.periodos=[];await this.ejecutar(async()=>{this.periodos=await this.api.periodos(this.agencia);});}
  async buscar(){this.cambiarBusqueda();await this.ejecutar(async()=>{this.encontrados=await this.api.buscar(this.criterios);if (this.encontrados.length === 1) {
      this.elegir(this.encontrados[0]);
    } else if (!this.encontrados.length) {
      this.error = 'No se encontraron asociados';
    }});}
  elegir(a:Asociado){this.seleccionado=a;this.encontrados=[];this.invalidar();}
  private filtros():Filtros{return {documento:this.seleccionado!.documento,agencia:this.agencia,agenciaEmisora:this.emisora,corte:this.corte,expedicion:this.expedicion};}
  async consultar(){this.invalidar();if(!this.listo)return;await this.ejecutar(async()=>{this.resultado=await this.api.consultar(this.filtros());});}
  async pdf(){if(!this.resultado?.pdfDisponible||!this.listo)return;const q=this.filtros();await this.ejecutar(async()=>{const blob=await this.api.pdf(q);const url=URL.createObjectURL(blob);const a=document.createElement('a');a.href=url;a.download=`Certificado_saldos_${q.corte.replace(/-/g,'')}_${q.expedicion.replace(/-/g,'')}_${q.documento}.pdf`;a.click();setTimeout(()=>URL.revokeObjectURL(url),1000);});}
  limpiar(){this.criterios={documento:'',nombres:'',primero:'',segundo:''};this.cambiarBusqueda();this.anio='';this.corte='';this.expedicion=this.hoy();}
  // Presentación de resultados en el mismo orden del PDF institucional.
  private readonly formatoValor = new Intl.NumberFormat('es-CO', {
    minimumFractionDigits: 0,
    maximumFractionDigits: 0
  });

  valorCertificado(valor: number): string {
    return this.formatoValor.format(valor);
  }

  get filasCertificado(): { concepto: string; valor: number }[] {
    const r = this.resultado;
    if (!r) return [];

    const filas: { concepto: string; valor: number }[] = [];
    const agregar = (concepto: string, importe: number) => {
      const valor = Number(importe);
      if (Number.isFinite(valor) && valor !== 0) {
        filas.push({ concepto, valor });
      }
    };
    const agencia = (i: Item) => r.agencias.length > 1
      ? ` (Ag. ${i.agencia.trim()})` : '';
    const deposito = (i: Item) => agregar(
      `${i.producto.trim().toUpperCase()} ${i.numero.trim()}${agencia(i)}`, i.saldo
    );
    const v = r.rendimientos;

    r.depositos.filter(i => i.codigoProducto.trim() === '01').forEach(deposito);
    agregar('REVALORIZACIÓN DE APORTES', v['revalorizacion']);
    r.depositos.filter(i => i.codigoProducto.trim() !== '01').forEach(deposito);
    agregar('INTERESES AHORROS', v['interesesAhorros']);
    agregar('RETENCIÓN AHORROS', v['retencionAhorros']);
    r.cdats.forEach(i => agregar(`C.D.A.T. ${i.numero.trim()}${agencia(i)}`, i.saldo));
    agregar('INTERESES C.D.A.T. (Pagados)', v['interesesCdatPagados']);
    agregar('INTERESES C.D.A.T. (Causados)', v['interesesCdatCausados']);
    agregar('RETENCIÓN C.D.A.T.', v['retencionCdat']);
    agregar('SALDO CRÉDITOS', r.cartera.filter(i => i.codigoProducto.trim() !== '10')
      .reduce((s, i) => s + Number(i.saldo), 0));
    agregar('SALDO CUPO ROTATIVO', r.cartera.filter(i => i.codigoProducto.trim() === '10')
      .reduce((s, i) => s + Number(i.saldo), 0));
    agregar('INTERESES CRÉDITOS', v['interesesCartera']);
    return filas;
  }

  private async ejecutar(fn:()=>Promise<void>){this.ocupado=true;this.error='';try{await fn();}catch(e:any){console.error('Certificado de saldos:', e);this.error=e?.error?.message||e?.message||'No fue posible completar la operación';}finally{this.ocupado=false;this.cdr.markForCheck();}}
}
