import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';

import { RouterModule, Router } from '@angular/router';
import { FormsModule } from '@angular/forms';

import { HeaderActionsComponent } from '../../../shared/header-actions/header-actions.component';
import { SessionService } from '../../../core/auth/session.service';

import { CargoApi, CargoListDTO } from './cargos.api';
import { CargosPrintService } from './cargos-print.service';
import { CargosExporterService } from './cargos-exporter.service';

@Component({
  standalone: true,
  selector: 'app-cargos-list',
  templateUrl: './cargos-list.component.html',
  styleUrls: ['./cargos-list.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [
    RouterModule,
    FormsModule,
    HeaderActionsComponent
],
})
export class CargosListComponent implements OnInit {

  private readonly api = inject(CargoApi);
  private readonly router = inject(Router);
  private readonly session = inject(SessionService);

  private readonly printService = inject(CargosPrintService);
  private readonly exporterService = inject(CargosExporterService);

  cargos: CargoListDTO[] = [];
  loading = false;

  // Filtros independientes.
  nombreFiltro = '';
  estadoFiltro = '';
  nombreAplicado = '';
  estadoAplicado = '';

  buscar(): void {
    this.nombreAplicado = this.nombreFiltro.trim().toLocaleLowerCase();
    this.estadoAplicado = this.estadoFiltro;
  }

  limpiar(): void {
    this.nombreFiltro = '';
    this.estadoFiltro = '';
    this.nombreAplicado = '';
    this.estadoAplicado = '';
  }

  // =========================================================
  // PERMISOS
  // =========================================================

  get puedeEditar(): boolean {
    return this.session.tienePermiso('NOMINA_PARAMETROS_EDIT');
  }

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.loading = true;

    this.api.listar().subscribe({
      next: (data) => {
        this.cargos = data ?? [];
        this.loading = false;
      },
      error: (err) => {
        console.error('Error listando cargos nómina', err);
        this.cargos = [];
        this.loading = false;
      }
    });
  }

  get cargosFiltrados(): CargoListDTO[] {
    return this.cargos.filter(cargo => {
      const coincideNombre = !this.nombreAplicado ||
        (cargo.nombreCargo ?? '').toLocaleLowerCase().includes(this.nombreAplicado);

      const coincideEstado = !this.estadoAplicado ||
        (this.estadoAplicado === 'ACTIVO' ? cargo.activo : !cargo.activo);

      return coincideNombre && coincideEstado;
    });
  }

// =========================================================
  // ACCIONES HEADER
  // =========================================================

  nuevo(): void {
    if (!this.puedeEditar) {
      return;
    }

    this.router.navigate(['/nomina/cargos/nuevo']);
  }

  refrescar(): void {
    this.cargar();
  }

  imprimir(): void {
    this.printService.imprimir(this.cargosFiltrados);
  }

  exportar(): void {
    this.exporterService.exportar(this.cargosFiltrados);
  }

  // =========================================================
  // ACCIONES FILA
  // =========================================================

  editar(id: number): void {
    if (!this.puedeEditar) {
      return;
    }

    this.router.navigate([
      `/nomina/cargos/${id}/editar`
    ]);
  }

  eliminar(id: number): void {
    if (!this.puedeEditar) {
      return;
    }

    const ok = confirm('¿Desea eliminar este cargo?');

    if (!ok) {
      return;
    }

    this.api.eliminar(id).subscribe({
      next: () => this.cargar(),
      error: (err) => {
        console.error('Error eliminando cargo', err);
        alert('No se pudo eliminar el cargo.');
      }
    });
  }
}
