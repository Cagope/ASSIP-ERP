import { Component, OnInit, inject, ChangeDetectionStrategy, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HeaderActionsComponent } from '../../../../shared/header-actions/header-actions.component';
import { AhorrosSinAportesApi, AhorrosSinAportesResponse } from './ahorros-sin-aportes.api';
import { AhorrosSinAportesExcelService } from './ahorros-sin-aportes-excel.service';
@Component({ standalone: true, imports: [CommonModule, FormsModule, HeaderActionsComponent],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './ahorros-sin-aportes.component.html', styleUrls: ['./ahorros-sin-aportes.component.scss'] })
export class AhorrosSinAportesComponent implements OnInit {
  private api = inject(AhorrosSinAportesApi);
  private excel = inject(AhorrosSinAportesExcelService);
  private cdr = inject(ChangeDetectorRef);
  catalogo: any = null;
  filtros = { agencia: 0, fechaCorte: '', codigoForma: '0' };
  resultado: AhorrosSinAportesResponse | null = null;
  cargando = false;
  error = '';
  pagina = 0;
  async ngOnInit() {
    try { this.catalogo = await this.api.filtros(); }
    catch { this.error = 'No se pudieron cargar los filtros.'; }
    finally { this.cdr.detectChanges(); }
  }
  async ejecutar(accion: 'consultar' | 'exportar') {
    if (this.cargando || !this.filtros.fechaCorte) return;
    this.cargando = true; this.error = '';
    try {
      if (accion === 'consultar') { this.resultado = null; this.pagina = 0; this.resultado = await this.api.consultar(this.filtros); }
      if (accion === 'exportar') await this.excel.exportar(await this.api.exportar(this.filtros));

    } catch { this.error = 'No se pudo completar la operación.'; }
    finally { this.cargando = false; this.cdr.detectChanges(); }
  }
}