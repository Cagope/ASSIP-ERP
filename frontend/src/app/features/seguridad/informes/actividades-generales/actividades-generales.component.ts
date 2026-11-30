import { CommonModule } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { ActividadGeneral, ActividadesGeneralesApi } from './actividades-generales.api';

@Component({
  selector: 'app-actividades-generales',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './actividades-generales.component.html',
  styleUrl: './actividades-generales.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class ActividadesGeneralesComponent {
  private readonly api = inject(ActividadesGeneralesApi);
  readonly actividades = signal<ActividadGeneral[]>([]);
  readonly desde = signal(new Date(new Date().getFullYear(), new Date().getMonth(), 1).toLocaleDateString('en-CA'));
  readonly hasta = signal(new Date().toLocaleDateString('en-CA'));
  readonly filtroUsuario = signal('');
  readonly filtroModulo = signal('');
  readonly filtroActividad = signal('');
  readonly filtrosAplicados = signal({ usuario: '', modulo: '', actividad: '' });
  readonly cargando = signal(false);
  readonly consultado = signal(false);
  readonly descargando = signal(false);
  readonly error = signal('');
  readonly pagina = signal(1);
  readonly porPagina = 30;

  consultar(): void {
    if (!this.desde() || !this.hasta() || this.desde() > this.hasta()) {
      this.error.set('Seleccione un rango de fechas válido.');
      return;
    }
    this.error.set('');
    this.consultado.set(false);
    this.cargando.set(true);
    this.api.consultar(this.desde(), this.hasta(),
      this.filtroUsuario().trim(), this.filtroModulo().trim(), this.filtroActividad().trim())
      .pipe(finalize(() => this.cargando.set(false)))
      .subscribe({
        next: datos => {
          this.actividades.set(datos);
          this.filtrosAplicados.set({ usuario: this.filtroUsuario().trim(),
            modulo: this.filtroModulo().trim(), actividad: this.filtroActividad().trim() });
          this.pagina.set(1);
          this.consultado.set(true);
        },
        error: () => this.error.set('No fue posible consultar las actividades.')
      });
  }

  limpiar(): void {
    this.filtroUsuario.set('');
    this.filtroModulo.set('');
    this.filtroActividad.set('');
    this.consultado.set(false);
    this.actividades.set([]);
    this.pagina.set(1);
    this.error.set('');
  }

  invalidarConsulta(): void {
    this.consultado.set(false);
  }

  visibles(): ActividadGeneral[] {
    const inicio = (this.pagina() - 1) * this.porPagina;
    return this.actividades().slice(inicio, inicio + this.porPagina);
  }

  paginas(): number {
    return Math.max(1, Math.ceil(this.actividades().length / this.porPagina));
  }

  exportar(formato: 'excel' | 'pdf'): void {
    if (!this.consultado() || this.descargando()) return;
    this.descargando.set(true);
    this.error.set('');
    this.api.exportar(formato, this.desde(), this.hasta(),
      this.filtrosAplicados().usuario, this.filtrosAplicados().modulo, this.filtrosAplicados().actividad)
      .pipe(finalize(() => this.descargando.set(false)))
      .subscribe({
        next: blob => {
          const url = URL.createObjectURL(blob);
          const enlace = document.createElement('a');
          enlace.href = url;
          enlace.download = `Actividades_Generales.${formato === 'excel' ? 'xlsx' : 'pdf'}`;
          document.body.appendChild(enlace);
          enlace.click();
          enlace.remove();
          setTimeout(() => URL.revokeObjectURL(url), 1000);
        },
        error: () => this.error.set(`No fue posible exportar ${formato.toUpperCase()}.`)
      });
  }
}
