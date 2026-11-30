import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';

import { RouterModule, Router } from '@angular/router';
import { FormsModule } from '@angular/forms';

import { HeaderActionsComponent } from '../../../shared/header-actions/header-actions.component';
import { SessionService } from '../../../core/auth/session.service';

import { AfpApi, AfpListDTO } from './afp.api';
import { AfpPrintService } from './afp-print.service';
import { AfpExporterService } from './afp-exporter.service';

@Component({
  standalone: true,
  selector: 'app-afp-list',
  templateUrl: './afp-list.component.html',
  styleUrls: ['./afp-list.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [RouterModule, FormsModule, HeaderActionsComponent],
})
export class AfpListComponent implements OnInit {

  private readonly api = inject(AfpApi);
  private readonly router = inject(Router);
  private readonly session = inject(SessionService);

  private readonly printService = inject(AfpPrintService);
  private readonly exporterService = inject(AfpExporterService);

  afp: AfpListDTO[] = [];
  loading = false;

  filtroNombre = '';
  filtroDocumento = '';
  filtroEstado = 'TODOS';

  private nombreAplicado = '';
  private documentoAplicado = '';
  private estadoAplicado = 'TODOS';

  buscar(): void {
    this.nombreAplicado = this.filtroNombre.trim().toLowerCase();
    this.documentoAplicado = this.filtroDocumento.trim().toLowerCase();
    this.estadoAplicado = this.filtroEstado;
  }

  limpiar(): void {
    this.filtroNombre = '';
    this.filtroDocumento = '';
    this.filtroEstado = 'TODOS';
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
        this.afp = data ?? [];
        this.loading = false;
      },
      error: (err) => {
        console.error('Error listando AFP nómina', err);
        this.afp = [];
        this.loading = false;
      }
    });
  }

  get afpFiltradas(): AfpListDTO[] {
    return this.afp.filter(x =>
      (!this.nombreAplicado || (x.nombreAfp ?? '').toLowerCase().includes(this.nombreAplicado)) &&
      (!this.documentoAplicado || (x.documento ?? '').toLowerCase().includes(this.documentoAplicado)) &&
      (this.estadoAplicado === 'TODOS' ||
        (this.estadoAplicado === 'ACTIVO' ? x.activo === true : x.activo === false))
    );
  }

  // =========================================================
  // ACCIONES HEADER
  // =========================================================

  nuevo(): void {
    if (!this.puedeEditar) {
      return;
    }

    this.router.navigate(['/nomina/afp/nuevo']);
  }

  refrescar(): void {
    this.cargar();
  }

  imprimir(): void {
    this.printService.imprimir(this.afpFiltradas);
  }

  exportar(): void {
    this.exporterService.exportar(this.afpFiltradas);
  }

  // =========================================================
  // ACCIONES FILA
  // =========================================================

  editar(id: number): void {
    if (!this.puedeEditar) {
      return;
    }

    this.router.navigate([`/nomina/afp/${id}/editar`]);
  }

  eliminar(id: number): void {
    if (!this.puedeEditar) {
      return;
    }

    const ok = confirm('¿Desea eliminar esta AFP?');

    if (!ok) {
      return;
    }

    this.api.eliminar(id).subscribe({
      next: () => this.cargar(),
      error: (err) => {
        console.error('Error eliminando AFP', err);
        alert('No se pudo eliminar la AFP.');
      }
    });
  }
}
