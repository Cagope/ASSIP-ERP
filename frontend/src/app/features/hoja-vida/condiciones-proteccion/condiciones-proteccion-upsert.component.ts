import { DatosPersonalesApi } from '../datos-personales/datos-personales.api';
import {
  Component,
  EventEmitter,
  Input,
  OnChanges,
  OnInit,
  Output,
  SimpleChanges,
  inject,
  ChangeDetectionStrategy
} from '@angular/core';



import {
  FormBuilder,
  FormGroup,
  ReactiveFormsModule,
  Validators
} from '@angular/forms';

import {
  ActivatedRoute,
  Router
} from '@angular/router';

import {
  CondicionProteccion,
  CondicionesProteccionApi,
  nuevaCondicionProteccion
} from './condiciones-proteccion.api';

import {
  SessionService
} from '../../../core/auth/session.service';

/**
 * 🛡️ Componente Upsert — Condiciones de Protección
 * ------------------------------------------------------------
 * Reglas:
 *  - Cada persona puede tener un solo registro.
 *  - Todos los campos de condición se manejan como Sí / No.
 *  - Un registro nuevo inicia con todas las condiciones en false.
 *  - Puede funcionar como CRUD independiente o dentro del wizard.
 *  - El botón Guardar solo se habilita cuando el formulario es válido.
 */
@Component({
  selector:
    'app-condiciones-proteccion-upsert',

  standalone: true,

  imports: [
    ReactiveFormsModule
],

  templateUrl:
    './condiciones-proteccion-upsert.component.html',

  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrls: [
    './condiciones-proteccion-upsert.component.scss'
  ]
})
export class CondicionesProteccionUpsertComponent
  implements OnInit, OnChanges {

  @Output()
  formularioValido =
    new EventEmitter<boolean>();

  @Input()
  idDatosPersonal?: number;

  private readonly fb =
    inject(FormBuilder);

  private readonly route =
    inject(ActivatedRoute);

  private readonly router =
    inject(Router);

  private readonly api =
    inject(CondicionesProteccionApi);

  private readonly session =
    inject(SessionService);

  private readonly datosPersonalesApi = inject(DatosPersonalesApi);

  titularNombre = '';
  titularDocumento = '';
  cargandoTitular = false;
  errorTitular = '';

  form!: FormGroup;

  editando = false;

  cargando = false;

  guardando = false;

  eliminando = false;

  error = '';

  get puedeEditar(): boolean {
    return this.session.tienePermiso(
      'HOJAVIDA_PROTECCION_EDIT'
    );
  }

  /**
   * Mantiene el mismo contrato visual de los demás
   * formularios del wizard.
   */
  // El formulario reactivo se evalúa en cada detección de cambios.
  puedeGuardar(): boolean {
    return Boolean(this.form?.valid && !this.guardando && !this.cargando);
  }

  ngOnInit(): void {
    this.crearFormulario();
    this.configurarEscuchaEstado();

    const id =
      this.route.snapshot.paramMap.get(
        'id'
      );

    const idDatosPersonalParam =
      this.route.snapshot.queryParamMap.get(
        'idDatosPersonal'
      );

    if (id) {
      this.cargarRegistro(
        Number(id)
      );

      return;
    }

    const idPersona =
      idDatosPersonalParam
        ? Number(idDatosPersonalParam)
        : this.idDatosPersonal;

    if (
      idPersona != null
      && Number.isFinite(idPersona)
      && idPersona > 0
    ) {
      this.asignarPersona(
        idPersona
      );
    }

    queueMicrotask(() => {
      this.emitirValidez();
    });
  }

  // ============================================================
  // CAMBIOS DESDE EL WIZARD
  // ============================================================

  ngOnChanges(
    changes: SimpleChanges
  ): void {

    if (
      !changes['idDatosPersonal']
      || !this.idDatosPersonal
      || !this.form
    ) {
      return;
    }

    this.asignarPersona(
      this.idDatosPersonal
    );

    this.emitirValidez();
  }

  // ============================================================
  // FORMULARIO
  // ============================================================

  private crearFormulario(): void {
    const modelo =
      nuevaCondicionProteccion();

    this.form = this.fb.group({
      idCondicionProteccion: [
        modelo.idCondicionProteccion
        ?? null
      ],

      idDatosPersonal: [
        modelo.idDatosPersonal
        ?? null,
        Validators.required
      ],

      administraRecursosPublicos: [
        modelo.administraRecursosPublicos
        ?? false,
        Validators.required
      ],

      grupoProteccionEspecialConstitucional: [
        modelo
          .grupoProteccionEspecialConstitucional
        ?? false,
        Validators.required
      ],

      personaMayor60Anos: [
        modelo.personaMayor60Anos
        ?? false,
        Validators.required
      ],

      discapacidadFisica: [
        modelo.discapacidadFisica
        ?? false,
        Validators.required
      ],

      victimaConflictoArmado: [
        modelo.victimaConflictoArmado
        ?? false,
        Validators.required
      ],

      pobrezaExtrema: [
        modelo.pobrezaExtrema
        ?? false,
        Validators.required
      ],

      poblacionIndigena: [
        modelo.poblacionIndigena
        ?? false,
        Validators.required
      ],

      poblacionAfrodescendiente: [
        modelo.poblacionAfrodescendiente
        ?? false,
        Validators.required
      ],

      poblacionLgbtiqMas: [
        modelo.poblacionLgbtiqMas
        ?? false,
        Validators.required
      ],

      perteneceGrupoProteccionConstitucional: [
        modelo
          .perteneceGrupoProteccionConstitucional
        ?? false,
        Validators.required
      ],

      observaciones: [
        modelo.observaciones
        ?? null
      ],

      fkSeguridadCreacion: [
        modelo.fkSeguridadCreacion
        ?? null
      ],

      fechaCreacion: [
        modelo.fechaCreacion
        ?? null
      ],

      fkSeguridadEdicion: [
        modelo.fkSeguridadEdicion
        ?? null
      ],

      fechaEdicion: [
        modelo.fechaEdicion
        ?? null
      ]
    });

    this.emitirValidez();
  }

  private configurarEscuchaEstado(): void {
    this.form.statusChanges.subscribe(
      () => {
        this.emitirValidez();
      }
    );
  }

  private asignarPersona(
    idDatosPersonal: number
  ): void {

    this.form.get(
      'idDatosPersonal'
    )?.setValue(
      idDatosPersonal
    );

    this.form.updateValueAndValidity({
      emitEvent: true
    });
    this.cargarTitular(idDatosPersonal);
  }


  private cargarTitular(idDatosPersonal: number): void {
    if (!Number.isFinite(idDatosPersonal) || idDatosPersonal <= 0) return;
    this.titularNombre = '';
    this.titularDocumento = '';
    this.errorTitular = '';
    this.cargandoTitular = true;
    this.datosPersonalesApi.obtener(idDatosPersonal).subscribe({
      next: persona => {
        if (Number(this.form.get('idDatosPersonal')?.value) !== idDatosPersonal) return;
        this.titularNombre = [persona.nombres, persona.primerApellido, persona.segundoApellido]
          .filter(Boolean).join(' ').trim();
        this.titularDocumento = persona.documento ?? '';
      },
      error: () => {
        this.errorTitular = 'No fue posible consultar los datos del titular.';
        this.cargandoTitular = false;
      },
      complete: () => { this.cargandoTitular = false; }
    });
  }

  private emitirValidez(): void {
    this.formularioValido.emit(
      this.form?.valid ?? false
    );
  }

  // ============================================================
  // CARGAR REGISTRO
  // ============================================================

  private cargarRegistro(
    idCondicionProteccion: number
  ): void {

    if (
      !Number.isFinite(
        idCondicionProteccion
      )
      || idCondicionProteccion <= 0
    ) {
      this.error =
        'El identificador de la condición de protección no es válido.';

      this.emitirValidez();
      return;
    }

    this.editando = true;
    this.cargando = true;
    this.error = '';

    this.api.obtener(
      idCondicionProteccion
    )
      .subscribe({
        next: data => {
          this.form.patchValue({
            idCondicionProteccion:
              data.idCondicionProteccion,

            idDatosPersonal:
              data.idDatosPersonal,

            administraRecursosPublicos:
              data.administraRecursosPublicos
              ?? false,

            grupoProteccionEspecialConstitucional:
              data
                .grupoProteccionEspecialConstitucional
              ?? false,

            personaMayor60Anos:
              data.personaMayor60Anos
              ?? false,

            discapacidadFisica:
              data.discapacidadFisica
              ?? false,

            victimaConflictoArmado:
              data.victimaConflictoArmado
              ?? false,

            pobrezaExtrema:
              data.pobrezaExtrema
              ?? false,

            poblacionIndigena:
              data.poblacionIndigena
              ?? false,

            poblacionAfrodescendiente:
              data.poblacionAfrodescendiente
              ?? false,

            poblacionLgbtiqMas:
              data.poblacionLgbtiqMas
              ?? false,

            perteneceGrupoProteccionConstitucional:
              data
                .perteneceGrupoProteccionConstitucional
              ?? false,

            observaciones:
              data.observaciones
              ?? null,

            fkSeguridadCreacion:
              data.fkSeguridadCreacion
              ?? null,

            fechaCreacion:
              data.fechaCreacion
              ?? null,

            fkSeguridadEdicion:
              data.fkSeguridadEdicion
              ?? null,

            fechaEdicion:
              data.fechaEdicion
              ?? null
          });

          if (data.idDatosPersonal != null) {
            this.cargarTitular(Number(data.idDatosPersonal));
          }

          this.form.markAsPristine();
          this.form.markAsUntouched();

          queueMicrotask(() => {
            this.emitirValidez();
          });
        },

        error: err => {
          console.error(
            'Error al cargar condiciones de protección:',
            err
          );

          this.error =
            'No fue posible cargar las condiciones de protección.';
        },

        complete: () => {
          this.cargando = false;
        }
      });
  }

  // ============================================================
  // GUARDAR / ACTUALIZAR
  // ============================================================

  guardar(): void {

    this.error = '';

    if (!this.puedeEditar) {
      return;
    }

    if (
      !this.form.get(
        'idDatosPersonal'
      )?.value
      && this.idDatosPersonal
    ) {
      this.asignarPersona(
        this.idDatosPersonal
      );
    }

    if (this.form.invalid) {
      this.form.markAllAsTouched();

      alert(
        '⚠️ Complete los campos obligatorios antes de guardar.'
      );

      this.emitirValidez();
      return;
    }

    // Desde aquí continúa exactamente como está.

    const raw =
      this.construirPayload();

    const id =
      this.form.get(
        'idCondicionProteccion'
      )?.value;

    this.guardando = true;

    const accion =
      this.editando && id
        ? this.api.actualizar(
            Number(id),
            raw
          )
        : this.api.crear(
            raw
          );

    accion.subscribe({
      next: respuesta => {
        alert(
          '✅ Condiciones de protección guardadas correctamente.'
        );

        this.form.patchValue(
          respuesta
        );

        this.form.markAsPristine();
        this.form.markAsUntouched();

        this.emitirValidez();

        if (this.idDatosPersonal) {
          console.log(
            'Condiciones de protección vinculadas a la persona:',
            this.idDatosPersonal
          );

          return;
        }

        this.router.navigate([
          '/hoja-vida/condiciones-proteccion'
        ]);
      },

      error: err => {
        console.error(
          'Error al guardar condiciones de protección:',
          err
        );

        this.error =
          err?.error?.message
          ?? err?.error?.mensaje
          ?? 'No fue posible guardar las condiciones de protección.';
      },

      complete: () => {
        this.guardando = false;
      }
    });
  }

  private construirPayload():
    CondicionProteccion {

    const raw =
      this.form.getRawValue();

    return {
      idCondicionProteccion:
        raw.idCondicionProteccion
        ?? null,

      idDatosPersonal:
        Number(
          raw.idDatosPersonal
        ),

      administraRecursosPublicos:
        Boolean(
          raw.administraRecursosPublicos
        ),

      grupoProteccionEspecialConstitucional:
        Boolean(
          raw
            .grupoProteccionEspecialConstitucional
        ),

      personaMayor60Anos:
        Boolean(
          raw.personaMayor60Anos
        ),

      discapacidadFisica:
        Boolean(
          raw.discapacidadFisica
        ),

      victimaConflictoArmado:
        Boolean(
          raw.victimaConflictoArmado
        ),

      pobrezaExtrema:
        Boolean(
          raw.pobrezaExtrema
        ),

      poblacionIndigena:
        Boolean(
          raw.poblacionIndigena
        ),

      poblacionAfrodescendiente:
        Boolean(
          raw.poblacionAfrodescendiente
        ),

      poblacionLgbtiqMas:
        Boolean(
          raw.poblacionLgbtiqMas
        ),

      perteneceGrupoProteccionConstitucional:
        Boolean(
          raw
            .perteneceGrupoProteccionConstitucional
        ),

      observaciones:
        this.limpiarTexto(
          raw.observaciones
        ),

      fkSeguridadCreacion:
        raw.fkSeguridadCreacion
        ?? null,

      fechaCreacion:
        raw.fechaCreacion
        ?? null,

      fkSeguridadEdicion:
        raw.fkSeguridadEdicion
        ?? null,

      fechaEdicion:
        raw.fechaEdicion
        ?? null
    };
  }

  // ============================================================
  // ELIMINAR REGISTRO EXISTENTE
  // ============================================================

  eliminar(): void {
    if (!this.editando || !this.puedeEditar || this.guardando || this.cargando || this.eliminando) {
      return;
    }

    const id = Number(this.form.get('idCondicionProteccion')?.value);
    if (!Number.isInteger(id) || id <= 0 || !this.titularNombre || !this.titularDocumento) {
      this.error = 'No fue posible verificar el registro y su titular antes de eliminar.';
      return;
    }

    const confirmado = window.confirm(
      `¿Está seguro de ELIMINAR las condiciones de protección de ${this.titularNombre}, ` +
      `documento ${this.titularDocumento}?\n\nEsta operación no se puede deshacer.`
    );

    if (!confirmado) {
      return;
    }

    this.error = '';
    this.eliminando = true;

    this.api.eliminar(id).subscribe({
      next: () => {
        window.alert('Las condiciones de protección fueron eliminadas correctamente.');
        this.volver();
      },
      error: err => {
        console.error('Error al eliminar condiciones de protección:', err);
        this.error = err?.error?.message
          ?? err?.error?.mensaje
          ?? 'No fue posible eliminar las condiciones de protección. Verifique las dependencias del registro.';
        this.eliminando = false;
      },
      complete: () => {
        this.eliminando = false;
      }
    });
  }

  // ============================================================
  // NAVEGACIÓN
  // ============================================================

  volver(): void {
    this.router.navigate([
      '/hoja-vida/condiciones-proteccion'
    ]);
  }

  // ============================================================
  // UTILIDADES
  // ============================================================

  private limpiarTexto(
    valor:
      string
      | null
      | undefined
  ): string | null {

    const texto =
      String(
        valor ?? ''
      ).trim();

    return texto.length > 0
      ? texto
      : null;
  }
}
