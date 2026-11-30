import { Component, inject, OnInit, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { EstadisticasTacApi } from './estadisticas-tac.api';
import { Agencia, Resultado } from './estadisticas-tac.models';
@Component({
  selector: 'app-estadisticas-tac', standalone: true, imports: [CommonModule, FormsModule],
  templateUrl: './estadisticas-tac.component.html', styleUrls: ['./estadisticas-tac.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class EstadisticasTacComponent implements OnInit {
  private api = inject(EstadisticasTacApi);
  hoy = new Intl.DateTimeFormat('en-CA', {timeZone:'America/Bogota',year:'numeric',month:'2-digit',day:'2-digit'}).format(new Date());
  agencias: Agencia[] = [];
  agencia: number | null = null;
  fechaCorte = this.hoy;
  resultado: Resultado | null = null;
  ocupado = false;
  error = '';
  async ngOnInit() {
    this.ocupado = true;
    try { this.agencias = await this.api.agencias(); this.agencia = this.agencias[0]?.id ?? null; }
    catch (e) { this.mostrarError(e); } finally { this.ocupado = false; }
  }
  invalidar() { this.resultado = null; this.error = ''; }
  limpiar() { this.agencia = this.agencias[0]?.id ?? null; this.fechaCorte = this.hoy; this.invalidar(); }
  get valido() { return this.agencia !== null && !!this.fechaCorte && this.fechaCorte <= this.hoy; }
  async consultar() {
    if (!this.valido || this.ocupado || this.agencia === null) return;
    this.invalidar(); this.ocupado = true;
    try { this.resultado = await this.api.consultar({agencia:this.agencia,fechaCorte:this.fechaCorte}); }
    catch (e) { this.mostrarError(e); } finally { this.ocupado = false; }
  }
  async excel() {
    if (!this.resultado || this.ocupado || this.agencia === null) return;
    this.ocupado = true; this.error = '';
    try {
      const blob = await this.api.excel({agencia:this.agencia,fechaCorte:this.fechaCorte});
      const url = URL.createObjectURL(blob); const a = document.createElement('a');
      a.href = url; a.download = `estadisticas_tac_${this.fechaCorte}.xlsx`; a.click(); setTimeout(()=>URL.revokeObjectURL(url),1000);
    } catch (e) { this.mostrarError(e); } finally { this.ocupado = false; }
  }
  private mostrarError(e: any) { this.error = e?.error?.message || 'No fue posible completar la operación.'; }
  porcentaje(n: number, total: number) { return total > 0 ? Math.max(0, Math.min(100, n * 100 / total)) : 0; }
  get distribucion() {
    const d = this.resultado?.detalle ?? [];
    return [0,1,2,3,4].map(n => ({ etiqueta: n === 0 ? 'Al día' : n === 4 ? '4 o más' : String(n), cantidad: d.filter(x => x.cuotasVencidas !== null && (n === 4 ? x.cuotasVencidas >= 4 : x.cuotasVencidas === n)).length }));
  }
  moneda(v: number) { return new Intl.NumberFormat('es-CO',{minimumFractionDigits:2,maximumFractionDigits:2}).format(v); }
}
