import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';

import { Router } from '@angular/router';
import { SessionService } from '../../../core/auth/session.service';

import { HeaderActionsComponent } from '../../../shared/header-actions/header-actions.component';
import {
  TiposComprobantesApi,
  TipoComprobante
} from './tipos-comprobantes.api';

@Component({
  selector: 'app-tipos-comprobantes-list',
  standalone: true,
  imports: [HeaderActionsComponent],
  templateUrl: './tipos-comprobantes-list.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrls: ['./tipos-comprobantes-list.component.scss']
})
export class TiposComprobantesListComponent implements OnInit {

  private readonly api = inject(TiposComprobantesApi);
  private readonly router = inject(Router);
  private readonly session = inject(SessionService);

  get puedeAdministrar(): boolean {
    return this.session.tienePermiso('CONTABILIDAD_PARAMETRIZACION_ADMIN');
  }

  tipos: TipoComprobante[] = [];
  cargando = false;
  error = '';

  ngOnInit(): void {
    const retorno = this.router.getCurrentNavigation()?.extras.state?.['retornoMantenimiento']
      ?? history.state?.retornoMantenimiento;
    this.cargar(retorno !== true);
  }

  cargar(auditar = true): void {
    this.cargando = true;

    // ✅ CRUD ADMIN → TODOS (todas las agencias, activos + inactivos)
    this.api.listarTodos(auditar).subscribe({
      next: (data: TipoComprobante[]) => {
        this.tipos = data;
      },
      error: () => {
        this.error = 'Error al cargar tipos de comprobantes';
      },
      complete: () => {
        this.cargando = false;
      }
    });
  }

  nuevo(): void {
    this.router.navigate(['/contabilidad/tipos-comprobantes/nuevo']);
  }

  editar(t: TipoComprobante): void {
    this.router.navigate([
      '/contabilidad/tipos-comprobantes',
      t.tipoComprobante,
      t.idAgencia,
      'editar'
    ]);
  }

  cambiarEstado(t: TipoComprobante): void {
    const nuevoEstado = !t.comprobanteActivo;

    this.api
      .cambiarEstado(
        t.tipoComprobante,
        t.idAgencia,
        nuevoEstado
      )
      .subscribe(() => {
        t.comprobanteActivo = nuevoEstado;
      });
  }
}
