import { CommonModule } from '@angular/common';
import { Component, ChangeDetectorRef, DestroyRef, inject, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { take, timeout } from 'rxjs';
import { Agencia, DashboardNomina, DashboardNominaApi, Grupo, DistribucionSalarial, AlertasNomina, AlertaNomina } from './dashboard-nomina.api';
import { DashboardNominaBarrasComponent } from './dashboard-nomina-barras.component';
import { DashboardNominaDonutComponent } from './dashboard-nomina-donut.component';

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule, DashboardNominaBarrasComponent, DashboardNominaDonutComponent],
  templateUrl: './dashboard-nomina.component.html',
  styleUrl: './dashboard-nomina.component.scss'
})
export class DashboardNominaComponent implements OnInit {
  private readonly api = inject(DashboardNominaApi);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly destroyRef = inject(DestroyRef);
  agencias: Agencia[] = [];
  idAgencia = 0;
  preparando = false;
  cargando = false;
  error = '';
  datos: DashboardNomina | null = null;
  filtrosListos = false;
  pestana: 'general' | 'salarial' | 'alertas' = 'general';
  salarial: DistribucionSalarial | null = null;
  alertas: AlertasNomina | null = null;
  filtroAlerta = '';
  readonly tiposAlerta = [
    { codigo: 'SIN_CONTRATO', nombre: 'Empleados sin contrato' },
    { codigo: 'CONTRATO_VENCIDO', nombre: 'Contratos vencidos' },
    { codigo: 'PROXIMO_VENCIMIENTO', nombre: 'Vencimientos en 30 días' },
    { codigo: 'FIJO_SIN_FECHA', nombre: 'Contratos fijos sin fecha final' },
    { codigo: 'AVISO_SIN_REGISTRO', nombre: 'Avisos sin registro' },
    { codigo: 'SIN_EPS', nombre: 'Sin EPS' },
    { codigo: 'SIN_AFP', nombre: 'Sin AFP' },
    { codigo: 'SIN_ARL', nombre: 'Sin ARL' },
    { codigo: 'SIN_CAJA', nombre: 'Sin caja de compensación' },
    { codigo: 'SIN_CESANTIAS', nombre: 'Sin fondo de cesantías' },
    { codigo: 'SIN_CUENTA', nombre: 'Sin cuenta de nómina' }
  ];

  private agenciaConsultada: number | null = null;

  seleccionarPestana(pestana: 'general' | 'salarial' | 'alertas'): void {
    if (this.cargando || this.pestana === pestana) return;
    this.pestana = pestana;
    this.error = '';

    // Consultar únicamente las pestañas aún no cargadas.
    if (this.agenciaConsultada !== null) {
      this.cargarPestana();
    }
  }

  cambiarAgencia(): void {
    this.invalidarConsulta();
  }

  private invalidarConsulta(): void {
    this.agenciaConsultada = null;
    this.datos = null;
    this.salarial = null;
    this.alertas = null;
    this.filtroAlerta = '';
    this.error = '';
  }

  ngOnInit(): void {
    this.cargarAgencias();
  }

  cargarAgencias(): void {
    this.preparando = true;
    this.error = '';
    this.api.agencias().pipe(timeout(15000), take(1), takeUntilDestroyed(this.destroyRef)).subscribe({
      next: agencias => {
        this.agencias = agencias;
        this.filtrosListos = agencias.length > 0;
        this.preparando = false;
        this.error = this.filtrosListos ? '' : 'No hay agencias autorizadas.';
        this.cdr.detectChanges();
      },
      error: () => {
        this.preparando = false;
        this.error = 'No fue posible cargar las agencias.';
        this.cdr.detectChanges();
      }
    });
  }

  consultar(): void {
    if (this.cargando || !this.filtrosListos) return;
    this.invalidarConsulta();
    this.agenciaConsultada = this.idAgencia;
    this.cargarPestana();
  }

  private cargarPestana(): void {
    if (this.cargando || this.agenciaConsultada === null) return;
    if (this.pestana === 'general' && this.datos !== null) return;
    if (this.pestana === 'salarial' && this.salarial !== null) return;

    if (this.pestana === 'alertas' && this.alertas !== null) return;

    this.cargando = true;
    this.error = '';
    if (this.pestana === 'alertas') {
      this.consultarAlertas(this.agenciaConsultada);
      return;
    }
    if (this.pestana === 'salarial') {
      this.consultarSalarial();
      return;
    }
    this.api.general(this.agenciaConsultada).pipe(timeout(30000), take(1), takeUntilDestroyed(this.destroyRef)).subscribe({
      next: datos => {
        this.datos = datos;
        this.cargando = false;
        this.cdr.detectChanges();
      },
      error: () => {
        this.cargando = false;
        this.error = 'No fue posible consultar el dashboard.';
        this.cdr.detectChanges();
      }
    });
  }

  private consultarSalarial(): void {
    this.api.distribucionSalarial(this.agenciaConsultada!).pipe(
      timeout(30000),
      take(1),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: datos => {
        this.salarial = datos;
        this.cargando = false;
        this.cdr.detectChanges();
      },
      error: () => {
        this.cargando = false;
        this.error = 'No fue posible consultar la distribución salarial.';
        this.cdr.detectChanges();
      }
    });
  }

  private consultarAlertas(idAgencia: number): void {
    this.api.alertas(idAgencia).pipe(
      timeout(30000),
      take(1),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: datos => {
        this.alertas = datos;
        this.cargando = false;
        this.cdr.detectChanges();
      },
      error: () => {
        this.cargando = false;
        this.error = 'No fue posible consultar las alertas de nómina.';
        this.cdr.detectChanges();
      }
    });
  }

  nombreAlerta(codigo: string): string {
    return this.tiposAlerta.find(tipo => tipo.codigo === codigo)?.nombre ?? codigo;
  }

  get detalleAlertas(): AlertaNomina[] {
    const detalle = this.alertas?.detalle ?? [];
    return this.filtroAlerta
      ? detalle.filter(alerta => alerta.codigo === this.filtroAlerta)
      : detalle;
  }

  graficaSalarios(grupos: Grupo[]) {
    return grupos.map(g => ({ etiqueta: g.nombre, valor: g.salarios }));
  }

  participacion(valor: number, total: number): number {
    return total > 0 ? valor / total * 100 : 0;
  }

  limpiar(): void {
    this.idAgencia = 0;
    this.invalidarConsulta();
    this.pestana = 'general';
  }

  grafica(grupos: Grupo[]) {
    return grupos.map(g => ({ etiqueta: g.nombre, valor: g.empleados }));
  }
}
