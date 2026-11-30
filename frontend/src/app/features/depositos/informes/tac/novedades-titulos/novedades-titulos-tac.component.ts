import { Component, inject, OnInit, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { NovedadesTitulosTacApi } from './novedades-titulos-tac.api';
import { Agencia, Resultado } from './novedades-titulos-tac.models';
@Component({
  selector: 'app-novedades-titulos-tac', standalone: true, imports: [CommonModule, FormsModule],
  templateUrl: './novedades-titulos-tac.component.html', styleUrls: ['./novedades-titulos-tac.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class NovedadesTitulosTacComponent implements OnInit {
  private api = inject(NovedadesTitulosTacApi);
  hoy = new Intl.DateTimeFormat('en-CA', {timeZone:'America/Bogota',year:'numeric',month:'2-digit',day:'2-digit'}).format(new Date());
  agencias: Agencia[] = [];
  agencia: number | null = null;
  fechaInicial = this.hoy.slice(0,7)+'-01';
  fechaFinal = this.hoy;
  tipo = 'NUEVOS';
  resultado: Resultado | null = null;
  ocupado = false;
  error = '';
  async ngOnInit() {
    this.ocupado = true;
    try { this.agencias = await this.api.agencias(); this.agencia = this.agencias[0]?.id ?? null; }
    catch (e) { this.mostrarError(e); } finally { this.ocupado = false; }
  }
  invalidar() { this.resultado = null; this.error = ''; }
  limpiar() { this.agencia = this.agencias[0]?.id ?? null; this.fechaInicial = this.hoy.slice(0,7)+'-01'; this.fechaFinal = this.hoy; this.tipo = 'NUEVOS'; this.invalidar(); }
  get valido() { return this.agencia !== null && !!this.fechaInicial && !!this.fechaFinal && this.fechaInicial <= this.fechaFinal; }
  async consultar() {
    if (!this.valido || this.ocupado || this.agencia === null) return;
    this.invalidar(); this.ocupado = true;
    try { this.resultado = await this.api.consultar({agencia:this.agencia,fechaInicial:this.fechaInicial,fechaFinal:this.fechaFinal,tipo:this.tipo}); }
    catch (e) { this.mostrarError(e); } finally { this.ocupado = false; }
  }
  async excel() {
    if (!this.resultado || this.ocupado || this.agencia === null) return;
    this.ocupado = true; this.error = '';
    try {
      const blob = await this.api.excel({agencia:this.agencia,fechaInicial:this.fechaInicial,fechaFinal:this.fechaFinal,tipo:this.tipo});
      const url = URL.createObjectURL(blob); const a = document.createElement('a');
      a.href = url; a.download = `novedades_titulos_tac_${this.tipo.toLowerCase().replace(' ','_')}_${this.fechaInicial}_${this.fechaFinal}.xlsx`; a.click(); setTimeout(()=>URL.revokeObjectURL(url),1000);
    } catch (e) { this.mostrarError(e); } finally { this.ocupado = false; }
  }
  private mostrarError(e: any) { this.error = e?.error?.message || 'No fue posible completar la operación.'; }
  moneda(v: number) { return new Intl.NumberFormat('es-CO',{minimumFractionDigits:2,maximumFractionDigits:2}).format(v); }
}
