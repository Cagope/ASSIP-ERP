import { CONTACTO_VALIDATORS } from '../../../shared/validators/contacto.validators';
import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';

import { FormBuilder, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { forkJoin } from 'rxjs';
import { tap } from 'rxjs/operators';

import { LaboralesApi } from './laborales.api';
import { Laboral } from '../../../shared/models/laboral.model';
import { CatalogosApi, CodigoNombreDTO, Departamento, Ciudad } from '../../../shared/catalogos/catalogos.api';
import { Output, EventEmitter, Input, OnChanges, SimpleChanges } from '@angular/core';
import { SessionService } from '../../../core/auth/session.service';
import { DatosPersonales, DatosPersonalesApi } from '../datos-personales/datos-personales.api';

/**
 * 💼 Componente Upsert (Crear / Editar) — Laborales
 * ------------------------------------------------------------
 * Gestiona la información laboral asociada a una persona.
 * Secciones principales:
 *   - Información de la empresa o actividad
 *   - Contacto y contrato
 *   - Ubicación (país, departamento, ciudad)
 */
@Component({
  selector: 'app-laborales-upsert',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './laborales-upsert.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrls: ['./laborales-upsert.component.scss']
})
export class LaboralesUpsertComponent implements OnInit, OnChanges {
  // ================================================================
  // 🧩 Inyección de dependencias
  // ================================================================
  @Output() formularioValido = new EventEmitter<boolean>();
  @Input() idDatosPersonal?: number;
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly api = inject(LaboralesApi);
  private readonly catalogos = inject(CatalogosApi);
  private readonly session = inject(SessionService);
  private readonly personasApi = inject(DatosPersonalesApi);

  titular: DatosPersonales | null = null;
  errorTitular = '';
  eliminando = false;

  get nombreTitular(): string {
    if (!this.titular) return '';
    return [this.titular.nombres, this.titular.primerApellido, this.titular.segundoApellido]
      .filter(Boolean).join(' ').trim();
  }

  private cargarTitular(id: number): void {
    this.titular = null;
    this.errorTitular = '';
    if (!Number.isInteger(id) || id <= 0) {
      this.errorTitular = 'No se identificó al asociado seleccionado.';
      return;
    }
    this.personasApi.obtener(id).subscribe({
      next: persona => {
        if (Number(persona.idDatosPersonal) !== id) {
          this.errorTitular = 'No fue posible verificar al asociado seleccionado.';
          return;
        }
        this.titular = persona;
      },
      error: () => this.errorTitular = 'No fue posible consultar los datos del asociado.'
    });
  }

  // ================================================================
  // 📋 Propiedades
  // ================================================================
  form!: FormGroup;
  editando = false;
  get puedeEditar(): boolean {
    return this.session.tienePermiso(
      'HOJAVIDA_PERSONA_EDIT'
    );
  }

  // === 📚 Catálogos (para combos dependientes) ===
  paises: CodigoNombreDTO[] = [];
  departamentos: Departamento[] = [];
  ciudades: Ciudad[] = [];
  tiposEmpresas: CodigoNombreDTO[] = [];
  tiposContratos: CodigoNombreDTO[] = [];
  jornadasLaborales: CodigoNombreDTO[] = [];

  // ================================================================
  // 🚀 Inicialización
  // ================================================================
  ngOnInit(): void {
    this.crearFormulario();

    const id = this.route.snapshot.paramMap.get('id');
    const idDatosPersonalParam = this.route.snapshot.queryParamMap.get('idDatosPersonal');

    // 1️⃣ Cargar catálogos base
    this.cargarCatalogos().subscribe({
      next: () => {
        // 2️⃣ Si estamos editando, cargar el registro existente
        if (id) {
          this.editando = true;
          this.api.obtener(+id).subscribe({
            next: (data) => {
              this.form.patchValue(data);
              this.cargarTitular(Number(data.idDatosPersonal));
              // ✅ Emitir validez tras cargar datos
              queueMicrotask(() => {
                this.formularioValido.emit(this.form.valid);
              });
            },
            error: (err) => console.error('❌ Error al cargar datos laborales:', err)
          });
        } else {
          // 🟩 Caso NUEVO (desde wizard o creación directa)
          const idDatosPersonal = idDatosPersonalParam
            ? Number(idDatosPersonalParam)
            : this.idDatosPersonal;

          if (idDatosPersonal) {
            this.cargarTitular(Number(idDatosPersonal));
            this.form.get('idDatosPersonal')?.setValue(idDatosPersonal);
            this.form.get('idDatosPersonal')?.disable({ emitEvent: false });
            this.form.updateValueAndValidity({ emitEvent: true }); // 🔹 nueva línea
          }

          // ✅ Emitir validez inicial (form vacío o parcial)
          queueMicrotask(() => {
            this.formularioValido.emit(this.form.valid);
          });
        }

        // 🟡 Escuchar cambios de validez (en tiempo real)
        this.form.statusChanges.subscribe(() => {
          this.formularioValido.emit(this.form.valid);
        });
      },
      error: (err) => console.error('❌ Error cargando catálogos:', err)
    });

    // === Escuchar dependencias ===
    // 🟩 Departamento → Ciudades
    this.form.get('idDepartamento')?.valueChanges.subscribe((idDepto) => {
      if (idDepto) {
        this.catalogos.listarCiudadesPorDepartamento(idDepto).subscribe({
          next: (data) => (this.ciudades = data),
          error: () => (this.ciudades = [])
        });
      } else {
        this.ciudades = [];
      }
    });
  }

  // ================================================================
  // 🔗 Detectar cambios en el ID recibido desde el wizard
  // ================================================================
  ngOnChanges(changes: SimpleChanges): void {
    if (changes['idDatosPersonal'] && this.idDatosPersonal && this.form) {
      this.cargarTitular(Number(this.idDatosPersonal));
      console.log('🔗 Recibido idDatosPersonal desde wizard:', this.idDatosPersonal);
      this.form.get('idDatosPersonal')?.setValue(this.idDatosPersonal);
      this.form.updateValueAndValidity();
      this.formularioValido.emit(this.form.valid);
    }
  }


  // ================================================================
  // 🧱 Configuración del formulario reactivo
  // ================================================================
  private crearFormulario(): void {
    this.form = this.fb.group({
      idLaboral: [null],
      idDatosPersonal: [null, Validators.required],

      // --- Información de la empresa o actividad ---
      nombreEmpresa: ['', [Validators.required, Validators.maxLength(100)]],
      direccion: ['', [Validators.required, Validators.maxLength(100)]],
      idPais: [null, Validators.required],
      idDepartamento: [null, Validators.required],
      idCiudad: [null, Validators.required],

      // --- Contacto ---
      telefonoEmpresa: ['', CONTACTO_VALIDATORS.telefonoFijo],
      celularEmpresa: ['', CONTACTO_VALIDATORS.celular],
      correoEmpresa: ['', Validators.email],

      // --- Contrato y tipo ---
      codigoTipoEmpresa: [null],
      empleadoEntidad: [false],
      codigoTipoContrato: [null],
      codigoJornada: [null],

      // --- Persona de contacto ---
      nombreContacto: ['', Validators.maxLength(100)],
      celularContacto: ['', CONTACTO_VALIDATORS.celular],

      // --- Fechas y seguridad ---
      fechaVinculacion: [null],
      fkSeguridadCreacion: [1],
      fkSeguridadEdicion: [1],
    });

    // ✅ Emitir estado inicial
    this.formularioValido.emit(this.form.valid);

  }

  // ================================================================
  // 📦 Cargar catálogos base (paises, departamentos, tipos, jornadas)
  // ================================================================
  private cargarCatalogos() {
    return forkJoin({
      paises: this.catalogos.listarPaises(),
      departamentos: this.catalogos.listarDepartamentos(),
      tiposEmpresas: this.catalogos.listarTiposEmpresas(),
      tiposContratos: this.catalogos.listarTiposContratos(),
      jornadasLaborales: this.catalogos.listarJornadasLaborales(),
    }).pipe(
      tap((res) => {
        this.paises = res.paises;
        this.departamentos = res.departamentos;
        this.tiposEmpresas = res.tiposEmpresas;
        this.tiposContratos = res.tiposContratos;
        this.jornadasLaborales = res.jornadasLaborales;
      })
    );
  }

  // ================================================================
  // 💾 Guardar o actualizar registro
  // ================================================================
  guardar(): void {

    if (!this.puedeEditar) {
      return;
    }

    if (!this.titular || Number(this.titular.idDatosPersonal) !== Number(this.form.get('idDatosPersonal')?.value)) {
      alert('No fue posible verificar al asociado seleccionado.');
      return;
    }

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      alert('⚠️ Complete los campos obligatorios o revise los formatos.');
      return;
    }

    // ✅ Si el formulario NO tiene idDatosPersonal y el wizard lo pasó, lo asignamos
    if (!this.form.get('idDatosPersonal')?.value && this.idDatosPersonal) {
      this.form.get('idDatosPersonal')?.setValue(this.idDatosPersonal);
    }

    const raw = { ...this.form.getRawValue() } as Laboral;
    const id = this.form.get('idLaboral')?.value;

    // Si el formulario tiene idDatosPersonal deshabilitado, se incluye igual
    if (!raw.idDatosPersonal) {
      const idDP = this.route.snapshot.queryParamMap.get('idDatosPersonal');
      if (idDP) raw.idDatosPersonal = +idDP;
    }

    const accion = this.editando && id
      ? this.api.actualizar(id, raw)
      : this.api.crear(raw);

    accion.subscribe({
      next: () => {
        alert('✅ Información laboral guardada correctamente.');

        // 🔹 Si se ejecuta dentro del wizard (recibe idDatosPersonal desde @Input)
        if (this.idDatosPersonal) {
          console.log('🟢 Registro laboral vinculado al ID de persona:', this.idDatosPersonal);
        } else {
          // 🔹 Si se ejecuta en modo CRUD individual
          this.router.navigate(['/hoja-vida/laborales']);
        }
      },
      error: (err) => console.error('❌ Error al guardar información laboral:', err)
    });
  }

  // Eliminar únicamente el registro laboral seleccionado, no la persona.
  eliminar(): void {
    if (!this.editando || !this.puedeEditar || this.eliminando) return;
    const id = Number(this.form.get('idLaboral')?.value);
    if (!Number.isInteger(id) || id <= 0) return;
    if (!this.titular || Number(this.titular.idDatosPersonal) !== Number(this.form.get('idDatosPersonal')?.value)) {
      alert('No fue posible verificar al asociado seleccionado.');
      return;
    }
    const empresa = String(this.form.get('nombreEmpresa')?.value || '').trim();
    const mensaje = `¿Confirma que desea eliminar la información laboral${empresa ? ' de ' + empresa : ''} del asociado ${this.nombreTitular} (${this.titular.documento})?\nEsta operación no se puede deshacer.`;
    if (!window.confirm(mensaje)) return;
    this.eliminando = true;
    this.api.eliminar(id).subscribe({
      next: () => {
        this.eliminando = false;
        alert('La información laboral fue eliminada correctamente.');
        this.volver();
      },
      error: err => {
        this.eliminando = false;
        console.error('Error al eliminar información laboral:', err);
        alert('No fue posible eliminar la información laboral. Verifique si existen registros relacionados.');
      }
    });
  }

  // ================================================================
  // 🔙 Volver al listado
  // ================================================================
  volver(): void {
    this.router.navigate(['/hoja-vida/laborales']);
  }
}
