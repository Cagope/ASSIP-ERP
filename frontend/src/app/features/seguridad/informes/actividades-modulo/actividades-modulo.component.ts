import { CommonModule } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { ActividadModulo, ActividadesModuloApi } from './actividades-modulo.api';

@Component({
  selector: 'app-actividades-modulo',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './actividades-modulo.component.html',
  styleUrl: './actividades-modulo.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class ActividadesModuloComponent {
  private readonly api = inject(ActividadesModuloApi);
  readonly modulos = signal<string[]>([]);
  readonly modulo = signal('');
  readonly desde = signal(new Date(new Date().getFullYear(), new Date().getMonth(), 1).toLocaleDateString('en-CA'));
  readonly hasta = signal(new Date().toLocaleDateString('en-CA'));
  readonly actividades = signal<ActividadModulo[]>([]);
  readonly cargando = signal(false);
  readonly consultado = signal(false);
  readonly descargando = signal(false);
  readonly error = signal('');
  readonly pagina = signal(1);
  readonly porPagina = 30;

  constructor() {
    this.api.modulos().subscribe({
      next: modulos => this.modulos.set(modulos),
      error: () => this.error.set('No fue posible cargar los módulos.')
    });
  }

  cambiarModulo(modulo: string): void {
    this.modulo.set(modulo);
    this.consultado.set(false);
  }

  consultar(): void {
    if (!this.modulo()) {
      this.error.set('Seleccione un módulo.');
      return;
    }
    if (!this.desde() || !this.hasta() || this.desde() > this.hasta()) {
      this.error.set('Seleccione un rango de fechas válido.');
      return;
    }
    this.error.set('');
    this.consultado.set(false);
    this.cargando.set(true);
    this.api.consultar(this.modulo(), this.desde(), this.hasta())
      .pipe(finalize(() => this.cargando.set(false)))
      .subscribe({
        next: datos => {
          this.actividades.set(datos);
          this.pagina.set(1);
          this.consultado.set(true);
        },
        error: () => this.error.set('No fue posible consultar las actividades.')
      });
  }

  visibles(): ActividadModulo[] {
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
    this.api.exportar(formato, this.modulo(), this.desde(), this.hasta())
      .pipe(finalize(() => this.descargando.set(false)))
      .subscribe({
        next: blob => {
          const url = URL.createObjectURL(blob);
          const enlace = document.createElement('a');
          enlace.href = url;
          enlace.download = `Actividades_Por_Modulo.${formato === 'excel' ? 'xlsx' : 'pdf'}`;
          document.body.appendChild(enlace);
          enlace.click();
          enlace.remove();
          setTimeout(() => URL.revokeObjectURL(url), 1000);
        },
        error: () => this.error.set(`No fue posible exportar ${formato.toUpperCase()}.`)
      });
  }
}
