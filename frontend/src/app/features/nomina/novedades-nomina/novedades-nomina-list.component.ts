import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, RouterModule } from '@angular/router';
import { FormsModule } from '@angular/forms';

import { HeaderActionsComponent } from '../../../shared/header-actions/header-actions.component';

import {
  NovedadesNominaApi,
  NovedadNominaListDTO
} from './novedades-nomina.api';

import { NovedadesNominaExporterService } from './novedades-nomina-exporter.service';
import { NovedadesNominaPrintService } from './novedades-nomina-print.service';
import { SessionService } from '../../../core/auth/session.service';

@Component({
  standalone: true,
  selector: 'app-novedades-nomina-list',
  templateUrl: './novedades-nomina-list.component.html',
  styleUrls: ['./novedades-nomina-list.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [
    CommonModule,
    RouterModule,
    FormsModule,
    HeaderActionsComponent
  ],
})
export class NovedadesNominaListComponent implements OnInit {

  private readonly api = inject(NovedadesNominaApi);
  private readonly router = inject(Router);
  private readonly exporterService = inject(NovedadesNominaExporterService);
  private readonly printService = inject(NovedadesNominaPrintService);
  public readonly session = inject(SessionService);

  items: NovedadNominaListDTO[] = [];
  loading = false;

  agencias: any[] = [];
  idAgencia: number | null = null;

  // filtros
  filtros = {
    documento: '',
    nombres: '',
    primerApellido: '',
    segundoApellido: '',
    concepto: '',
    estado: '',
    observacion: ''
  };
  filtrosAplicados = { ...this.filtros };

  get conceptosDisponibles(): string[] {
    return [...new Set(this.items.map(x => x.codigoConcepto).filter(Boolean))].sort();
  }

  get estadosDisponibles(): string[] {
    return [...new Set(this.items.map(x => x.estado).filter(Boolean))].sort();
  }

  buscar(): void {
    this.filtrosAplicados = { ...this.filtros };
  }

  limpiar(): void {
    this.filtros = {
      documento: '', nombres: '', primerApellido: '', segundoApellido: '',
      concepto: '', estado: '', observacion: ''
    };
    this.buscar();
  }

  get puedeEditar(): boolean {
    return this.session.tienePermiso('NOMINA_NOVEDADES_EDIT');
  }

  ngOnInit(): void {
    this.cargarAgencias();
  }

  private cargarAgencias(): void {
    this.agencias = this.session.getAgencias?.() ?? [];

    if (this.agencias.length === 1) {
      this.idAgencia = this.agencias[0].idAgencia;
      this.cargar();
      return;
    }

    if (this.agencias.length > 1) {
      this.idAgencia = this.agencias[0].idAgencia;
      this.cargar();
      return;
    }

    this.items = [];
  }

  cargar(): void {

    if (!this.idAgencia) {
      this.items = [];
      return;
    }

    this.loading = true;

    this.api.listar(this.idAgencia).subscribe({
      next: d => {
        this.items = d ?? [];
        this.loading = false;
      },
      error: err => {
        console.error(err);
        this.items = [];
        this.loading = false;
      }
    });
  }

  onAgenciaChange(): void {
    this.cargar();
  }

  get filtrados(): NovedadNominaListDTO[] {
    const f = this.filtrosAplicados;
    const contiene = (valor: string | undefined | null, filtro: string): boolean =>
      !filtro.trim() || (valor ?? '').toLocaleLowerCase().includes(filtro.trim().toLocaleLowerCase());

    return this.items.filter(x =>
      contiene(x.documentoEmpleado, f.documento) &&
      contiene(x.nombresEmpleado, f.nombres) &&
      contiene(x.primerApellidoEmpleado, f.primerApellido) &&
      contiene(x.segundoApellidoEmpleado, f.segundoApellido) &&
      (!f.concepto || x.codigoConcepto === f.concepto) &&
      (!f.estado || x.estado === f.estado) &&
      contiene(x.observacion, f.observacion)
    );
  }

  nuevo(): void {
    if (!this.puedeEditar) return;

    this.router.navigate(['/nomina/novedades/nuevo']);
  }

  editar(id: number): void {
    if (!this.puedeEditar) return;

    this.router.navigate(['/nomina/novedades', id]);
  }

  eliminar(item: NovedadNominaListDTO): void {
    if (!this.puedeEditar) return;

    const mensaje =
      `¿Eliminar novedad?\n\n` +
      `${item.nombreEmpleado ?? ''}\n` +
      `Concepto: ${item.codigoConcepto}`;

    const ok = confirm(mensaje);
    if (!ok) return;

    this.api.eliminar(item.idNovedad).subscribe({
      next: () => this.cargar(),
      error: () => alert('No se pudo eliminar.')
    });
  }

  exportar(): void {
    this.exporterService.exportar(this.filtrados);
  }

  imprimir(): void {
    this.printService.imprimir(this.filtrados);
  }
}
