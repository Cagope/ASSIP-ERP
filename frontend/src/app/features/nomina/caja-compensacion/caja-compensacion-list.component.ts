import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';

import { RouterModule, Router } from '@angular/router';
import { FormsModule } from '@angular/forms';

import { HeaderActionsComponent } from '../../../shared/header-actions/header-actions.component';
import { SessionService } from '../../../core/auth/session.service';

import {
  CajaCompensacionApi,
  CajaCompensacionListDTO
} from './caja-compensacion.api';

import { CajaCompensacionPrintService } from './caja-compensacion-print.service';
import { CajaCompensacionExporterService } from './caja-compensacion-exporter.service';

@Component({
  standalone: true,
  selector: 'app-caja-compensacion-list',
  templateUrl: './caja-compensacion-list.component.html',
  styleUrls: ['./caja-compensacion-list.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [
    RouterModule,
    FormsModule,
    HeaderActionsComponent
],
})
export class CajaCompensacionListComponent implements OnInit {

  private readonly api = inject(CajaCompensacionApi);
  private readonly router = inject(Router);
  private readonly session = inject(SessionService);

  private readonly printService = inject(CajaCompensacionPrintService);
  private readonly exporterService = inject(CajaCompensacionExporterService);

  cajas: CajaCompensacionListDTO[] = [];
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
        this.cajas = data ?? [];
        this.loading = false;
      },
      error: (err) => {
        console.error('Error listando Cajas de Compensación', err);
        this.cajas = [];
        this.loading = false;
      }
    });
  }

  get cajasFiltradas(): CajaCompensacionListDTO[] {
    return this.cajas.filter(x => {
      const nombre = (x.nombreCaja ?? '').toLocaleLowerCase();
      const documento = (x.documento ?? '').toLocaleLowerCase();
      const coincideNombre = !this.nombreAplicado || nombre.includes(this.nombreAplicado);
      const coincideDocumento = !this.documentoAplicado || documento.includes(this.documentoAplicado);
      const coincideEstado = !this.estadoAplicado ||
        (this.estadoAplicado === 'ACTIVO' ? x.activo === true : x.activo === false);
      return coincideNombre && coincideDocumento && coincideEstado;
    });
  }

  // =========================================================
  // HEADER
  // =========================================================

  nuevo(): void {
    if (!this.puedeEditar) {
      return;
    }

    this.router.navigate(['/nomina/caja-compensacion/nuevo']);
  }

  refrescar(): void {
    this.cargar();
  }

  imprimir(): void {
    this.printService.imprimir(this.cajasFiltradas);
  }

  exportar(): void {
    this.exporterService.exportar(this.cajasFiltradas);
  }

  // =========================================================
  // FILA
  // =========================================================

  editar(id: number): void {
    if (!this.puedeEditar) {
      return;
    }

    this.router.navigate([
      `/nomina/caja-compensacion/${id}/editar`
    ]);
  }

  eliminar(id: number): void {
    if (!this.puedeEditar) {
      return;
    }

    const ok = confirm(
      '¿Desea eliminar esta Caja de Compensación?'
    );

    if (!ok) {
      return;
    }

    this.api.eliminar(id).subscribe({
      next: () => this.cargar(),
      error: (err) => {
        console.error('Error eliminando Caja', err);
        alert('No se pudo eliminar.');
      }
    });
  }
}
