import {
  Component,
  OnInit,
  inject,
  ChangeDetectionStrategy
} from '@angular/core';

import {
  CommonModule
} from '@angular/common';

import {
  FormsModule
} from '@angular/forms';

import {
  Router
} from '@angular/router';

import {
  HeaderActionsComponent
} from '../../../../../shared/header-actions/header-actions.component';

import {
  EvaluacionCarteraApi
} from '../evaluacion-cartera.api';

import {
  SessionService
} from '../../../../../core/auth/session.service';

import {
  EvaluacionCartera,
  EvaluacionCarteraGuardar,
  EstadoEvaluacionCartera,
  ESTADO_EVALUACION_DESCRIPCION
} from '../evaluacion-cartera.models';


@Component({
  selector: 'app-evaluacion-cartera-list',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    HeaderActionsComponent
  ],
  templateUrl: './evaluacion-cartera-list.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './evaluacion-cartera-list.component.scss'
})
export class EvaluacionCarteraListComponent implements OnInit {

  private readonly api =
    inject(EvaluacionCarteraApi);

  private readonly router =
    inject(Router);

  private readonly session =
    inject(SessionService);

  get puedeEditar(): boolean {
    return this.session.tienePermiso(
      'CARTERA_EVALUACION_EDIT'
    );
  }

  // =========================================================
  // DATOS
  // =========================================================

  evaluaciones:
    EvaluacionCartera[] = [];

  evaluacionesFiltradas:
    EvaluacionCartera[] = [];

  cargando = false;

  guardando = false;

  error = '';

  mensaje = '';

  // =========================================================
  // NUEVA EVALUACIÓN
  // =========================================================

  mostrarNuevaEvaluacion = false;

  nuevaEvaluacion:
    EvaluacionCarteraGuardar =
      this.crearModeloNuevaEvaluacion();

  // Año y mes de la nueva evaluación; la fecha se genera automáticamente.
  nuevoAnio = String(new Date().getFullYear());

  nuevoMes = '';

  get fechaCorteNuevaEvaluacion(): string {
    const anio = Number(this.nuevoAnio);
    const mes = Number(this.nuevoMes);

    if (!Number.isInteger(anio) || anio < 1900 || anio > 9999 ||
        !Number.isInteger(mes) || mes < 1 || mes > 12) {
      return '';
    }

    const ultimoDia = new Date(anio, mes, 0).getDate();
    return `${anio}-${String(mes).padStart(2, '0')}-${String(ultimoDia).padStart(2, '0')}`;
  }

  // =========================================================
  // FILTROS
  // =========================================================

  filtroAnio = '';

  filtroMes = '';

  readonly meses = [
    { valor: '01', nombre: 'Enero' },
    { valor: '02', nombre: 'Febrero' },
    { valor: '03', nombre: 'Marzo' },
    { valor: '04', nombre: 'Abril' },
    { valor: '05', nombre: 'Mayo' },
    { valor: '06', nombre: 'Junio' },
    { valor: '07', nombre: 'Julio' },
    { valor: '08', nombre: 'Agosto' },
    { valor: '09', nombre: 'Septiembre' },
    { valor: '10', nombre: 'Octubre' },
    { valor: '11', nombre: 'Noviembre' },
    { valor: '12', nombre: 'Diciembre' }
  ];

  get aniosDisponibles(): number[] {
    const anios = new Set<number>();
    anios.add(new Date().getFullYear());
    for (const evaluacion of this.evaluaciones) {
      const anio = Number(evaluacion.fechaCorte?.slice(0, 4));
      if (Number.isInteger(anio) && anio > 1900) {
        anios.add(anio);
      }
    }
    return Array.from(anios).sort((a, b) => b - a);
  }

  filtroEstado = '';

  // =========================================================
  // PAGINACIÓN
  // =========================================================

  paginaActual = 1;

  tamanioPagina = 20;

  // =========================================================
  // INICIALIZACIÓN
  // =========================================================

  ngOnInit(): void {

    this.cargar();
  }

  // =========================================================
  // CARGAR
  // =========================================================

  cargar(): void {

    this.cargando = true;

    this.error = '';

    this.mensaje = '';

    this.api
      .listar()
      .subscribe({

        next: (
          data:
            EvaluacionCartera[]
        ) => {

          this.evaluaciones =
            data ?? [];

          this.aplicarFiltros();

          this.cargando = false;
        },

        error: (err) => {

          console.error(
            'Error cargando evaluaciones de cartera',
            err
          );

          this.evaluaciones = [];

          this.evaluacionesFiltradas = [];

          this.error =
            err?.error?.message
            || 'No fue posible cargar las evaluaciones de cartera.';

          this.cargando = false;
        }
      });
  }

  // =========================================================
  // NUEVO
  // =========================================================

  nuevo(): void {

    if (
      !this.puedeEditar
      || this.cargando
      || this.guardando
    ) {
      return;
    }

    this.error = '';

    this.mensaje = '';

    this.nuevaEvaluacion =
      this.crearModeloNuevaEvaluacion();

    this.nuevoAnio = String(new Date().getFullYear());
    this.nuevoMes = '';

    this.mostrarNuevaEvaluacion =
      true;
  }

  // =========================================================
  // CANCELAR NUEVO
  // =========================================================

  cancelarNuevo(): void {

    if (
      this.guardando
    ) {
      return;
    }

    this.error = '';

    this.mensaje = '';

    this.mostrarNuevaEvaluacion =
      false;

    this.nuevaEvaluacion =
      this.crearModeloNuevaEvaluacion();

    this.nuevoAnio = String(new Date().getFullYear());
    this.nuevoMes = '';
  }

  // =========================================================
  // CREAR EVALUACIÓN
  // =========================================================

  crearEvaluacion(): void {

    if (
      !this.puedeEditar
      || this.guardando
    ) {
      return;
    }

    this.error = '';

    this.mensaje = '';

    // El backend sigue recibiendo la fecha de corte ISO habitual.
    this.nuevaEvaluacion.fechaCorte = this.fechaCorteNuevaEvaluacion;

    const validacion =
      this.validarNuevaEvaluacion();

    if (
      validacion
    ) {

      this.error =
        validacion;

      return;
    }

    const dto:
      EvaluacionCarteraGuardar = {

        fechaCorte:
          this.nuevaEvaluacion
            .fechaCorte,

        /*
         * La evaluación utiliza las reglas activas
         * al momento de ejecutar el proceso.
         *
         * Este valor se conserva únicamente porque
         * actualmente la tabla y el DTO lo requieren.
         */
        versionMetodologia:
          'VIGENTE',

        fechaComiteRiesgos:
          null,

        numeroActaRiesgos:
          null,

        fechaConsejo:
          null,

        numeroActaConsejo:
          null,

        observaciones:
          null
      };

    this.guardando = true;

    this.api
      .crear(
        dto
      )
      .subscribe({

        next: (
          evaluacion:
            EvaluacionCartera
        ) => {

          this.guardando = false;

          this.mostrarNuevaEvaluacion =
            false;

          this.nuevaEvaluacion =
            this.crearModeloNuevaEvaluacion();

          this.router.navigate([
            '/cartera/evaluacion/evaluaciones',
            evaluacion.idEvaluacionCartera,
            'gestionar'
          ]);
        },

        error: (err) => {

          console.error(
            'Error creando evaluación de cartera',
            err
          );

          this.error =
            err?.error?.message
            || 'No fue posible iniciar la evaluación de cartera.';

          this.guardando = false;
        }
      });
  }

  // =========================================================
  // BUSCAR
  // =========================================================

  buscar(): void {

    this.paginaActual = 1;

    this.aplicarFiltros();
  }

  // =========================================================
  // LIMPIAR
  // =========================================================

  limpiar(): void {

    this.filtroAnio = '';

    this.filtroMes = '';

    this.filtroEstado = '';

    this.paginaActual = 1;

    this.aplicarFiltros();
  }

  // =========================================================
  // APLICAR FILTROS
  // =========================================================

  private aplicarFiltros(): void {

    const anio = this.filtroAnio.trim();

    const mes = this.filtroMes.trim();

    const estado =
      this.filtroEstado
        .trim();

    this.evaluacionesFiltradas =
      this.evaluaciones
        .filter(
          evaluacion => {

            const fechaCorte = evaluacion.fechaCorte ?? '';

            const cumpleAnio =
              !anio || fechaCorte.slice(0, 4) === anio;

            const cumpleMes =
              !mes || fechaCorte.slice(5, 7) === mes;

            const cumpleEstado =
              !estado
              || evaluacion.estado
              === estado;

            return (
              cumpleAnio
              && cumpleMes
              && cumpleEstado
            );
          }
        );

    this.ajustarPaginaActual();
  }

  // =========================================================
  // REGISTROS DE LA PÁGINA
  // =========================================================

  get evaluacionesPagina():
    EvaluacionCartera[] {

    const inicio =
      (
        this.paginaActual
        - 1
      )
      * this.tamanioPagina;

    const fin =
      inicio
      + this.tamanioPagina;

    return (
      this.evaluacionesFiltradas
        .slice(
          inicio,
          fin
        )
    );
  }

  // =========================================================
  // TOTAL PÁGINAS
  // =========================================================

  get totalPaginas(): number {

    if (
      this.evaluacionesFiltradas
        .length === 0
    ) {
      return 1;
    }

    return Math.ceil(
      this.evaluacionesFiltradas
        .length
      / this.tamanioPagina
    );
  }

  // =========================================================
  // TOTAL REGISTROS
  // =========================================================

  get totalRegistros(): number {

    return (
      this.evaluacionesFiltradas
        .length
    );
  }

  // =========================================================
  // PÁGINA ANTERIOR
  // =========================================================

  paginaAnterior(): void {

    if (
      this.paginaActual
      <= 1
    ) {
      return;
    }

    this.paginaActual--;
  }

  // =========================================================
  // PÁGINA SIGUIENTE
  // =========================================================

  paginaSiguiente(): void {

    if (
      this.paginaActual
      >= this.totalPaginas
    ) {
      return;
    }

    this.paginaActual++;
  }

  // =========================================================
  // AJUSTAR PÁGINA
  // =========================================================

  private ajustarPaginaActual(): void {

    if (
      this.paginaActual
      > this.totalPaginas
    ) {

      this.paginaActual =
        this.totalPaginas;
    }

    if (
      this.paginaActual
      < 1
    ) {

      this.paginaActual =
        1;
    }
  }

  // =========================================================
  // DESCRIPCIÓN ESTADO
  // =========================================================

  descripcionEstado(
    estado:
      EstadoEvaluacionCartera
  ): string {

    return (
      ESTADO_EVALUACION_DESCRIPCION[
        estado
      ]
      ?? estado
    );
  }

  // =========================================================
  // GESTIONAR
  // =========================================================

  gestionar(
    evaluacion:
      EvaluacionCartera
  ): void {

    this.router.navigate([
      '/cartera/evaluacion/evaluaciones',
      evaluacion.idEvaluacionCartera,
      'gestionar'
    ]);
  }

  // =========================================================
  // VALIDAR NUEVA EVALUACIÓN
  // =========================================================

  private validarNuevaEvaluacion():
    string | null {

    if (
      !this.nuevaEvaluacion
        .fechaCorte
    ) {

      return (
        'Debe seleccionar el año y el mes de corte.'
      );
    }

    const fecha =
      new Date(
        `${this.nuevaEvaluacion.fechaCorte}T00:00:00`
      );

    if (
      Number.isNaN(
        fecha.getTime()
      )
    ) {

      return (
        'La fecha de corte no es válida.'
      );
    }

    const ultimoDiaMes =
      new Date(
        fecha.getFullYear(),
        fecha.getMonth() + 1,
        0
      );

    if (
      fecha.getDate()
      !== ultimoDiaMes.getDate()
    ) {

      return (
        'La fecha de corte debe corresponder al último día del mes.'
      );
    }

    const yaExiste =
      this.evaluaciones
        .some(
          evaluacion =>
            evaluacion.fechaCorte
            === this.nuevaEvaluacion
              .fechaCorte
        );

    if (
      yaExiste
    ) {

      return (
        'Ya existe una evaluación de cartera para la fecha de corte seleccionada.'
      );
    }

    return null;
  }

  // =========================================================
  // MODELO NUEVO
  // =========================================================

  private crearModeloNuevaEvaluacion():
    EvaluacionCarteraGuardar {

    return {

      fechaCorte:
        '',

      /*
       * Valor interno.
       *
       * No se presenta al usuario.
       * Las reglas utilizadas serán las reglas
       * activas cuando se ejecute la evaluación.
       */
      versionMetodologia:
        'VIGENTE',

      fechaComiteRiesgos:
        null,

      numeroActaRiesgos:
        null,

      fechaConsejo:
        null,

      numeroActaConsejo:
        null,

      observaciones:
        null
    };
  }
}
