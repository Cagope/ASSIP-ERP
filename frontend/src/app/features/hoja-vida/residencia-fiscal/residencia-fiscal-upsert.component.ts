import {
  Component,
  OnInit,
  OnChanges,
  Input,
  Output,
  EventEmitter,
  SimpleChanges,
  computed,
  inject,
  ChangeDetectionStrategy
} from '@angular/core';



import {
  ReactiveFormsModule,
  FormBuilder,
  FormGroup,
  Validators
} from '@angular/forms';

import {
  ActivatedRoute,
  Router
} from '@angular/router';

import {
  ResidenciaFiscalApi,
  ResidenciaFiscal
} from './residencia-fiscal.api';

import {
  SessionService
} from '../../../core/auth/session.service';
import { DatosPersonalesApi } from '../datos-personales/datos-personales.api';

@Component({
  selector: 'app-residencia-fiscal-upsert',
  standalone: true,
  imports: [
    ReactiveFormsModule
],
  templateUrl:
    './residencia-fiscal-upsert.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrls: [
    './residencia-fiscal-upsert.component.scss'
  ]
})
export class ResidenciaFiscalUpsertComponent
  implements OnInit, OnChanges {

  @Input()
  idDatosPersonal?: number;

  @Output()
  formularioValido =
    new EventEmitter<boolean>();

  private readonly fb =
    inject(FormBuilder);

  private readonly route =
    inject(ActivatedRoute);

  private readonly router =
    inject(Router);

  private readonly api =
    inject(ResidenciaFiscalApi);

  private readonly session =
    inject(SessionService);

  private readonly datosPersonalesApi = inject(DatosPersonalesApi);

  titularNombre = '';
  titularDocumento = '';
  titularVerificado = false;
  eliminando = false;

  form!: FormGroup;

  editando = false;

  get puedeEditar(): boolean {
    return this.session.tienePermiso(
      'HOJAVIDA_FISCAL_EDIT'
    );
  }

  puedeGuardar = computed(
    () => this.form?.valid ?? false
  );

  // ============================================================
  // INIT
  // ============================================================

  ngOnInit(): void {

    this.crearFormulario();

    const id =
      this.route.snapshot.paramMap.get('id');

    const idDatosPersonalParam =
      this.route.snapshot.queryParamMap.get(
        'idDatosPersonal'
      );

    if (id) {

      this.editando = true;

      this.api.obtener(+id)
        .subscribe({

          next: data => {

            this.form.patchValue(data);
            this.cargarTitular(data.idDatosPersonal);

            this.configurarReglasFormulario();

            queueMicrotask(() => {
              this.formularioValido.emit(
                this.form.valid
              );
            });

          },

          error: err =>
            console.error(
              'Error cargando residencia fiscal',
              err
            )

        });

    } else {

      const idPersona =
        idDatosPersonalParam
          ? Number(idDatosPersonalParam)
          : this.idDatosPersonal;

      if (idPersona) {

        this.form
          .get('idDatosPersonal')
          ?.setValue(idPersona);
        this.cargarTitular(idPersona);

      }

      queueMicrotask(() => {

        this.formularioValido.emit(
          this.form.valid
        );

      });

    }

    this.form.statusChanges.subscribe(() => {

      this.formularioValido.emit(
        this.form.valid
      );

    });

    this.configurarListeners();
    this.configurarReglasFormulario();

  }

  // ============================================================
  // CAMBIOS WIZARD
  // ============================================================

  ngOnChanges(
    changes: SimpleChanges
  ): void {

    if (
      changes['idDatosPersonal']
      && this.idDatosPersonal
      && this.form
    ) {

      this.form
        .get('idDatosPersonal')
        ?.setValue(this.idDatosPersonal);

      this.cargarTitular(this.idDatosPersonal);

      this.formularioValido.emit(
        this.form.valid
      );

    }

  }

  // ============================================================
  // FORMULARIO
  // ============================================================

  private crearFormulario(): void {

    this.form = this.fb.group({

      idResidenciaFiscal: [null],

      idDatosPersonal: [
        null,
        Validators.required
      ],

      ciudadanoEstadosUnidos: [
        false
      ],

      residenteFiscalEstadosUnidos: [
        false
      ],

      residenteFiscalExterior: [
        false
      ],

      paisResidenciaFiscal: [''],

      ciudadResidenciaFiscal: [''],

      direccionResidenciaFiscal: [''],

      tipoIdentificacionFiscal: [''],

      numeroIdentificacionFiscal: [''],

      observaciones: ['']

    });

  }

  // ============================================================
  // LISTENERS
  // ============================================================

  private configurarListeners(): void {

    this.form
      .get('residenteFiscalExterior')
      ?.valueChanges
      .subscribe(() => {

        this.configurarReglasFormulario();

      });

    this.form
      .get('residenteFiscalEstadosUnidos')
      ?.valueChanges
      .subscribe(() => {

        this.configurarReglasFormulario();

      });

  }

  // ============================================================
  // REGLAS
  // ============================================================

  private configurarReglasFormulario(): void {

    const exterior =
      this.form.get(
        'residenteFiscalExterior'
      );

    const usa =
      this.form.get(
        'residenteFiscalEstadosUnidos'
      );

    const pais =
      this.form.get(
        'paisResidenciaFiscal'
      );

    const ciudad =
      this.form.get(
        'ciudadResidenciaFiscal'
      );

    const direccion =
      this.form.get(
        'direccionResidenciaFiscal'
      );

    const tipo =
      this.form.get(
        'tipoIdentificacionFiscal'
      );

    const numero =
      this.form.get(
        'numeroIdentificacionFiscal'
      );

    // --------------------------------------------------------

    if (exterior?.value) {

      pais?.enable({ emitEvent: false });
      ciudad?.enable({ emitEvent: false });
      direccion?.enable({ emitEvent: false });

      pais?.setValidators([
        Validators.required
      ]);

    } else {

      pais?.reset();
      ciudad?.reset();
      direccion?.reset();

      pais?.clearValidators();

      pais?.disable({ emitEvent: false });
      ciudad?.disable({ emitEvent: false });
      direccion?.disable({ emitEvent: false });

    }

    // --------------------------------------------------------

    if (usa?.value) {

      tipo?.enable({ emitEvent: false });
      numero?.enable({ emitEvent: false });

      tipo?.setValidators([
        Validators.required
      ]);

      numero?.setValidators([
        Validators.required
      ]);

    } else {

      tipo?.reset();
      numero?.reset();

      tipo?.clearValidators();
      numero?.clearValidators();

      tipo?.disable({ emitEvent: false });
      numero?.disable({ emitEvent: false });

    }

    pais?.updateValueAndValidity({
      emitEvent: false
    });

    tipo?.updateValueAndValidity({
      emitEvent: false
    });

    numero?.updateValueAndValidity({
      emitEvent: false
    });

  }

  // ============================================================
  // GUARDAR
  // ============================================================

  guardar(): void {

    if (!this.puedeEditar || !this.titularVerificado) {
      alert('Debe verificarse el titular antes de guardar.');
      return;
    }

    if (this.form.invalid) {

      this.form.markAllAsTouched();

      alert(
        'Complete los campos obligatorios.'
      );

      return;
    }

    if (
      !this.form.get('idDatosPersonal')
        ?.value
      &&
      this.idDatosPersonal
    ) {

      this.form
        .get('idDatosPersonal')
        ?.setValue(
          this.idDatosPersonal
        );

    }

    const dto = this.form.getRawValue() as ResidenciaFiscal;

    const id =
      this.form.get(
        'idResidenciaFiscal'
      )?.value;

    const accion =
      this.editando && id
        ? this.api.actualizar(
            id,
            dto
          )
        : this.api.crear(dto);

    accion.subscribe({

      next: () => {

        alert(
          'Residencia fiscal guardada correctamente.'
        );

        if (!this.idDatosPersonal) {

          this.router.navigate([
            '/hoja-vida/residencia-fiscal'
          ]);

        }

      },

      error: err =>
        console.error(
          'Error guardando residencia fiscal',
          err
        )

    });

  }

  // ============================================================
  // TITULAR DEL REGISTRO
  // ============================================================

  private cargarTitular(idDatosPersonal: number): void {
    this.titularVerificado = false;
    this.titularNombre = '';
    this.titularDocumento = '';

    if (!idDatosPersonal) return;

    this.datosPersonalesApi.obtener(idDatosPersonal).subscribe({
      next: persona => {
        // Evita mostrar datos de una consulta anterior si cambió el titular.
        if (Number(this.form.get('idDatosPersonal')?.value) !== Number(idDatosPersonal)) return;
        this.titularNombre = [persona.nombres, persona.primerApellido, persona.segundoApellido]
          .filter(Boolean).join(' ').trim();
        this.titularDocumento = persona.documento ?? '';
        this.titularVerificado = !!this.titularDocumento;
      },
      error: () => {
        this.titularVerificado = false;
        alert('No fue posible verificar el asociado de esta residencia fiscal.');
      }
    });
  }

  // ============================================================
  // ELIMINAR
  // ============================================================

  eliminar(): void {
    if (!this.editando || !this.puedeEditar || this.eliminando || !this.titularVerificado) return;

    const id = Number(this.form.get('idResidenciaFiscal')?.value);
    if (!id) return;

    const confirmado = window.confirm(
      `¿Confirma la eliminación de la residencia fiscal de ${this.titularNombre}, ` +
      `documento ${this.titularDocumento}?\n\n` +
      'Esta operación no eliminará los Datos Personales del asociado.'
    );
    if (!confirmado) return;

    this.eliminando = true;
    this.api.eliminar(id).subscribe({
      next: () => {
        this.eliminando = false;
        alert('Residencia fiscal eliminada correctamente.');
        this.router.navigate(['/hoja-vida/residencia-fiscal']);
      },
      error: err => {
        this.eliminando = false;
        if (err.status === 409 || err.status === 400) {
          alert('No se puede eliminar el registro. Verifique sus dependencias.');
        } else {
          alert('No se pudo eliminar la residencia fiscal.');
        }
      }
    });
  }

  // ============================================================
  // VOLVER
  // ============================================================

  volver(): void {

    this.router.navigate([
      '/hoja-vida/residencia-fiscal'
    ]);

  }

}
