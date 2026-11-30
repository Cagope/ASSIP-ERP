import { Component, OnInit, inject, ChangeDetectionStrategy, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HeaderActionsComponent } from '../../../../shared/header-actions/header-actions.component';
import { AsociadosZonaEstadoApi, AsociadosZonaEstadoResponse } from './asociados-zona-estado.api';
import { AsociadosZonaEstadoExcelService } from './asociados-zona-estado-excel.service';
@Component({ standalone: true, imports: [CommonModule, FormsModule, HeaderActionsComponent],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './asociados-zona-estado.component.html', styleUrls: ['./asociados-zona-estado.component.scss'] })
export class AsociadosZonaEstadoComponent implements OnInit {
  private api = inject(AsociadosZonaEstadoApi);
  private excel = inject(AsociadosZonaEstadoExcelService);
  private cdr = inject(ChangeDetectorRef);
  catalogo: any = null;
  filtros = { agencia: 0, estado: '', zona: 0, subzona: 0 };
  resultado: AsociadosZonaEstadoResponse | null = null;
  cargando = false;
  error = '';
  pagina = 0;
  get subzonas() { return (this.catalogo?.subzonas ?? []).filter((s: any) => !this.filtros.zona || s.zona === this.filtros.zona); }
  async ngOnInit() {
    try { this.catalogo = await this.api.filtros(); }
    catch { this.error = 'No se pudieron cargar los filtros.'; }
    finally { this.cdr.detectChanges(); }
  }
  cambiarZona() { this.filtros.subzona = 0; this.resultado = null; }
  async ejecutar(accion: 'consultar' | 'exportar' | 'imprimir') {
    if (this.cargando || !this.filtros.estado) return;
    this.cargando = true; this.error = '';
    const ventana = accion === 'imprimir' ? window.open('', '_blank') : null;
    try {
      if (accion === 'consultar') { this.resultado = null; this.pagina = 0; this.resultado = await this.api.consultar(this.filtros); }
      if (accion === 'exportar') await this.excel.exportar(await this.api.exportar(this.filtros));
      if (accion === 'imprimir') {
        const url = URL.createObjectURL(await this.api.imprimir(this.filtros));
        if (ventana) ventana.location.href = url;
        else { const a = document.createElement('a'); a.href = url; a.download = 'asociados-zona-estado.pdf'; a.click(); }
        setTimeout(() => URL.revokeObjectURL(url), 120000);
      }
    } catch { ventana?.close(); this.error = 'No se pudo completar la operación.'; }
    finally { this.cargando = false; this.cdr.detectChanges(); }
  }
}
