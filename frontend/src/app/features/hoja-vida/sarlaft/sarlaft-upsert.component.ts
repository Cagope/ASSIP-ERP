import { Component, OnInit, inject, signal, computed, ChangeDetectionStrategy } from '@angular/core';

import { FormBuilder, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { forkJoin } from 'rxjs';
import { tap } from 'rxjs/operators';

import { SarlaftApi, Sarlaft } from './sarlaft.api';
import { CatalogosApi, CodigoNombreDTO } from '../../../shared/catalogos/catalogos.api';
import { Output, EventEmitter, Input, OnChanges, SimpleChanges } from '@angular/core';
import { SessionService } from '../../../core/auth/session.service';
import { DatosPersonalesApi } from '../datos-personales/datos-personales.api';

/**
 * 🧾 Componente Upsert (Crear / Editar) — SARLAFT
 * ------------------------------------------------------------
 * Reglas:
 *  - Todo registro nuevo inicia con hoy en las fechas.
 *  - Si cambian “Sí / No”, se respetan los valores digitados.
 *  - Si la opción es “Sí”, se validan los campos relacionados.
 *  - Si la opción es “No”, se limpian los textos, fechas = hoy() y PEPS = “000”.
 *  - El botón Guardar solo se habilita cuando el formulario está válido.
 */
@Component({
  selector: 'app-sarlaft-upsert',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './sarlaft-upsert.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrls: ['./sarlaft-upsert.component.scss']
})
export class SarlaftUpsertComponent implements OnInit, OnChanges {
  @Output() formularioValido = new EventEmitter<boolean>();
  @Input() idDatosPersonal?: number;
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly api = inject(SarlaftApi);
  private readonly catalogos = inject(CatalogosApi);
  private readonly session = inject(SessionService);
  private readonly datosPersonalesApi = inject(DatosPersonalesApi);

  titularNombre = '';
  titularDocumento = '';
  titularVerificado = false;
  eliminando = false;

  form!: FormGroup;
  editando = false;

  get puedeEditar(): boolean {
    return this.session.tienePermiso(
      'HOJAVIDA_SARLAFT_EDIT'
    );
  }

  tiposPeps: CodigoNombreDTO[] = [];
  parentescos: CodigoNombreDTO[] = [];

  // ✅ Signal reactivo para habilitar botón guardar
  puedeGuardar = computed(() => this.form?.valid ?? false);

  ngOnInit(): void {
    this.crearFormulario();

    const id = this.route.snapshot.paramMap.get('id');
    const idDatosPersonalParam = this.route.snapshot.queryParamMap.get('idDatosPersonal');

    // 1️⃣ Cargar catálogos base (si aplica)
    this.cargarCatalogos().subscribe({
      next: () => {
        // 2️⃣ Si estamos editando
        if (id) {
          this.editando = true;
          this.api.obtener(+id).subscribe({
            next: (data) => {
              this.form.patchValue(data);
              this.cargarTitular(data.idDatosPersonal);
              // ✅ Emitir validez inicial
              queueMicrotask(() => {
                this.formularioValido.emit(this.form.valid);
              });
            },
            error: (err) => console.error('❌ Error al cargar SARLAFT:', err)
          });
        } else {
          // 🟢 Nuevo registro — desde wizard o query param
          const idDatosPersonal = idDatosPersonalParam
            ? Number(idDatosPersonalParam)
            : this.idDatosPersonal;

          if (idDatosPersonal) {
            this.form.get('idDatosPersonal')?.setValue(idDatosPersonal);
            this.cargarTitular(idDatosPersonal);
            this.form.updateValueAndValidity({ emitEvent: true }); // 🔹 nueva línea
          }

          // ✅ Emitir estado inicial del formulario
          queueMicrotask(() => {
            this.formularioValido.emit(this.form.valid);
          });
        }

        // 🟡 Escuchar cambios de validez en tiempo real
        this.form.statusChanges.subscribe(() => {
          this.formularioValido.emit(this.form.valid);
        });
      },
      error: (err) => console.error('❌ Error cargando catálogos SARLAFT:', err)
    });

    // ⚙️ Escuchar cambios específicos del formulario
    this.setupListeners();
  }

  // ================================================================
  // 🔗 Detectar cambios en el ID recibido desde el wizard
  // ================================================================
  ngOnChanges(changes: SimpleChanges): void {
    if (changes['idDatosPersonal'] && this.idDatosPersonal) {
      console.log('🔗 Recibido idDatosPersonal desde wizard:', this.idDatosPersonal);
      this.form?.get('idDatosPersonal')?.setValue(this.idDatosPersonal);
      this.cargarTitular(this.idDatosPersonal);
      this.form.updateValueAndValidity();
      this.formularioValido.emit(this.form.valid);
    }
  }

  private crearFormulario(): void {
    const hoy = this.hoyISO();

    this.form = this.fb.group({
      idSarlaft: [null],
      idDatosPersonal: [null, Validators.required],

      // 🟩 Exonerado UIAF
      exoneracionUiaf: [false],
      fechaExoneracion: [hoy],

      // 🟦 Asociado PEPS
      asociadoPeps: [false],
      tipoPeps: ['000'],
      observacionesPeps: ['', Validators.maxLength(300)],
      fechaInicialPeps: [hoy],
      fechaFinalPeps: [hoy],

      // 🟧 Familiares PEPS
      familiaPeps: [false],
      tipoFamiliaPeps: ['000'],
      codigoParentesco: ['0'],
      cedulaFamiliaPeps: ['', Validators.pattern(/^[0-9]*$/)],
      nombreFamiliaPeps: ['', Validators.maxLength(100)],

      // 🟨 Moneda extranjera
      monedaExtranjera: [false],
      observacionMonedaExtranjera: ['', Validators.maxLength(200)],

      // 🟫 Cuenta en el extranjero
      cuentaExtranjero: [false],
      tipoMonedaExtranjera: ['', Validators.maxLength(20)],
      numeroCuentaExtranjero: ['', Validators.maxLength(30)],
      nombreBancoExtranjero: ['', Validators.maxLength(100)],
      ciudadCuentaExtranjero: ['', Validators.maxLength(50)],
      paisCuentaExtranjero: ['', Validators.maxLength(50)],

      // 🔒 Auditoría
      fkSeguridadCreacion: [1],
      fkSeguridadEdicion: [1],
    });

    // ✅ Emitir estado inicial
    this.formularioValido.emit(this.form.valid);

    // ✅ Escuchar cambios para actualizar botón “Siguiente”
    this.form.statusChanges.subscribe(() => {
      this.formularioValido.emit(this.form.valid);
    });
  }



  private cargarCatalogos() {
    return forkJoin({
      tiposPeps: this.catalogos.listarTiposPeps(),
      parentescos: this.catalogos.listarParentescos(),
    }).pipe(
      tap((res) => {
        this.tiposPeps = res.tiposPeps;
        this.parentescos = res.parentescos;
      })
    );
  }

  private setupListeners(): void {
    const hoy = this.hoyISO();

    // 🟩 Exonerado UIAF
    this.form.get('exoneracionUiaf')?.valueChanges.subscribe((val) => {
      if (val && !this.form.get('fechaExoneracion')?.value)
        this.form.get('fechaExoneracion')?.setValue(hoy);
      // si es “no”, no se borra
    });

    // 🟦 Asociado PEPS
    this.form.get('asociadoPeps')?.valueChanges.subscribe((val) => {
      if (val) {
        this.form.get('tipoPeps')?.addValidators(Validators.required);
        this.form.get('fechaInicialPeps')?.addValidators(Validators.required);
        this.form.get('fechaFinalPeps')?.addValidators(Validators.required);
      } else {
        this.form.patchValue({
          tipoPeps: '000',
          observacionesPeps: '',
          fechaInicialPeps: hoy,
          fechaFinalPeps: hoy
        });
        this.form.get('tipoPeps')?.clearValidators();
        this.form.get('fechaInicialPeps')?.clearValidators();
        this.form.get('fechaFinalPeps')?.clearValidators();
      }
      this.form.get('tipoPeps')?.updateValueAndValidity();
      this.form.get('fechaInicialPeps')?.updateValueAndValidity();
      this.form.get('fechaFinalPeps')?.updateValueAndValidity();
    });

    // 🟧 Familiares PEPS
    this.form.get('familiaPeps')?.valueChanges.subscribe((val) => {
      if (val) {
        this.form.get('tipoFamiliaPeps')?.addValidators(Validators.required);
        this.form.get('codigoParentesco')?.addValidators(Validators.required);
      } else {
        this.form.patchValue({
          tipoFamiliaPeps: '000',
          codigoParentesco: '0',
          cedulaFamiliaPeps: '',
          nombreFamiliaPeps: ''
        });
        this.form.get('tipoFamiliaPeps')?.clearValidators();
        this.form.get('codigoParentesco')?.clearValidators();
      }
      this.form.get('tipoFamiliaPeps')?.updateValueAndValidity();
      this.form.get('codigoParentesco')?.updateValueAndValidity();
    });

    // 🟨 Moneda extranjera
    this.form.get('monedaExtranjera')?.valueChanges.subscribe((val) => {
      if (val) {
        this.form.get('observacionMonedaExtranjera')?.addValidators(Validators.required);
      } else {
        this.form.patchValue({ observacionMonedaExtranjera: '' });
        this.form.get('observacionMonedaExtranjera')?.clearValidators();
      }
      this.form.get('observacionMonedaExtranjera')?.updateValueAndValidity();
    });

    // 🟫 Cuenta en el extranjero
    this.form.get('cuentaExtranjero')?.valueChanges.subscribe((val) => {
      if (val) {
        this.form.get('tipoMonedaExtranjera')?.addValidators(Validators.required);
        this.form.get('numeroCuentaExtranjero')?.addValidators(Validators.required);
        this.form.get('nombreBancoExtranjero')?.addValidators(Validators.required);
      } else {
        this.form.patchValue({
          tipoMonedaExtranjera: '',
          numeroCuentaExtranjero: '',
          nombreBancoExtranjero: '',
          ciudadCuentaExtranjero: '',
          paisCuentaExtranjero: ''
        });
        this.form.get('tipoMonedaExtranjera')?.clearValidators();
        this.form.get('numeroCuentaExtranjero')?.clearValidators();
        this.form.get('nombreBancoExtranjero')?.clearValidators();
      }
      this.form.get('tipoMonedaExtranjera')?.updateValueAndValidity();
      this.form.get('numeroCuentaExtranjero')?.updateValueAndValidity();
      this.form.get('nombreBancoExtranjero')?.updateValueAndValidity();
    });
  }

  private hoyISO(): string {
    return new Date().toISOString().split('T')[0];
  }

  guardar(): void {

    if (!this.puedeEditar) {
      return;
    }

    if (!this.titularVerificado) {
      alert('No se ha podido verificar el titular del registro SARLAFT.');
      return;
    }

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      alert('⚠️ Complete los campos obligatorios o revise los formatos.');
      return;
    }

    // ✅ Si el formulario NO tiene idDatosPersonal y el wizard lo pasó, lo asignamos
    if (!this.form.get('idDatosPersonal')?.value && this.idDatosPersonal) {
      this.form?.get('idDatosPersonal')?.setValue(this.idDatosPersonal);
      this.cargarTitular(this.idDatosPersonal);
    }

    const raw = { ...this.form.getRawValue() } as Sarlaft;
    const id = this.form.get('idSarlaft')?.value;

    // 🔹 Recuperar idDatosPersonal si vino por query param (modo CRUD)
    if (!raw.idDatosPersonal) {
      const idDP = this.route.snapshot.queryParamMap.get('idDatosPersonal');
      if (idDP) raw.idDatosPersonal = +idDP;
    }

    const accion = this.editando && id
      ? this.api.actualizar(id, raw)
      : this.api.crear(raw);

    accion.subscribe({
      next: () => {
        alert('✅ Información SARLAFT guardada correctamente.');

        if (this.idDatosPersonal) {
          // 🟢 Modo Wizard — solo confirmación, sin navegar
          console.log('🟢 SARLAFT vinculado a ID:', this.idDatosPersonal);
        } else {
          // 🟡 Modo CRUD individual — redirigir al listado
          this.router.navigate(['/hoja-vida/sarlaft']);
        }
      },
      error: (err) => console.error('❌ Error al guardar SARLAFT:', err)
    });
  }


  private cargarTitular(idDatosPersonal: number | null | undefined): void {
    this.titularVerificado = false;
    this.titularNombre = '';
    this.titularDocumento = '';
    if (!idDatosPersonal) return;

    this.datosPersonalesApi.obtener(Number(idDatosPersonal)).subscribe({
      next: (persona) => {
        if (Number(persona.idDatosPersonal) !== Number(idDatosPersonal)) return;
        this.titularNombre = [persona.nombres, persona.primerApellido, persona.segundoApellido]
          .filter(Boolean).join(' ').trim();
        this.titularDocumento = persona.documento || '';
        this.titularVerificado = Boolean(this.titularNombre && this.titularDocumento);
      },
      error: () => {
        this.titularVerificado = false;
        alert('No fue posible consultar los datos del titular.');
      }
    });
  }

  eliminar(): void {
    if (!this.editando || !this.puedeEditar || this.eliminando || !this.titularVerificado) return;
    const id = Number(this.form.get('idSarlaft')?.value);
    if (!id) return;

    const confirmado = window.confirm(
      `¿Confirma la eliminación del registro SARLAFT de ${this.titularNombre}, ` +
      `documento ${this.titularDocumento}?\n\n` +
      'La operación no eliminará los Datos Personales del asociado.'
    );
    if (!confirmado) return;

    this.eliminando = true;
    this.api.eliminar(id).subscribe({
      next: () => {
        this.eliminando = false;
        alert('Registro SARLAFT eliminado correctamente.');
        this.router.navigate(['/hoja-vida/sarlaft']);
      },
      error: (err) => {
        this.eliminando = false;
        if (err.status === 409 || err.status === 400) {
          alert('No se pudo eliminar el registro SARLAFT. Verifique sus dependencias.');
        } else {
          alert('No se pudo eliminar el registro SARLAFT.');
        }
      }
    });
  }

  volver(): void {
    this.router.navigate(['/hoja-vida/sarlaft']);
  }
}
