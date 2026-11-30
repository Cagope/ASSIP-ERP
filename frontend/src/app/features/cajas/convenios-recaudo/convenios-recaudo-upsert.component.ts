import {
  Component,
  OnInit,
  inject,
  ChangeDetectionStrategy
} from '@angular/core';

import { Subscription } from 'rxjs';

import {
  CommonModule
} from '@angular/common';

import {
  ReactiveFormsModule,
  FormBuilder,
  Validators
} from '@angular/forms';

import {
  ActivatedRoute,
  Router
} from '@angular/router';

import {
  ConvenioRecaudo,
  ConvenioRecaudoCuenta,
  ConvenioRecaudoBusqueda,
  ConveniosRecaudoApi
} from './convenios-recaudo.api';

import {
  CajasProvisionApi
} from '../provisiones/cajas-provision.api';

import {
  CajaProvisionActiva
} from '../provisiones/cajas-provision.models';


@Component({
  selector: 'app-convenios-recaudo-upsert',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
  ],
  templateUrl: './convenios-recaudo-upsert.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrls: ['./convenios-recaudo-upsert.component.scss']
})
export class ConveniosRecaudoUpsertComponent implements OnInit {

  private consultaDocumento?: Subscription;
  private secuenciaDocumento = 0;
  documentoPendiente = false;

  private readonly fb =
    inject(FormBuilder);

  private readonly api =
    inject(ConveniosRecaudoApi);

  private readonly cajaApi = inject(CajasProvisionApi);

  readonly route =
    inject(ActivatedRoute);

  readonly router =
    inject(Router);

  editando = false;
  cargando = false;
  buscando = false;

  cuentas: ConvenioRecaudoCuenta[] = [];
  convenioActual: ConvenioRecaudo | null = null;

  provisionActiva: CajaProvisionActiva | null = null;

  busqueda: ConvenioRecaudoBusqueda | null = null;

  error = '';
  mensaje = '';

  form = this.fb.group({
    idAgencia: [null as number | null, Validators.required],
    documento: ['', [Validators.required, Validators.maxLength(20)]],
    codigoConvenio: ['', [Validators.required, Validators.maxLength(20)]],
    nombreConvenio: ['', [Validators.required, Validators.maxLength(150)]],
    idCuentaAhorro: [null as number | null, Validators.required],
    estado: ['A', Validators.required]
  });

  ngOnInit(): void {

    this.cargarCajaActiva();
    this.configurarCambioDocumento();

    const id =
      this.route.snapshot.paramMap.get('id');

    this.editando = !!id;

    if (id) {
      this.cargarConvenio(+id);
    }
  }

  cargarConvenio(
    idConvenio: number
  ): void {

    this.cargando = true;
    this.error = '';

    this.api.obtener(idConvenio)
      .subscribe({
        next: data => {

          this.convenioActual = data;
          this.busqueda = null;

          this.form.patchValue({
            idAgencia: data.idAgencia ?? null,
            documento: data.documento ?? '',
            codigoConvenio: data.codigoConvenio ?? '',
            nombreConvenio: data.nombreConvenio ?? '',
            idCuentaAhorro: data.idCuentaAhorro ?? null,
            estado: data.estado ?? 'A'
          }, { emitEvent: false });

          if (data.idCuentaAhorro) {
            this.cuentas = [
              {
                idCuentaAhorro: data.idCuentaAhorro,
                idAgencia: data.idAgencia,
                codigoAgencia: data.codigoAgencia,
                nombreAgencia: data.nombreAgencia,
                idDatosPersonal: data.idDatosPersonal,
                documento: data.documento,
                nombreTitular: data.nombreTitular,
                codigoCuenta: data.codigoCuenta,
                codigoForma: data.codigoForma,
                nombreForma: data.nombreForma,
                saldoActual: data.saldoActual,
                estadoOperativo: true,
                mensajeOperativo: 'Cuenta asociada al convenio'
              }
            ];
          }

          this.cargando = false;
        },
        error: err => {

          console.error(err);

          this.error =
            err?.error?.message
            || 'No fue posible cargar el convenio.';

          this.cargando = false;
        }
      });
  }

  // La consulta se dispara al salir del campo o pulsar Enter.
  // Nunca se consulta un documento mientras el funcionario sigue escribiendo.
  private configurarCambioDocumento(): void {
    this.form.controls.documento.valueChanges.subscribe(() => {
      this.secuenciaDocumento++;
      this.consultaDocumento?.unsubscribe();
      this.buscando = false;
      this.documentoPendiente = true;
      this.error = '';
      this.mensaje = '';
      this.busqueda = null;
      this.cuentas = [];
      this.form.controls.idCuentaAhorro.setValue(null, { emitEvent: false });
    });
  }

  buscarDocumento(): void {
    const documento = String(this.form.controls.documento.value || '').trim();
    const idAgencia = Number(this.form.controls.idAgencia.value || 0);

    if (!documento || !idAgencia || this.buscando) {
      return;
    }

    // Evita repetir consultas si ya se validó este mismo documento.
    if (!this.documentoPendiente && this.busqueda?.documento === documento) {
      return;
    }

    const secuencia = ++this.secuenciaDocumento;
    this.consultaDocumento?.unsubscribe();
    this.buscando = true;
    this.documentoPendiente = true;
    this.error = '';

    this.consultaDocumento = this.api.buscarCuentas(idAgencia, documento).subscribe({
      next: data => {
        if (secuencia !== this.secuenciaDocumento) return;
        this.buscando = false;
        this.documentoPendiente = false;
        this.busqueda = data;
        this.cuentas = data.cuentas || [];
        this.mensaje = data.mensaje || 'Persona validada correctamente.';

        if (this.cuentas.length === 1 && this.cuentas[0].estadoOperativo !== false) {
          this.form.controls.idCuentaAhorro.setValue(
            this.cuentas[0].idCuentaAhorro ?? null
          );
        }
      },
      error: err => {
        if (secuencia !== this.secuenciaDocumento) return;
        this.buscando = false;
        this.documentoPendiente = false;
        this.error = err?.error?.message
          || 'No fue posible consultar las cuentas del asociado.';
      }
    });
  }

  guardar(): void {

    if (this.buscando || this.documentoPendiente) {
      this.error = 'Valide el documento del asociado antes de guardar.';
      return;
    }

    if (this.form.invalid) {
      this.error = 'Complete los campos obligatorios.';
      return;
    }

    const value =
      this.form.value;

    const payload = {
      idAgencia: Number(value.idAgencia),
      codigoConvenio: String(value.codigoConvenio || '').trim(),
      nombreConvenio: String(value.nombreConvenio || '').trim(),
      idCuentaAhorro: Number(value.idCuentaAhorro),
      estado: String(value.estado || 'A')
    };

    const id =
      this.route.snapshot.paramMap.get('id');

    const request = id
      ? this.api.actualizar(+id, payload)
      : this.api.crear(payload);

    request.subscribe({
      next: () => {
        this.router.navigate([
          '/cajas/convenios-recaudo'
        ]);
      },
      error: err => {

        console.error(err);

        this.error =
          err?.error?.message
          || 'No fue posible guardar el convenio.';
      }
    });
  }

  cargarCajaActiva(): void {
    this.cajaApi.obtenerProvisionActivaUsuario().subscribe({
      next: data => {
        this.provisionActiva = data;

        this.form.patchValue({
          idAgencia: data.idAgencia
        });
      },
      error: err => {
        this.error =
          err?.error?.message ||
          'El usuario no tiene una caja/provisión activa.';
      }
    });
  }

}
