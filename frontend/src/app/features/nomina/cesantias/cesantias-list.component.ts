import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';

import { RouterModule, Router } from '@angular/router';
import { FormsModule } from '@angular/forms';

import { HeaderActionsComponent } from '../../../shared/header-actions/header-actions.component';
import { SessionService } from '../../../core/auth/session.service';

import { CesantiasApi, CesantiasDTO } from './cesantias.api';
import { CesantiasPrintService } from './cesantias-print.service';
import { CesantiasExporterService } from './cesantias-exporter.service';

@Component({
  standalone: true,
  selector: 'app-cesantias-list',
  templateUrl: './cesantias-list.component.html',
  styleUrls: ['./cesantias-list.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [
    RouterModule,
    FormsModule,
    HeaderActionsComponent
],
})
export class CesantiasListComponent implements OnInit {

  private readonly api = inject(CesantiasApi);
  private readonly router = inject(Router);
  private readonly session = inject(SessionService);

  private readonly printService = inject(CesantiasPrintService);
  private readonly exporterService = inject(CesantiasExporterService);

  cesantias: CesantiasDTO[] = [];
  loading = false;

  // Valores editables de los filtros
  filtroNombre = '';
  filtroDocumento = '';
  filtroEstado: 'TODOS' | 'ACTIVO' | 'INACTIVO' = 'TODOS';

  // Criterios aplicados al pulsar BUSCAR
  private nombreAplicado = '';
  private documentoAplicado = '';
  private estadoAplicado: 'TODOS' | 'ACTIVO' | 'INACTIVO' = 'TODOS';

  // =========================================================
  // PERMISOS
  // =========================================================

  get puedeEditar(): boolean {
    return this.session.tienePermiso('NOMINA_PARAMETROS_EDIT');
  }

  ngOnInit(): void {
    this.cargar();
  }

  // =========================================================
  // CARGA
  // =========================================================

  cargar(): void {
    this.loading = true;

    this.api.listar().subscribe({
      next: (data) => {
        this.cesantias = data ?? [];
        this.loading = false;
      },
      error: (err) => {
        console.error('Error listando Cesantías nómina', err);
        this.cesantias = [];
        this.loading = false;
      }
    });
  }

  // =========================================================
  // FILTRO
  // =========================================================

  buscar(): void {
    this.nombreAplicado = this.normalizar(this.filtroNombre);
    this.documentoAplicado = this.normalizar(this.filtroDocumento);
    this.estadoAplicado = this.filtroEstado;
  }

  limpiar(): void {
    this.filtroNombre = '';
    this.filtroDocumento = '';
    this.filtroEstado = 'TODOS';
    this.buscar();
  }

  private normalizar(valor: string | null | undefined): string {
    return (valor ?? '').trim().toLocaleLowerCase('es-CO');
  }

  get cesantiasFiltradas(): CesantiasDTO[] {
    return this.cesantias.filter(c => {
      const coincideNombre = !this.nombreAplicado ||
        this.normalizar(c.nombreCesantias).includes(this.nombreAplicado);
      const coincideDocumento = !this.documentoAplicado ||
        this.normalizar(c.documento).includes(this.documentoAplicado);
      const coincideEstado = this.estadoAplicado === 'TODOS' ||
        (this.estadoAplicado === 'ACTIVO' ? c.activo : !c.activo);

      return coincideNombre && coincideDocumento && coincideEstado;
    });
  }

  // =========================================================
  // ACCIONES HEADER
  // =========================================================

  nuevo(): void {
    if (!this.puedeEditar) {
      return;
    }

    this.router.navigate(['/nomina/cesantias/nuevo']);
  }

  refrescar(): void {
    this.cargar();
  }

  imprimir(): void {
    this.printService.imprimir(this.cesantiasFiltradas);
  }

  exportar(): void {
    this.exporterService.exportar(this.cesantiasFiltradas);
  }

  // =========================================================
  // ACCIONES FILA
  // =========================================================

  editar(id: number): void {
    if (!this.puedeEditar) {
      return;
    }

    this.router.navigate([
      `/nomina/cesantias/${id}/editar`
    ]);
  }

  eliminar(id: number): void {
    if (!this.puedeEditar) {
      return;
    }

    const ok = confirm('¿Desea eliminar esta Cesantía?');

    if (!ok) {
      return;
    }

    this.api.eliminar(id).subscribe({
      next: () => this.cargar(),
      error: (err) => {
        console.error('Error eliminando Cesantía', err);
        alert('No se pudo eliminar la Cesantía.');
      }
    });
  }
}
