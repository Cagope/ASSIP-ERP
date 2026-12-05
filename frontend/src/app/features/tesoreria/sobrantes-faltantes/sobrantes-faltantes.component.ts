import { Component, OnInit, inject, DestroyRef, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { NumericFormatDirective } from '../../../shared/utils/numeric-format.directive';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize, Subscription } from 'rxjs';
import { SessionService } from '../../../core/auth/session.service';
import { PlanCuentasApi, PlanCuenta } from '../../contabilidad/plan-cuentas/plan-cuentas.api';
import { SobrantesFaltantesApi, CajaAbierta, AjusteRequest, Resultado } from './sobrantes-faltantes.api';

@Component({
  selector: 'app-sobrantes-faltantes',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [CommonModule, FormsModule, NumericFormatDirective],
  templateUrl: './sobrantes-faltantes.component.html',
  styleUrl: './sobrantes-faltantes.component.scss'
})
export class SobrantesFaltantesComponent implements OnInit {
  private readonly api = inject(SobrantesFaltantesApi);
  private consultaCuenta?: Subscription;
  private readonly catalogo = inject(PlanCuentasApi);
  private readonly session = inject(SessionService);
  private readonly destroyRef = inject(DestroyRef);
  agencias = this.session.getAgencias();
  idAgencia = this.session.getAgenciaActiva()?.idAgencia ?? null;
  fecha = new Date(Date.now() - new Date().getTimezoneOffset() * 60000).toISOString().slice(0, 10);
  cajas: CajaAbierta[] = [];
  idCaja: number | null = null;
  tipo: AjusteRequest['tipo'] = 'SOBRANTE';
  valor: number | null = null;
  concepto = '';
  textoCuenta = '';
  cuentas: PlanCuenta[] = [];
  cuenta: PlanCuenta | null = null;
  preview: Resultado | null = null;
  resultado: Resultado | null = null;
  private solicitud: AjusteRequest | null = null;
  ocupado = false;
  error = '';

  ngOnInit(): void { this.cargarCajas(); }

  invalidar(): void {
    this.preview = null;
    this.solicitud = null;
    this.error = '';
  }

  cargarCajas(): void {
    this.invalidar();
    this.consultaCuenta?.unsubscribe();
    this.invalidar();
    this.cajas = [];
    this.idCaja = null;
    this.concepto = '';
    this.cuenta = null;
    this.cuentas = [];
    this.textoCuenta = '';
    if (this.idAgencia === null || !this.fecha) return;
    this.ocupado = true;
    this.api.cajas(this.idAgencia, this.fecha).pipe(
      takeUntilDestroyed(this.destroyRef), finalize(() => this.ocupado = false)
    ).subscribe({ next: cajas => this.cajas = cajas, error: e => this.fallo(e) });
  }

  // Actualiza el concepto al cambiar la caja o el tipo de ajuste.
  sugerirConcepto(): void {
    this.invalidar();
    const caja = this.caja;
    if (!caja?.cajero) {
      this.concepto = '';
      return;
    }

    const prefijo = `${this.tipo} DE EFECTIVO SEGÚN ARQUEO DE CAJA ${caja.codigoCaja} - `;
    this.concepto = (prefijo + caja.cajero.nombre).toUpperCase().slice(0, 100);
  }

  // Permite complementar el concepto sin perder la edición al cambiar otros campos.
  editarConcepto(texto: string): void {
    this.concepto = texto.toUpperCase().slice(0, 100);
    this.invalidar();
  }

  buscarCuenta(texto: string): void {
    this.consultaCuenta?.unsubscribe();
    this.invalidar();
    this.textoCuenta = texto;
    this.cuenta = null;
    this.cuentas = [];
    if (this.idAgencia === null || texto.trim().length < 2) return;
    this.consultaCuenta = this.catalogo.buscar(this.idAgencia, texto.trim()).pipe(
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: cuentas => this.cuentas = cuentas.filter(c =>
        c.operable && c.id != null && c.idAgencia === this.idAgencia),
      error: e => this.fallo(e)
    });
  }

  get textoTercero(): string {
    const cajero = this.caja?.cajero;
    return cajero ? `${cajero.documento} - ${cajero.nombre}` : '';
  }

  seleccionar(cuenta: PlanCuenta): void {
    this.invalidar();
    this.cuenta = cuenta;
    this.cuentas = [];
    this.textoCuenta = `${cuenta.codigoCuenta} - ${cuenta.nombre}`;
  }

  get caja(): CajaAbierta | undefined { return this.cajas.find(c => c.idCaja === this.idCaja); }

  private request(): AjusteRequest | null {
    if (this.idAgencia === null || !this.caja || this.cuenta?.id == null || !this.caja.cajero ||
        this.valor === null || !Number.isFinite(this.valor) || this.valor <= 0 ||
        Math.abs(this.valor * 100 - Math.round(this.valor * 100)) > 0.000001 ||
        !this.concepto.trim() || this.concepto.trim().length > 100) return null;
    return { idAgencia: this.idAgencia, idCaja: this.caja.idCaja,
      idProvision: this.caja.idProvision, fechaContable: this.fecha, tipo: this.tipo,
      idCuentaContrapartida: this.cuenta.id, idDatosPersonal: this.caja.cajero.idDatosPersonal, valor: this.valor, concepto: this.concepto.trim() };
  }

  previsualizar(): void {
    this.invalidar();
    const r = this.request();
    if (!r) { this.error = 'Complete los datos del ajuste.'; return; }
    this.ocupado = true;
    this.api.preview(r).pipe(takeUntilDestroyed(this.destroyRef), finalize(() => this.ocupado = false))
      .subscribe({ next: p => { this.preview = p; this.solicitud = r; }, error: e => this.fallo(e) });
  }

  guardar(): void {
    const r = this.request();
    if (this.ocupado || this.resultado || !r || !this.solicitud ||
        JSON.stringify(r) !== JSON.stringify(this.solicitud)) return;
    if (!window.confirm('¿Contabilizar definitivamente el ajuste de Caja?')) return;
    this.ocupado = true;
    this.api.aplicar(r).pipe(takeUntilDestroyed(this.destroyRef), finalize(() => this.ocupado = false))
      .subscribe({ next: resultado => { this.resultado = resultado; this.solicitud = null; },
        error: e => { this.invalidar(); this.fallo(e); } });
  }

  nuevo(): void {
    this.resultado = null;
    this.valor = null;
    this.concepto = '';
    this.cargarCajas();
  }

  private fallo(e: any): void {
    this.error = typeof e?.error?.message === 'string' ? e.error.message : 'No fue posible completar la operación. Verifique el estado antes de reintentar.';
  }
}
