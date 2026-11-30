import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { FormBuilder, Validators, ReactiveFormsModule, FormGroup } from '@angular/forms';

import { Router, ActivatedRoute } from '@angular/router';

import { AperturaCuentasApi } from './apertura-cuentas.api';
import { SessionService, AgenciaSesion } from '../../../core/auth/session.service';

@Component({
  selector: 'app-apertura-cuentas-upsert',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './apertura-cuentas-upsert.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrls: ['./apertura-cuentas-upsert.component.scss']
})
export class AperturaCuentasUpsertComponent implements OnInit {

  private readonly fb = inject(FormBuilder);
  private readonly api = inject(AperturaCuentasApi);
  private readonly session = inject(SessionService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  agenciasDisponibles: AgenciaSesion[] = [];
  idAgenciaSeleccionada: number | null = null;
  idAgenciaPrincipal: number | null = null;
  agenciaPrincipalCargada = false;

  get agenciaDiferente(): boolean {
    return this.idAgenciaPrincipal !== null
      && this.idAgenciaSeleccionada !== null
      && Number(this.idAgenciaPrincipal) !== Number(this.idAgenciaSeleccionada);
  }

  get nombreAgenciaPrincipal(): string {
    const agencia = this.agenciasDisponibles.find(
      a => Number(a.idAgencia) === Number(this.idAgenciaPrincipal)
    );
    return agencia ? `${agencia.codigoAgencia} — ${agencia.nombreAgencia}` : 'No configurada';
  }

  get nombreAgenciaSeleccionada(): string {
    const agencia = this.agenciasDisponibles.find(
      a => Number(a.idAgencia) === Number(this.idAgenciaSeleccionada)
    );
    return agencia ? `${agencia.codigoAgencia} — ${agencia.nombreAgencia}` : 'No seleccionada';
  }

  documentoAsociado = '';
  nombreAsociado = '';

  editando = false;
  mensajeBloqueo = '';

  idDatosPersonal!: number;
  idFormaAhorroInicial: number | null = null;

  formas: any[] = [];
  formaAportes: any | null = null;
  formasOpcionales: any[] = [];
  codigoAportes: string | null = null;
  codigoFormaConsecutivo: string | null = null;
  idFormaSeleccionada: number | null = null;
  nombreFormaSeleccionada: string | null = null;

  tiposGmf = [
    { codigoTipoGmf: 'S', descripcionTiposGmf: 'Sí' },
    { codigoTipoGmf: 'N', descripcionTiposGmf: 'No' },
    { codigoTipoGmf: 'U', descripcionTiposGmf: 'Carta Única' }
  ];

  get esAportesSeleccionado(): boolean {
    const id = this.form.get('idFormaAhorro')?.value;
    const f = this.formas.find(x => x.idFormaAhorro === id);
    return !!f && f.codigoForma === '01';
  }

  form: FormGroup = this.fb.group({
    idFormaAhorro: [null as number | null, Validators.required],
    gmf: ['S', Validators.required],
    retencion: [false],

    documentoApoderadoAportes: [''],
    nombreApoderadoAportes: [''],
    telefonoApoderadoAportes: [''],
    celularApoderadoAportes: [''],

    documentoApoderadoAhorro: [''],
    nombreApoderadoAhorro: [''],
    telefonoApoderadoAhorro: [''],
    celularApoderadoAhorro: ['']
  });

  ngOnInit(): void {

    this.form.get('idFormaAhorro')?.valueChanges.subscribe(id => {

      id = Number(id);

      this.idFormaSeleccionada = id;

      const forma = this.formas.find(f => Number(f.idFormaAhorro) === id);

      this.nombreFormaSeleccionada = forma?.nombreForma ?? null;

      if (forma && forma.codigoForma !== '01') {
        const consecutivo =
          forma.consecutivo ??
          forma.consecutivoForma ??
          forma.siguienteConsecutivo ??
          null;

        this.codigoFormaConsecutivo = consecutivo
          ? consecutivo.toString().padStart(6, '0')
          : null;
      } else {
        this.codigoFormaConsecutivo = null;
      }

      this.aplicarReglasForma(id);
    });

    this.agenciasDisponibles = this.session.getAgencias().filter(a => Number(a.idAgencia) > 0);
    // La agencia activa puede ser distinta de la agencia principal.
    // Nunca sugerir arbitrariamente la primera agencia autorizada.
    this.api.agenciaPrincipal().subscribe({
      next: res => {
        this.agenciaPrincipalCargada = true;
        const id = Number(res.idAgenciaPrincipal ?? 0);
        const autorizada = this.agenciasDisponibles.find(a => Number(a.idAgencia) === id);
        this.idAgenciaPrincipal = autorizada ? id : null;
        this.idAgenciaSeleccionada = this.idAgenciaPrincipal;
        if (this.idAgenciaSeleccionada && Number.isFinite(this.idDatosPersonal)) {
          this.mensajeBloqueo = '';
          this.cargarFormas();
        } else {
          this.mensajeBloqueo = 'Seleccione una agencia autorizada para la apertura.';
        }
      },
      error: () => {
        this.agenciaPrincipalCargada = true;
        this.idAgenciaPrincipal = null;
        this.mensajeBloqueo = 'No fue posible consultar la agencia principal. No continúe hasta verificar la agencia del asesor.';
      }
    });

    this.route.queryParams.subscribe(params => {
      this.documentoAsociado = String(params['documentoAsociado'] ?? '');
      this.nombreAsociado = String(params['nombreAsociado'] ?? '');
      if (!this.idAgenciaSeleccionada) {
        this.mensajeBloqueo = 'Seleccione una agencia de apertura autorizada.';
      }

      this.idDatosPersonal = Number(params['idDatosPersonal']);
      this.idFormaAhorroInicial = params['idFormaAhorro']
        ? Number(params['idFormaAhorro'])
        : null;

      // Las formas se cargan cuando se resuelve la agencia principal.

    });
  }

  aplicarReglasForma(idForma: number | null): void {
    if (!idForma) return;

    const forma = this.formas.find(f => f.idFormaAhorro === idForma);
    if (!forma) return;

    const esAportes = forma.codigoForma === '01';

    if (esAportes) {

      this.form.patchValue({ gmf: 'N', retencion: false });

      this.form.get('gmf')?.disable({ emitEvent: false });
      this.form.get('retencion')?.disable({ emitEvent: false });

      this.form.get('documentoApoderadoAportes')?.setValidators([Validators.required]);
      this.form.get('nombreApoderadoAportes')?.setValidators([Validators.required]);

    } else {

      this.form.get('gmf')?.enable({ emitEvent: false });
      this.form.get('retencion')?.enable({ emitEvent: false });

      this.form.get('documentoApoderadoAportes')?.clearValidators();
      this.form.get('nombreApoderadoAportes')?.clearValidators();
    }

    this.form.get('documentoApoderadoAportes')?.updateValueAndValidity({ emitEvent:false });
    this.form.get('nombreApoderadoAportes')?.updateValueAndValidity({ emitEvent:false });

    if (!esAportes) {

      const consecutivo =
        forma.consecutivo ??
        forma.consecutivoForma ??
        forma.siguienteConsecutivo ??
        null;

      this.codigoFormaConsecutivo = consecutivo
        ? consecutivo.toString().padStart(6, '0')
        : null;

    } else {
      this.codigoFormaConsecutivo = null;
    }

  }

  cambiarAgencia(event: Event): void {
    const id = Number((event.target as HTMLSelectElement).value);
    if (!this.agenciasDisponibles.some(a => Number(a.idAgencia) === id)) {
      this.idAgenciaSeleccionada = null;
      this.mensajeBloqueo = 'Seleccione una agencia autorizada.';
      return;
    }
    this.idAgenciaSeleccionada = id;
    this.mensajeBloqueo = '';
    this.formas = [];
    this.formaAportes = null;
    this.formasOpcionales = [];
    this.form.patchValue({ idFormaAhorro: null });
    this.cargarFormas();
  }

  cargarFormas(): void {

    const agenciaActiva = Number(this.idAgenciaSeleccionada ?? 0);

    this.api.listarFormas(this.idDatosPersonal, agenciaActiva).subscribe({
      next: lista => {

        if (!lista || !lista.length) {
          this.mensajeBloqueo = '⚠ No hay formas de ahorro configuradas.';
          return;
        }

        this.formas = lista;

        this.formaAportes = lista.find(f => f.codigoForma === '01') || null;

        this.formasOpcionales = lista.filter(f =>
          f.codigoForma !== '01' &&
          Number(f.idAgencia) === agenciaActiva
        );

        if (this.formaAportes) {
          this.codigoAportes = String(this.formaAportes.consecutivo)
            .padStart(6, '0');
        }

        if (this.formaAportes &&
            Number(this.formaAportes.idAgencia) === agenciaActiva &&
            this.idFormaAhorroInicial == null) {

          this.form.patchValue({ idFormaAhorro: this.formaAportes.idFormaAhorro });
          this.aplicarReglasForma(this.formaAportes.idFormaAhorro);
        }

        if (this.idFormaAhorroInicial !== null) {
          this.form.patchValue({ idFormaAhorro: this.idFormaAhorroInicial });
          this.aplicarReglasForma(this.idFormaAhorroInicial);
          this.editando = true;
        }
      },

      error: () => {
        console.error('❌ Error cargando formas');
        this.mensajeBloqueo = '⚠ Error cargando formas de apertura.';
      }
    });
  }

  guardar(): void {
    if (!this.formas.length) {
      alert('No se puede procesar: reglas impiden apertura.');
      return;
    }

    if (this.form.invalid) return;

    if (!this.idAgenciaSeleccionada) {
      alert('Seleccione la agencia de apertura.');
      return;
    }

    if (this.idAgenciaPrincipal === null) {
      alert('No se ha podido verificar la agencia principal del asesor. No es seguro realizar la apertura.');
      return;
    }

    if (this.agenciaDiferente) {
      const confirmado = window.confirm(
        `ATENCIÓN: Está abriendo cuentas en una agencia diferente a la principal.\n` +
        `Agencia principal: ${this.nombreAgenciaPrincipal}\n` +
        `Agencia seleccionada: ${this.nombreAgenciaSeleccionada}\n\n` +
        'La cuenta y sus consecutivos pertenecerán a la agencia seleccionada. ¿Desea continuar?'
      );
      if (!confirmado) return;
    }

    const dto = {
      idAgenciaUsuario: this.idAgenciaSeleccionada,
      idDatosPersonal: this.idDatosPersonal,
      ...this.form.getRawValue()
    };

    this.api.crear(dto).subscribe({
      next: res => {
        alert(res?.mensaje ?? '✔ Cuenta procesada correctamente');
        this.router.navigate([this.router.url.startsWith('/depositos/') ? '/depositos/apertura-cuentas' : '/hoja-vida/apertura-cuentas']);
      },
      error: err => {
        console.error('❌ Error guardando cuenta', err);
        alert('Ocurrió un error al guardar la cuenta.');
      }
    });
  }

  cancelar(): void {
    this.router.navigate([this.router.url.startsWith('/depositos/') ? '/depositos/apertura-cuentas' : '/hoja-vida/apertura-cuentas']);
  }
}
