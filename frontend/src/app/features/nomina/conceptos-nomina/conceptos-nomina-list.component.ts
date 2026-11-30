import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';

import { RouterModule, Router } from '@angular/router';
import { FormsModule } from '@angular/forms';

import { HeaderActionsComponent } from '../../../shared/header-actions/header-actions.component';
import { SessionService } from '../../../core/auth/session.service';

import {
  ConceptosNominaApi,
  ConceptoNominaListDTO
} from './conceptos-nomina.api';

import { ConceptosNominaPrintService } from './conceptos-nomina-print.service';
import { ConceptosNominaExporterService } from './conceptos-nomina-exporter.service';

@Component({
  standalone: true,
  selector: 'app-conceptos-nomina-list',
  templateUrl: './conceptos-nomina-list.component.html',
  styleUrls: ['./conceptos-nomina-list.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [
    RouterModule,
    FormsModule,
    HeaderActionsComponent
],
})
export class ConceptosNominaListComponent implements OnInit {

  private readonly api = inject(ConceptosNominaApi);
  private readonly router = inject(Router);
  private readonly session = inject(SessionService);

  private readonly printService = inject(ConceptosNominaPrintService);
  private readonly exporterService = inject(ConceptosNominaExporterService);

  items: ConceptoNominaListDTO[] = [];
  loading = false;

  filtroCodigo = '';
  filtroNombre = '';
  filtroTipo = '';
  private codigoAplicado = '';
  private nombreAplicado = '';
  private tipoAplicado = '';

  get tiposDisponibles(): string[] {
    return [...new Set(this.items.map(x => x.tipoConcepto).filter((x): x is string => !!x))]
      .sort((a, b) => a.localeCompare(b));
  }

  buscar(): void {
    this.codigoAplicado = this.filtroCodigo.trim().toLowerCase();
    this.nombreAplicado = this.filtroNombre.trim().toLowerCase();
    this.tipoAplicado = this.filtroTipo;
  }

  limpiar(): void {
    this.filtroCodigo = '';
    this.filtroNombre = '';
    this.filtroTipo = '';
    this.buscar();
  }

  // =========================================================
  // PERMISOS
  // =========================================================

  get puedeEditar(): boolean {
    return this.session.tienePermiso('NOMINA_PARAMETROS_EDIT');
  }

  // =========================================================
  // INIT
  // =========================================================

  ngOnInit(): void {
    this.cargar();
  }

  // =========================================================
  // CARGAR
  // =========================================================

  cargar(): void {
    this.loading = true;

    this.api.listar().subscribe({
      next: (data) => {
        this.items = data ?? [];
        this.loading = false;
      },
      error: (err) => {
        console.error('Error listando conceptos nómina', err);
        this.items = [];
        this.loading = false;
      }
    });
  }

  // =========================================================
  // FILTRO
  // =========================================================

  get filtrados(): ConceptoNominaListDTO[] {
    return this.items.filter(x =>
      (!this.codigoAplicado || (x.codigoConcepto ?? '').toLowerCase().includes(this.codigoAplicado)) &&
      (!this.nombreAplicado || (x.nombreConcepto ?? '').toLowerCase().includes(this.nombreAplicado)) &&
      (!this.tipoAplicado || x.tipoConcepto === this.tipoAplicado)
    );
  }
  // =========================================================
  // HEADER
  // =========================================================

  nuevo(): void {
    if (!this.puedeEditar) {
      return;
    }

    this.router.navigate(['/nomina/conceptos-nomina/nuevo']);
  }

  refrescar(): void {
    this.cargar();
  }

  imprimir(): void {
    this.printService.imprimir(this.filtrados);
  }

  exportar(): void {
    this.exporterService.exportar(this.filtrados);
  }

  // =========================================================
  // FILA
  // =========================================================

  editar(codigo: string): void {
    if (!this.puedeEditar) {
      return;
    }

    this.router.navigate([
      `/nomina/conceptos-nomina/${codigo}/editar`
    ]);
  }

  eliminar(codigo: string): void {
    if (!this.puedeEditar) {
      return;
    }

    const ok = confirm('¿Desea eliminar este concepto?');

    if (!ok) {
      return;
    }

    this.api.eliminar(codigo).subscribe({
      next: () => this.cargar(),
      error: (err) => {
        console.error('Error eliminando concepto', err);
        alert('No se pudo eliminar.');
      }
    });
  }
}
