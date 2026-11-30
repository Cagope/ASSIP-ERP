import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { SaldosConsolidadosEdadApi, Agencia, Filtro, Respuesta } from './saldos-consolidados-edad.api';
import { SaldosConsolidadosEdadExcelService } from './saldos-consolidados-edad-excel.service';

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './saldos-consolidados-edad.component.html',
  styleUrl: './saldos-consolidados-edad.component.scss'
})
export class SaldosConsolidadosEdadComponent implements OnInit {
  filtro: Filtro = { anio: new Date().getFullYear(), mes: new Date().getMonth() || 12, idAgencia: 0 };
  meses = ['ENERO','FEBRERO','MARZO','ABRIL','MAYO','JUNIO','JULIO','AGOSTO','SEPTIEMBRE','OCTUBRE','NOVIEMBRE','DICIEMBRE'];
  agencias: Agencia[] = [];
  respuesta: Respuesta | null = null;
  aplicado: Filtro | null = null;
  ocupado = false;
  error = '';
  pagina = 0;
  constructor(private api: SaldosConsolidadosEdadApi, private excel: SaldosConsolidadosEdadExcelService, private cd: ChangeDetectorRef) {
    if (new Date().getMonth() === 0) this.filtro.anio--;
  }
  async ngOnInit() {
    try { this.agencias = await firstValueFrom(this.api.agencias()); }
    catch (e) { this.mostrarError(e); }
    finally { this.cd.markForCheck(); }
  }
  limpiar() { this.respuesta = null; this.aplicado = null; this.pagina = 0; this.error = ''; }
  private mostrarError(e: any) { this.error = e?.error?.message || e?.error?.detail || 'No fue posible completar la operación. Verifique permisos y cierres mensuales.'; }
  async consultar() {
    this.limpiar(); this.ocupado = true;
    const filtro = { ...this.filtro };
    try { this.respuesta = await firstValueFrom(this.api.consultar(filtro)); this.aplicado = filtro; }
    catch (e) { this.mostrarError(e); }
    finally { this.ocupado = false; this.cd.markForCheck(); }
  }
  async exportar() {
    if (!this.aplicado) return;
    this.ocupado = true; this.error = '';
    try { await this.excel.exportar(await firstValueFrom(this.api.exportar(this.aplicado))); }
    catch (e) { this.mostrarError(e); }
    finally { this.ocupado = false; this.cd.markForCheck(); }
  }
}
