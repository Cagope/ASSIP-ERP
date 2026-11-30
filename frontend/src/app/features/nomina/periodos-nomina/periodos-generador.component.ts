import { MensajesUiService } from '../../../shared/services/mensajes-ui.service';
import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';

import { FormsModule } from '@angular/forms';
import { RouterModule, Router } from '@angular/router';

import { GeneralApi } from '../../../shared/general/general.api';
import { PeriodosGeneradorApi } from './periodos-generador.api';
import { SessionService } from '../../../core/auth/session.service';

@Component({
  standalone: true,
  selector: 'app-periodos-generador',
  templateUrl: './periodos-generador.component.html',
  styleUrls: ['./periodos-generador.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [FormsModule, RouterModule],
})
export class PeriodosGeneradorComponent implements OnInit {
  private readonly mensajesUi = inject(MensajesUiService);


  private readonly api = inject(PeriodosGeneradorApi);
  private readonly generalApi = inject(GeneralApi);
  private readonly router = inject(Router);
  private readonly session = inject(SessionService);

  loading = false;

  get puedeEditar(): boolean {
    return this.session.tienePermiso('NOMINA_PARAMETROS_EDIT');
  }

  agencias: any[] = [];

  // ✅ captura completa
  form = {
    idAgencia: null as number | null,
    anio: new Date().getFullYear(),
    tipoPeriodo: 'QUINCENAL' // default recomendado
  };

  ngOnInit(): void {
    this.cargarAgencias();
  }

  // =========================
  // Cargar agencias
  // =========================
  cargarAgencias(): void {

    this.generalApi.listarAgencias().subscribe({
      next: (data: any[]) => this.agencias = data ?? [],
      error: (err: any) => {
        console.error('Error cargando agencias', err);
        this.agencias = [];
      }
    });
  }

  // =========================
  // Generar períodos
  // =========================
  generar(): void {

    if (!this.puedeEditar) {
      return;
    }

    if (!this.form.idAgencia) {
      this.mensajesUi.informar('La agencia es obligatoria.');
      return;
    }

    if (!this.form.anio) {
      this.mensajesUi.informar('El año es obligatorio.');
      return;
    }

    if (!this.form.tipoPeriodo) {
      this.mensajesUi.informar('Seleccione el tipo de período.');
      return;
    }

    this.loading = true;

    this.api.generar(this.form).subscribe({
      next: () => {
        this.loading = false;
        this.mensajesUi.informar('Períodos generados correctamente.');
        this.volver();
      },
      error: (err) => {
        console.error('Error generando períodos', err);
        this.loading = false;
        this.mensajesUi.informar('No se pudieron generar los períodos.');
      }
    });
  }

  // =========================
  // Volver
  // =========================
  volver(): void {
    this.router.navigate(['/nomina/periodos']);
  }
}
