import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, RouterModule } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { HeaderActionsComponent } from '../../../shared/header-actions/header-actions.component';
import { SessionService } from '../../../core/auth/session.service';

import {
  EventosLiquidacionApi,
  EventoLiquidacionListDTO
} from './eventos-liquidacion.api';


@Component({
  standalone: true,
  selector: 'app-eventos-liquidacion',
  imports: [CommonModule, FormsModule, RouterModule, HeaderActionsComponent],
  templateUrl: './eventos-liquidacion.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrls: ['./eventos-liquidacion.component.scss']
})
export class EventosLiquidacionComponent implements OnInit {

  private readonly api = inject(EventosLiquidacionApi);
  private readonly router = inject(Router);
  private readonly session = inject(SessionService);

  rows: EventoLiquidacionListDTO[] = [];
  rowsFiltradas: EventoLiquidacionListDTO[] = [];

  readonly sessionAgencias = this.session.getAgencias?.() ?? [];
  agenciaSeleccionada: number | null = null;
  filtros = {
    documento: '', nombres: '', primerApellido: '', segundoApellido: '',
    tipoEvento: '', estado: '', soporte: ''
  };
  filtrosAplicados = { ...this.filtros };

  get tiposDisponibles(): string[] {
    return [...new Set(this.rows.map(r => r.tipoEvento).filter(Boolean))].sort();
  }

  get estadosDisponibles(): string[] {
    return [...new Set(this.rows.map(r => r.estado).filter(Boolean))].sort();
  }

  buscar(): void {
    this.filtrosAplicados = { ...this.filtros };
    this.filtrar();
  }

  limpiar(): void {
    this.filtros = {
      documento: '', nombres: '', primerApellido: '', segundoApellido: '',
      tipoEvento: '', estado: '', soporte: ''
    };
    this.buscar();
  }

  onAgenciaChange(): void {
    this.filtrar();
  }
  cargando = false;
  error = '';

  get puedeEditar(): boolean {
    return this.session.tienePermiso('NOMINA_PARAMETROS_EDIT');
  }

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando = true;
    this.error = '';

    this.api.listar().subscribe({
      next: (data) => {
        this.rows = data ?? [];
        this.filtrar();
        this.cargando = false;
      },
      error: (err) => {
        console.error(err);
        this.error = err?.error?.message || 'Error cargando eventos de liquidación.';
        this.rows = [];
        this.rowsFiltradas = [];
        this.cargando = false;
      }
    });
  }

  filtrar(): void {
    const f = this.filtrosAplicados;
    const contiene = (valor: string | null | undefined, filtro: string): boolean =>
      !filtro.trim() || (valor ?? '').toLocaleLowerCase().includes(filtro.trim().toLocaleLowerCase());

    const agenciasPermitidas = new Set(this.sessionAgencias.map(a => Number(a.idAgencia)));
    this.rowsFiltradas = this.rows.filter(r =>
      agenciasPermitidas.has(Number(r.idAgencia)) &&
      (this.agenciaSeleccionada === null || Number(r.idAgencia) === Number(this.agenciaSeleccionada)) &&
      contiene(r.documentoEmpleado, f.documento) &&
      contiene(r.nombresEmpleado, f.nombres) &&
      contiene(r.primerApellidoEmpleado, f.primerApellido) &&
      contiene(r.segundoApellidoEmpleado, f.segundoApellido) &&
      (!f.tipoEvento || r.tipoEvento === f.tipoEvento) &&
      (!f.estado || r.estado === f.estado) &&
      contiene(r.numeroSoporte, f.soporte)
    );
  }

  nuevo(): void {
    if (!this.puedeEditar) return;

    this.router.navigate(['/nomina/eventos-liquidacion/nuevo']);
  }

  editar(row: EventoLiquidacionListDTO): void {
    if (!this.puedeEditar) return;

    this.router.navigate([
      '/nomina/eventos-liquidacion',
      row.idEventoLiquidacion,
      'editar'
    ]);
  }

  eliminar(row: EventoLiquidacionListDTO): void {
    if (!this.puedeEditar) return;

    const ok = confirm(
      `¿Desea eliminar el evento ${row.idEventoLiquidacion}?`
    );
    if (!ok) return;

    this.api.eliminar(row.idEventoLiquidacion).subscribe({
      next: () => this.cargar(),
      error: (err) => {
        console.error(err);
        alert(err?.error?.message || 'No fue posible eliminar el evento.');
      }
    });
  }

  getBadgeClass(estado: string | null | undefined): string {
    switch ((estado || '').toUpperCase()) {
      case 'ACTIVO':
        return 'badge bg-success';
      default:
        return 'badge bg-light text-dark';
    }
  }
}
