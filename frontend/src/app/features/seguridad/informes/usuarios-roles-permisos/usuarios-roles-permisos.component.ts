import { CommonModule } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { UsuariosRolesPermisosApi } from './usuarios-roles-permisos.api';
import { UsuarioRolesPermisosInforme } from './usuarios-roles-permisos.models';

type EstadoFiltro = 'TODOS' | 'VIGENTES' | 'NO_VIGENTES';

@Component({
  selector: 'app-usuarios-roles-permisos',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './usuarios-roles-permisos.component.html',
  styleUrl: './usuarios-roles-permisos.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class UsuariosRolesPermisosComponent {
  private readonly api = inject(UsuariosRolesPermisosApi);

  readonly usuarios = signal<UsuarioRolesPermisosInforme[]>([]);
  readonly cargando = signal(false);
  readonly descargando = signal<'excel' | 'pdf' | null>(null);
  readonly consultado = signal(false);
  readonly error = signal<string | null>(null);
  readonly filtroUsuario = signal('');
  readonly filtroDocumento = signal('');
  readonly filtroNombres = signal('');
  readonly filtroPrimerApellido = signal('');
  readonly filtroSegundoApellido = signal('');
  readonly filtrosAplicados = signal({ usuario: '', documento: '', nombres: '', primerApellido: '', segundoApellido: '' });
  readonly estado = signal<EstadoFiltro>('TODOS');
  readonly usuarioExpandido = signal<number | null>(null);
  readonly mostrarHistoricos = signal(true);

  private normalizar(valor: string | null | undefined): string {
    return (valor ?? '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').trim().toLocaleLowerCase();
  }

  readonly filtrados = computed(() => {
    const f = this.filtrosAplicados();
    return this.usuarios().filter(u => {
      if (this.estado() === 'VIGENTES' && u.accesoUsuarioVigente !== true) return false;
      if (this.estado() === 'NO_VIGENTES' && u.accesoUsuarioVigente === true) return false;
      return this.normalizar(u.username).includes(f.usuario)
        && this.normalizar(u.documento).includes(f.documento)
        && this.normalizar(u.nombres).includes(f.nombres)
        && this.normalizar(u.primerApellido).includes(f.primerApellido)
        && this.normalizar(u.segundoApellido).includes(f.segundoApellido);
    });
  });

  aplicarFiltros(): void {
    this.filtrosAplicados.set({
      usuario: this.normalizar(this.filtroUsuario()),
      documento: this.normalizar(this.filtroDocumento()),
      nombres: this.normalizar(this.filtroNombres()),
      primerApellido: this.normalizar(this.filtroPrimerApellido()),
      segundoApellido: this.normalizar(this.filtroSegundoApellido())
    });
    this.usuarioExpandido.set(null);
  }

  limpiar(): void {
    this.filtroUsuario.set('');
    this.filtroDocumento.set('');
    this.filtroNombres.set('');
    this.filtroPrimerApellido.set('');
    this.filtroSegundoApellido.set('');
    this.estado.set('TODOS');
    this.aplicarFiltros();
  }

  readonly totalVigentes = computed(() =>
    this.usuarios().filter(u => u.accesoUsuarioVigente === true).length
  );

  readonly totalRolesEfectivos = computed(() =>
    this.usuarios().reduce((total, u) =>
      total + u.roles.filter(r => r.accesoEfectivo === true).length, 0)
  );

  consultar(): void {
    if (this.cargando()) return;
    this.aplicarFiltros();
    this.cargando.set(true);
    this.error.set(null);
    this.consultado.set(false);
    this.usuarioExpandido.set(null);
    this.api.consultar().pipe(finalize(() => this.cargando.set(false))).subscribe({
      next: usuarios => {
        this.usuarios.set(usuarios);
        this.consultado.set(true);
      },
      error: () => this.error.set('No fue posible consultar el informe de Seguridad.')
    });
  }

  alternarUsuario(idUsuario: number): void {
    this.usuarioExpandido.set(this.usuarioExpandido() === idUsuario ? null : idUsuario);
  }

  rolesVisibles(usuario: UsuarioRolesPermisosInforme) {
    return this.mostrarHistoricos()
      ? usuario.roles
      : usuario.roles.filter(rol => rol.accesoEfectivo === true);
  }

  descargar(tipo: 'excel' | 'pdf'): void {
    if (!this.consultado() || this.descargando()) return;
    this.descargando.set(tipo);
    this.error.set(null);
    const peticion = tipo === 'excel' ? this.api.descargarExcel() : this.api.descargarPdf();
    peticion.pipe(finalize(() => this.descargando.set(null))).subscribe({
      next: blob => {
        const url = URL.createObjectURL(blob);
        const enlace = document.createElement('a');
        enlace.href = url;
        enlace.download = `Usuarios_Roles_Permisos_${new Date().toISOString().slice(0, 10)}.${tipo === 'excel' ? 'xlsx' : 'pdf'}`;
        document.body.appendChild(enlace);
        enlace.click();
        enlace.remove();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
      },
      error: () => this.error.set(`No fue posible descargar el informe ${tipo.toUpperCase()}.`)
    });
  }
}
