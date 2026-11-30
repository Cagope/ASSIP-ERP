import { Component, OnInit, inject, ChangeDetectionStrategy, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HeaderActionsComponent } from '../../../../shared/header-actions/header-actions.component';
import { EstadoAportesAhorrosApi, EstadoAportesAhorrosResponse } from './estado-aportes-ahorros.api';
import { EstadoAportesAhorrosExcelService } from './estado-aportes-ahorros-excel.service';
@Component({ standalone: true, imports: [CommonModule, FormsModule, HeaderActionsComponent],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './estado-aportes-ahorros.component.html', styleUrls: ['./estado-aportes-ahorros.component.scss'] })
export class EstadoAportesAhorrosComponent implements OnInit {
  private api = inject(EstadoAportesAhorrosApi);
  private excel = inject(EstadoAportesAhorrosExcelService);
  private cdr = inject(ChangeDetectorRef);
  catalogo: any = null;
  filtros = { agencia: 0, estado: '', zona: 0, subzona: 0 };
  resultado: EstadoAportesAhorrosResponse | null = null;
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
  async ejecutar(accion: 'consultar' | 'exportar') {
    if (this.cargando || !this.filtros.estado) return;
    this.cargando = true; this.error = '';
    try {
      if (accion === 'consultar') { this.resultado = null; this.pagina = 0; this.resultado = await this.api.consultar(this.filtros); }
      if (accion === 'exportar') await this.excel.exportar(await this.api.exportar(this.filtros));

    } catch { this.error = 'No se pudo completar la operación.'; }
    finally { this.cargando = false; this.cdr.detectChanges(); }
  }
}
