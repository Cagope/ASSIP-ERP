import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';

import { RouterModule, Router } from '@angular/router';
import { FormsModule } from '@angular/forms';

import { HeaderActionsComponent } from '../../../shared/header-actions/header-actions.component';
import { EpsApi, EpsListDTO } from './eps.api';
import { EpsPrintService } from './eps-print.service';
import { EpsExporterService } from './eps-exporter.service';
import { SessionService } from '../../../core/auth/session.service';

@Component({
  standalone: true,
  selector: 'app-eps-list',
  templateUrl: './eps-list.component.html',
  styleUrls: ['./eps-list.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [RouterModule, FormsModule, HeaderActionsComponent],
})
export class EpsListComponent implements OnInit {

  private readonly api = inject(EpsApi);
  private readonly router = inject(Router);
  private readonly session = inject(SessionService);

  private readonly printService = inject(EpsPrintService);
  private readonly exporterService = inject(EpsExporterService);

  eps: EpsListDTO[] = [];
  loading = false;

  // Criterios editables y criterios aplicados por BUSCAR.
  filtroNombre = '';
  filtroDocumento = '';
  filtroEstado = '';
  private nombreAplicado = '';
  private documentoAplicado = '';
  private estadoAplicado = '';

  buscar(): void {
    this.nombreAplicado = this.filtroNombre.trim().toLocaleLowerCase();
    this.documentoAplicado = this.filtroDocumento.trim().toLocaleLowerCase();
    this.estadoAplicado = this.filtroEstado;
  }

  limpiar(): void {
    this.filtroNombre = '';
    this.filtroDocumento = '';
    this.filtroEstado = '';
    this.buscar();
  }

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
        this.eps = data ?? [];
        this.loading = false;
      },
      error: (err) => {
        console.error('Error listando EPS nómina', err);
        this.eps = [];
        this.loading = false;
      }
    });
  }

  get epsFiltradas(): EpsListDTO[] {
    return this.eps.filter(e => {
      const coincideNombre = !this.nombreAplicado ||
        (e.nombreEps ?? '').toLocaleLowerCase().includes(this.nombreAplicado);
      const coincideDocumento = !this.documentoAplicado ||
        (e.documento ?? '').toLocaleLowerCase().includes(this.documentoAplicado);
      const coincideEstado = !this.estadoAplicado ||
        (this.estadoAplicado === 'ACTIVO' ? e.activo : !e.activo);
      return coincideNombre && coincideDocumento && coincideEstado;
    });
  }

  // =========================================================
  // ✅ ACCIONES HEADER
  // =========================================================

  nuevo(): void {
    if (!this.puedeEditar) return;

    this.router.navigate(['/nomina/eps/nuevo']);
  }

  refrescar(): void {
    this.cargar();
  }

  imprimir(): void {
    this.printService.imprimir(this.epsFiltradas);
  }

  exportar(): void {
    this.exporterService.exportar(this.epsFiltradas);
  }

  // =========================================================
  // ✅ ACCIONES FILA
  // =========================================================

  editar(id: number): void {
    if (!this.puedeEditar) return;

    this.router.navigate([`/nomina/eps/${id}/editar`]);
  }

  eliminar(id: number): void {
    if (!this.puedeEditar) return;

    const ok = confirm('¿Desea eliminar esta EPS?');
    if (!ok) return;

    this.api.eliminar(id).subscribe({
      next: () => this.cargar(),
      error: (err) => {
        console.error('Error eliminando EPS', err);
        alert('No se pudo eliminar la EPS.');
      }
    });
  }
}
