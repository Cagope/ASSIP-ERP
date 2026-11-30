import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';

import { RouterModule, Router } from '@angular/router';
import { FormsModule } from '@angular/forms';

import { HeaderActionsComponent } from '../../../shared/header-actions/header-actions.component';
import { SeccionesNominaApi, SeccionNominaDTO } from './secciones.api';
import { SeccionesNominaPrintService } from './secciones-print.service';
import { SeccionesNominaExporterService } from './secciones-exporter.service';
import { SessionService } from '../../../core/auth/session.service';

@Component({
  standalone: true,
  selector: 'app-secciones-list',
  templateUrl: './secciones-list.component.html',
  styleUrls: ['./secciones-list.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [RouterModule, FormsModule, HeaderActionsComponent],
})
export class SeccionesListComponent implements OnInit {

  private readonly api = inject(SeccionesNominaApi);
  private readonly router = inject(Router);
  private readonly session = inject(SessionService);

  private readonly printer = inject(SeccionesNominaPrintService);
  private readonly exporter = inject(SeccionesNominaExporterService);

  secciones: SeccionNominaDTO[] = [];
  loading = false;

  // Filtros de captura y filtros aplicados.
  codigoFiltro = '';
  nombreFiltro = '';
  estadoFiltro = '';

  private codigoAplicado = '';
  private nombreAplicado = '';
  private estadoAplicado = '';

  buscar(): void {
    this.codigoAplicado = this.codigoFiltro.trim().toLocaleLowerCase();
    this.nombreAplicado = this.nombreFiltro.trim().toLocaleLowerCase();
    this.estadoAplicado = this.estadoFiltro;
  }

  limpiar(): void {
    this.codigoFiltro = '';
    this.nombreFiltro = '';
    this.estadoFiltro = '';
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
        this.secciones = data ?? [];
        this.loading = false;
      },
      error: (err) => {
        console.error('Error listando secciones nómina', err);
        this.secciones = [];
        this.loading = false;
      }
    });
  }

  get seccionesFiltradas(): SeccionNominaDTO[] {
    return this.secciones.filter(seccion => {
      const coincideCodigo = !this.codigoAplicado ||
        (seccion.codigo ?? '').toLocaleLowerCase().includes(this.codigoAplicado);

      const coincideNombre = !this.nombreAplicado ||
        (seccion.nombreSeccion ?? '').toLocaleLowerCase().includes(this.nombreAplicado);

      const coincideEstado = !this.estadoAplicado ||
        (this.estadoAplicado === 'ACTIVO' ? seccion.activo : !seccion.activo);

      return coincideCodigo && coincideNombre && coincideEstado;
    });
  }

  nuevo(): void {
    if (!this.puedeEditar) return;

    this.router.navigate(['/nomina/secciones/nuevo']);
  }

  editar(id: number): void {
    if (!this.puedeEditar) return;

    this.router.navigate([`/nomina/secciones/${id}/editar`]);
  }

  eliminar(id: number): void {
    if (!this.puedeEditar) return;

    const ok = confirm('¿Desea eliminar esta sección?');
    if (!ok) return;

    this.api.eliminar(id).subscribe({
      next: () => this.cargar(),
      error: (err) => {
        console.error('Error eliminando sección', err);
        alert('No se pudo eliminar la sección.');
      }
    });
  }

  imprimir(): void {
    this.printer.imprimir(this.seccionesFiltradas);
  }

  exportar(): void {
    this.exporter.exportar(this.seccionesFiltradas);
  }
}
