import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';

import { RouterModule, Router } from '@angular/router';
import { FormsModule } from '@angular/forms';

import { HeaderActionsComponent } from '../../../shared/header-actions/header-actions.component';
import { SessionService } from '../../../core/auth/session.service';

import { ArlApi, ArlListDTO } from './arl.api';
import { ArlPrintService } from './arl-print.service';
import { ArlExporterService } from './arl-exporter.service';

@Component({
  standalone: true,
  selector: 'app-arl-list',
  templateUrl: './arl-list.component.html',
  styleUrls: ['./arl-list.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [RouterModule, FormsModule, HeaderActionsComponent],
})
export class ArlListComponent implements OnInit {

  private readonly api = inject(ArlApi);
  private readonly router = inject(Router);
  private readonly session = inject(SessionService);

  private readonly printService = inject(ArlPrintService);
  private readonly exporterService = inject(ArlExporterService);

  arl: ArlListDTO[] = [];
  loading = false;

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
        this.arl = data ?? [];
        this.loading = false;
      },
      error: (err) => {
        console.error('Error listando ARL nómina', err);
        this.arl = [];
        this.loading = false;
      }
    });
  }

  get arlFiltradas(): ArlListDTO[] {
    return this.arl.filter(x => {
      const nombre = (x.nombreArl ?? '').toLocaleLowerCase();
      const documento = (x.documento ?? '').toLocaleLowerCase();
      const coincideNombre = !this.nombreAplicado || nombre.includes(this.nombreAplicado);
      const coincideDocumento = !this.documentoAplicado || documento.includes(this.documentoAplicado);
      const coincideEstado = !this.estadoAplicado ||
        (this.estadoAplicado === 'ACTIVO' ? x.activo === true : x.activo === false);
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

    this.router.navigate(['/nomina/arl/nuevo']);
  }

  refrescar(): void {
    this.cargar();
  }

  imprimir(): void {
    this.printService.imprimir(this.arlFiltradas);
  }

  exportar(): void {
    this.exporterService.exportar(this.arlFiltradas);
  }

  // =========================================================
  // ACCIONES FILA
  // =========================================================

  editar(id: number): void {
    if (!this.puedeEditar) {
      return;
    }

    this.router.navigate([`/nomina/arl/${id}/editar`]);
  }

  eliminar(id: number): void {
    if (!this.puedeEditar) {
      return;
    }

    const ok = confirm('¿Desea eliminar esta ARL?');

    if (!ok) {
      return;
    }

    this.api.eliminar(id).subscribe({
      next: () => this.cargar(),
      error: (err) => {
        console.error('Error eliminando ARL', err);
        alert('No se pudo eliminar la ARL.');
      }
    });
  }
}
