import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';

import { FinancierosApi } from './financieros.api';
import { Financiero } from '../../../shared/models/financiero.model'; // ✅ modelo correcto

// ✅ Directiva global de formato numérico
import { NumericFormatDirective } from '@shared/utils/numeric-format.directive';
import { Output, EventEmitter, Input, OnChanges, SimpleChanges } from '@angular/core';
import { SessionService } from '../../../core/auth/session.service';
import { DatosPersonales, DatosPersonalesApi } from '../datos-personales/datos-personales.api';

/**
 * 💰 Componente Upsert (Crear / Editar) — Financieros
 * ------------------------------------------------------------
 * Gestiona la información financiera asociada a una persona.
 * Se organiza por secciones:
 *   - Ingresos
 *   - Egresos
 *   - Patrimonio
 */
@Component({
  selector: 'app-financieros-upsert',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, NumericFormatDirective],
  templateUrl: './financieros-upsert.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrls: ['./financieros-upsert.component.scss']
})
export class FinancierosUpsertComponent implements OnInit, OnChanges {
  // ================================================================
  // 🧩 Inyección de dependencias
  // ================================================================
  @Output() formularioValido = new EventEmitter<boolean>();
  @Input() idDatosPersonal?: number;
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly api = inject(FinancierosApi);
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
      'HOJAVIDA_FINANCIERO_EDIT'
    );
  }

  // ================================================================
  // 🚀 Inicialización
  // ================================================================
  ngOnInit(): void {
    this.crearFormulario();

    const id = this.route.snapshot.paramMap.get('id');
    const idDatosPersonalParam = this.route.snapshot.queryParamMap.get('idDatosPersonal');

    if (id) {
      // 🟡 Editar registro existente
      this.editando = true;
      this.api.obtener(+id).subscribe({
        next: (data) => {
          this.form.patchValue(data);
          this.cargarTitular(Number(data.idDatosPersonal));

          // ✅ Emitir validez inicial solo después de cargar los datos
          queueMicrotask(() => {
            this.formularioValido.emit(this.form.valid);
          });
        },
        error: (err) => console.error('❌ Error al cargar datos financieros:', err)
      });
    } else {
      // 🟢 Creación asociada a una persona (desde wizard o ruta con query param)
      const idDatosPersonal = idDatosPersonalParam
        ? Number(idDatosPersonalParam)
        : this.idDatosPersonal;

      if (idDatosPersonal) {
        this.form.get('idDatosPersonal')?.setValue(idDatosPersonal);
        this.cargarTitular(Number(idDatosPersonal));
        this.form.updateValueAndValidity({ emitEvent: true }); // 🔹 nueva línea
      }

      // ✅ Emitir estado inicial del formulario vacío
      queueMicrotask(() => {
        this.formularioValido.emit(this.form.valid);
      });
    }

    // 🟡 Escuchar cambios de validez (reactivo)
    this.form.statusChanges.subscribe(() => {
      this.formularioValido.emit(this.form.valid);
    });
  }

  // ================================================================
  // 🔗 Detectar cambios en el ID recibido desde el wizard
  // ================================================================
  ngOnChanges(changes: SimpleChanges): void {
    if (changes['idDatosPersonal'] && this.idDatosPersonal) {
      console.log('🔗 Recibido idDatosPersonal desde wizard:', this.idDatosPersonal);
      if (!this.form) return;
      this.form.get('idDatosPersonal')?.setValue(this.idDatosPersonal);
      this.cargarTitular(Number(this.idDatosPersonal));
      this.form.updateValueAndValidity();
      this.formularioValido.emit(this.form.valid);
    }
  }

  // ================================================================
  // 🧱 Configuración del formulario reactivo
  // ================================================================
  private crearFormulario(): void {
    this.form = this.fb.group({
      idFinanciero: [null],
      idDatosPersonal: [null, Validators.required], // ✅ singular correcto

      // === 💵 Grupo de ingresos ===
      valorSalario: [0, [Validators.min(0)]],
      valorPension: [0, [Validators.min(0)]],
      ingresosArriendo: [0, [Validators.min(0)]],
      ingresosComisiones: [0, [Validators.min(0)]],
      otrosIngresos: [0, [Validators.min(0)]],
      comentarioOtrosIngresos: ['', Validators.maxLength(100)],
      origenFondos: ['', Validators.maxLength(100)],

      // === 💸 Grupo de egresos ===
      egresosFamiliares: [0, [Validators.min(0)]],
      egresosArriendo: [0, [Validators.min(0)]],
      egresosCredito: [0, [Validators.min(0)]],
      otrosEgresos: [0, [Validators.min(0)]],
      comentarioOtrosEgresos: ['', Validators.maxLength(100)],

      // === 💰 Grupo de patrimonio ===
      totalActivos: [0, [Validators.min(0)]],
      totalPasivos: [0, [Validators.min(0)]],
      deudaRelacionFinanciera: [0, [Validators.min(0)]],
      relacionFinanciera: ['', Validators.maxLength(100)],

      // === Auditoría ===
      fkSeguridadCreacion: [1],
      fkSeguridadActualizacion: [1], // ✅ coherente con backend
    });

    // ✅ Emitir estado inicial
    this.formularioValido.emit(this.form.valid);

    // ✅ Detectar cambios en tiempo real
    this.form.statusChanges.subscribe(() => {
      this.formularioValido.emit(this.form.valid);
    });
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
      alert('⚠️ Complete los campos obligatorios o revise los valores.');
      return;
    }

    // ✅ Si el formulario NO tiene idDatosPersonal y el wizard lo pasó, lo asignamos
    if (!this.form.get('idDatosPersonal')?.value && this.idDatosPersonal) {
      if (!this.form) return;
      this.form.get('idDatosPersonal')?.setValue(this.idDatosPersonal);
      this.cargarTitular(Number(this.idDatosPersonal));
    }

    const raw = { ...this.form.getRawValue() } as Financiero;
    const id = this.form.get('idFinanciero')?.value;

    // 🔹 Recuperar idDatosPersonal si vino por query param (caso CRUD individual)
    if (!raw.idDatosPersonal) {
      const idDP = this.route.snapshot.queryParamMap.get('idDatosPersonal');
      if (idDP) raw.idDatosPersonal = +idDP;
    }

    const accion = this.editando && id
      ? this.api.actualizar(id, raw)
      : this.api.crear(raw);

    accion.subscribe({
      next: () => {
        alert('✅ Información financiera guardada correctamente.');

        if (this.idDatosPersonal) {
          // 🟢 Caso wizard (no navegar, solo log)
          console.log('🟢 Registro financiero vinculado al ID:', this.idDatosPersonal);
        } else {
          // 🟡 Caso CRUD individual
          this.router.navigate(['/hoja-vida/financieros']);
        }
      },
      error: (err) => console.error('❌ Error al guardar información financiera:', err)
    });
  }


  // ================================================================
  // 🔙 Volver al listado
  // ================================================================
  // Elimina exclusivamente la información financiera del asociado seleccionado.
  eliminar(): void {
    if (!this.editando || !this.puedeEditar || this.eliminando) return;
    const id = Number(this.form.get('idFinanciero')?.value);
    if (!Number.isInteger(id) || id <= 0) return;
    if (!this.titular || Number(this.titular.idDatosPersonal) !== Number(this.form.get('idDatosPersonal')?.value)) {
      alert('No fue posible verificar al asociado seleccionado.');
      return;
    }
    const mensaje = `¿Confirma que desea eliminar la información financiera del asociado ${this.nombreTitular} (${this.titular.documento})?\nEsta operación no se puede deshacer.`;
    if (!window.confirm(mensaje)) return;
    this.eliminando = true;
    this.api.eliminar(id).subscribe({
      next: () => {
        this.eliminando = false;
        alert('La información financiera fue eliminada correctamente.');
        this.volver();
      },
      error: err => {
        this.eliminando = false;
        console.error('Error al eliminar información financiera:', err);
        alert('No fue posible eliminar la información financiera. Verifique si existen registros relacionados.');
      }
    });
  }

  volver(): void {
    this.router.navigate(['/hoja-vida/financieros']);
  }
}
