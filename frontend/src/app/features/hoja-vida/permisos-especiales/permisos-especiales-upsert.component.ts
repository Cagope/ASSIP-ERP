import { Component, OnInit, inject, computed, ChangeDetectionStrategy } from '@angular/core';

import { FormBuilder, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';

import { PermisosEspecialesApi, PermisoEspecial } from './permisos-especiales.api';
import { DatosPersonalesApi, DatosPersonales } from '../datos-personales/datos-personales.api';
import { Output, EventEmitter, Input, OnChanges, SimpleChanges } from '@angular/core';
import {
  SessionService
} from '../../../core/auth/session.service';

/**
 * 🧾 Componente Upsert (Crear / Editar) — Permisos Especiales
 * ------------------------------------------------------------
 * Reglas:
 *  - Cada persona puede tener un solo registro de permisos especiales.
 *  - Todos los campos son booleanos (Sí / No) y reflejan su autorización.
 *  - Se almacenan las fechas de aceptación o revocación.
 *  - El botón Guardar solo se habilita cuando el formulario está válido.
 *  - 💡 Nuevo registro: todos los permisos comienzan en TRUE.
 */
@Component({
  selector: 'app-permisos-especiales-upsert',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './permisos-especiales-upsert.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrls: ['./permisos-especiales-upsert.component.scss']
})
export class PermisosEspecialesUpsertComponent implements OnInit, OnChanges {
  @Output() formularioValido = new EventEmitter<boolean>();
  @Input() idDatosPersonal?: number;
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly api = inject(PermisosEspecialesApi);
  private readonly personasApi = inject(DatosPersonalesApi);

  private readonly session =
    inject(SessionService);

  form!: FormGroup;
  editando = false;
  cargando = false;
  guardando = false;
  eliminando = false;
  titular: DatosPersonales | null = null;
  errorTitular = '';

  get nombreTitular(): string {
    if (!this.titular) return '';
    return [this.titular.nombres, this.titular.primerApellido, this.titular.segundoApellido]
      .filter(Boolean).join(' ').trim();
  }

  private cargarTitular(id: number): void {
    this.titular = null;
    this.errorTitular = '';
    if (!Number.isFinite(id) || id <= 0) {
      this.errorTitular = 'No se identificó al asociado seleccionado.';
      return;
    }
    this.personasApi.obtener(id).subscribe({
      next: persona => {
        if (persona?.idDatosPersonal !== id) {
          this.errorTitular = 'No fue posible verificar al asociado seleccionado.';
          return;
        }
        this.titular = persona;
      },
      error: () => { this.errorTitular = 'No fue posible consultar los datos del asociado.'; }
    });
  }

  get puedeEditar(): boolean {
    return this.session.tienePermiso(
      'HOJAVIDA_PROTECCION_EDIT'
    );
  }

  // ✅ Habilita el botón guardar solo si el formulario es válido
  get puedeGuardar(): boolean {
    return !!this.form && this.form.valid && this.puedeEditar && !!this.titular && !this.cargando && !this.guardando && !this.eliminando;
  }

  ngOnInit(): void {
    this.crearFormulario();

    const id = this.route.snapshot.paramMap.get('id');
    const idDatosPersonalParam = this.route.snapshot.queryParamMap.get('idDatosPersonal');

    if (id) {
      // 🟡 Editar registro existente
      this.editando = true;
      this.cargando = true;
      this.api.obtener(+id).subscribe({
        next: (data) => {
          this.form.patchValue(data, { emitEvent: false });
          this.cargando = false;
          this.cargarTitular(Number(data.idDatosPersonal));
          // ✅ Emitir validez inicial para activar el botón “Siguiente”
          queueMicrotask(() => {
            this.formularioValido.emit(this.form.valid);
          });
        },
        error: (err) => {
          this.cargando = false;
          this.errorTitular = 'No se pudo cargar el registro de permisos especiales.';
          console.error('Error al cargar Permisos Especiales:', err);
        }
      });
    } else {
      // 🟢 Nuevo registro (Wizard o QueryParam)
      const idDatosPersonal = idDatosPersonalParam
        ? Number(idDatosPersonalParam)
        : this.idDatosPersonal;

      if (idDatosPersonal) {
        this.form.get('idDatosPersonal')?.setValue(idDatosPersonal);
        this.cargarTitular(idDatosPersonal);
        this.form.updateValueAndValidity({ emitEvent: true }); // 🔹 nueva línea
      }

      // ✅ Emitir estado inicial del formulario vacío
      queueMicrotask(() => {
        this.formularioValido.emit(this.form.valid);
      });
    }

    // 🔁 Reaccionar ante cambios de validez
    this.form.statusChanges.subscribe(() => {
      this.formularioValido.emit(this.form.valid);
    });

    // ⚙️ Escuchar campos booleanos o fechas (ya definidos en setupListeners)
    this.setupListeners();
  }

  // ============================================================
  // 🔗 Detectar cambios en el ID recibido desde el wizard
  // ============================================================
  ngOnChanges(changes: SimpleChanges): void {
    if (changes['idDatosPersonal'] && this.idDatosPersonal && this.form) {
      console.log('🔗 Recibido idDatosPersonal desde wizard:', this.idDatosPersonal);
      this.form.get('idDatosPersonal')?.setValue(this.idDatosPersonal);
      this.cargarTitular(this.idDatosPersonal);
      this.form.updateValueAndValidity();
      this.formularioValido.emit(this.form.valid);
    }
  }

  // ============================================================
  // 🧱 Crear formulario
  // ============================================================
  private crearFormulario(): void {
    const hoy = this.hoyISO();

    this.form = this.fb.group({
      idPermisoEspecial: [null],
      idDatosPersonal: [null, Validators.required],

      // 🟩 Permisos de comunicación — INICIAN EN TRUE
      recibeLlamadas: [true],
      fechaLlamadas: [hoy],

      recibeMsm: [true],
      fechaSms: [hoy],

      recibeEmails: [true],
      fechaEmails: [hoy],

      recibeCartas: [true],
      fechaCartas: [hoy],

      recibeRedesSociales: [true],
      fechaRedes: [hoy],

      // 🔒 Auditoría
      fkSeguridadCreacion: [1],
      fkSeguridadEdicion: [1],
    });

    // ✅ Emitir estado inicial
    this.formularioValido.emit(this.form.valid);

    // ✅ Escuchar cambios y emitir estado actual
    this.form.statusChanges.subscribe(() => {
      this.formularioValido.emit(this.form.valid);
    });
  }

  // ============================================================
  // 🔄 Reacciones de cambio
  // ============================================================
  private setupListeners(): void {
    const hoy = this.hoyISO();

    const controles = [
      { campo: 'recibeLlamadas', fecha: 'fechaLlamadas' },
      { campo: 'recibeMsm', fecha: 'fechaSms' },
      { campo: 'recibeEmails', fecha: 'fechaEmails' },
      { campo: 'recibeCartas', fecha: 'fechaCartas' },
      { campo: 'recibeRedesSociales', fecha: 'fechaRedes' }
    ];

    controles.forEach(({ campo, fecha }) => {
      this.form.get(campo)?.valueChanges.subscribe(() => {
        this.form.get(fecha)?.setValue(hoy);
      });
    });
  }

  private hoyISO(): string {
    return new Date().toISOString().split('T')[0];
  }

  // ============================================================
  // 💾 Guardar / Actualizar
  // ============================================================
  guardar(): void {

    if (!this.puedeEditar) {
      return;
    }

    if (this.form.invalid) {
      this.form.markAllAsTouched();

      alert(
        '⚠️ Complete los campos obligatorios o revise los formatos.'
      );

      return;
    }

    // ✅ Si el formulario NO tiene idDatosPersonal y el wizard lo pasó, lo asignamos
    if (!this.form.get('idDatosPersonal')?.value && this.idDatosPersonal) {
      this.form.get('idDatosPersonal')?.setValue(this.idDatosPersonal);
      this.cargarTitular(this.idDatosPersonal);
    }

    if (!this.titular || this.titular.idDatosPersonal !== Number(this.form.get('idDatosPersonal')?.value)) {
      alert('No se ha podido verificar al asociado seleccionado.');
      return;
    }

    const raw = { ...this.form.getRawValue() } as PermisoEspecial;
    const id = this.form.get('idPermisoEspecial')?.value;

    const accion = this.editando && id
      ? this.api.actualizar(id, raw)
      : this.api.crear(raw);

    this.guardando = true;
    accion.subscribe({
      next: () => {
        alert('✅ Permisos especiales guardados correctamente.');

        if (this.idDatosPersonal) {
          // 🟢 Modo Wizard: no redirige, solo confirma y continúa el flujo
          console.log('🟢 Permisos Especiales vinculados a ID:', this.idDatosPersonal);
        } else {
          // 🟡 Modo CRUD individual: volver al listado
          this.router.navigate(['/hoja-vida/permisos-especiales']);
        }
      },
      error: (err) => {
        this.guardando = false;
        console.error('Error al guardar Permisos Especiales:', err);
        alert('No fue posible guardar los permisos especiales.');
      }
    });
  }


  // Elimina únicamente el registro de permisos especiales seleccionado.
  eliminar(): void {
    const id = Number(this.form?.get('idPermisoEspecial')?.value);
    const titularId = Number(this.form?.get('idDatosPersonal')?.value);

    if (!this.editando || !this.puedeEditar || this.cargando || this.guardando || this.eliminando || !Number.isInteger(id) || id <= 0) {
      return;
    }

    if (!this.titular || this.titular.idDatosPersonal !== titularId) {
      alert('No se ha podido verificar al asociado seleccionado.');
      return;
    }

    const confirmado = window.confirm(
      `¿Está seguro de eliminar los permisos especiales de ${this.nombreTitular}, documento ${this.titular.documento}? Esta acción no se puede deshacer.`
    );
    if (!confirmado) return;

    this.eliminando = true;
    this.api.eliminar(id).subscribe({
      next: () => {
        this.eliminando = false;
        alert('Permisos especiales eliminados correctamente.');
        this.router.navigate(['/hoja-vida/permisos-especiales']);
      },
      error: (err) => {
        this.eliminando = false;
        console.error('Error al eliminar Permisos Especiales:', err);
        alert('No fue posible eliminar los permisos especiales. Verifique las dependencias del registro.');
      }
    });
  }

  volver(): void {
    this.router.navigate(['/hoja-vida/permisos-especiales']);
  }
}
