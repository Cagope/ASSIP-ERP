import { ChangeDetectionStrategy, Component, computed, inject, OnInit, signal } from '@angular/core';

import { FormsModule } from '@angular/forms';
import { finalize, forkJoin } from 'rxjs';
import { RolesApi } from './roles.api';
import { Rol, RolGuardar } from './roles.models';
import { PermisosApi } from '../permisos/permisos.api';
import { Permiso } from '../permisos/permisos.models';

interface GrupoPermisos {
  modulo: string;
  permisos: Permiso[];
  asignados: number;
}

@Component({
  selector: 'app-roles-list',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './roles-list.component.html',
  styleUrl: './roles-list.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class RolesListComponent implements OnInit {
  private readonly rolesApi = inject(RolesApi);
  private readonly permisosApi = inject(PermisosApi);

  readonly roles = signal<Rol[]>([]);
  readonly permisos = signal<Permiso[]>([]);
  readonly rolSeleccionado = signal<Rol | null>(null);
  readonly idsPermisosSeleccionados = signal<Set<number>>(new Set());
  readonly idsOriginales = signal<Set<number>>(new Set());
  readonly cargando = signal(false);
  readonly cargandoPermisos = signal(false);
  readonly guardando = signal(false);
  readonly error = signal<string | null>(null);
  readonly mensaje = signal<string | null>(null);
  readonly busquedaRoles = signal('');
  readonly busquedaPermisos = signal('');
  readonly filtroPermisos = signal<'TODOS' | 'ASIGNADOS' | 'DISPONIBLES'>('TODOS');
  readonly moduloSeleccionado = signal('TODOS');
  readonly modoEdicion = signal<'NINGUNO' | 'CREAR' | 'EDITAR'>('NINGUNO');
  readonly nombreFormulario = signal('');
  readonly descripcionFormulario = signal('');

  readonly rolesFiltrados = computed(() => {
    const q = this.busquedaRoles().trim().toLocaleLowerCase();
    return this.roles().filter(r =>
      !q || `${r.nombreRol} ${r.descripcion ?? ''}`.toLocaleLowerCase().includes(q)
    );
  });

  readonly cantidadPermisosSeleccionados = computed(() => this.idsPermisosSeleccionados().size);
  readonly cambiosPermisos = computed(() => {
    const actuales = this.idsPermisosSeleccionados();
    const originales = this.idsOriginales();
    return actuales.size !== originales.size || [...actuales].some(id => !originales.has(id));
  });

  readonly modulos = computed(() => [
    'TODOS',
    ...new Set(this.permisos().map(p => this.moduloDe(p.codigo)))
  ].sort((a, b) => a === 'TODOS' ? -1 : b === 'TODOS' ? 1 : a.localeCompare(b)));

  readonly grupos = computed<GrupoPermisos[]>(() => {
    const q = this.busquedaPermisos().trim().toLocaleLowerCase();
    const ids = this.idsPermisosSeleccionados();
    const agrupados = new Map<string, Permiso[]>();
    for (const permiso of this.permisos()) {
      const modulo = this.moduloDe(permiso.codigo);
      if (this.moduloSeleccionado() !== 'TODOS' && modulo !== this.moduloSeleccionado()) continue;
      if (q && !`${permiso.codigo} ${permiso.descripcion ?? ''}`.toLocaleLowerCase().includes(q)) continue;
      if (this.filtroPermisos() === 'ASIGNADOS' && !ids.has(permiso.idPermiso)) continue;
      if (this.filtroPermisos() === 'DISPONIBLES' && ids.has(permiso.idPermiso)) continue;
      const lista = agrupados.get(modulo) ?? [];
      lista.push(permiso);
      agrupados.set(modulo, lista);
    }
    return [...agrupados.entries()].sort(([a], [b]) => a.localeCompare(b))
      .map(([modulo, permisos]) => ({
        modulo,
        permisos,
        asignados: permisos.filter(p => ids.has(p.idPermiso)).length
      }));
  });

  ngOnInit(): void { this.cargarDatos(); }

  cargarDatos(): void {
    this.cargando.set(true);
    this.error.set(null);
    forkJoin({ roles: this.rolesApi.listar(true), permisos: this.permisosApi.listar() })
      .pipe(finalize(() => this.cargando.set(false)))
      .subscribe({
        next: ({ roles, permisos }) => {
          this.roles.set([...roles].sort((a, b) => a.nombreRol.localeCompare(b.nombreRol)));
          // Se conservan permisos inactivos para no borrarlos accidentalmente al guardar.
          this.permisos.set([...permisos].sort((a, b) => a.codigo.localeCompare(b.codigo)));
        },
        error: () => this.error.set('No fue posible cargar los roles y permisos.')
      });
  }

  seleccionarRol(rol: Rol): void {
    if (this.guardando() || this.cargandoPermisos() || !this.confirmarDescartar()) return;
    this.modoEdicion.set('NINGUNO');
    this.rolSeleccionado.set(rol);
    this.idsPermisosSeleccionados.set(new Set());
    this.idsOriginales.set(new Set());
    this.error.set(null);
    this.mensaje.set(null);
    this.cargandoPermisos.set(true);
    this.rolesApi.listarPermisosRol(rol.idRol)
      .pipe(finalize(() => this.cargandoPermisos.set(false)))
      .subscribe({
        next: asignados => {
          const ids = new Set(asignados.map(p => p.idPermiso));
          this.idsPermisosSeleccionados.set(new Set(ids));
          this.idsOriginales.set(new Set(ids));
        },
        error: () => this.error.set('No fue posible consultar los permisos del rol.')
      });
  }

  permisoSeleccionado(id: number): boolean { return this.idsPermisosSeleccionados().has(id); }

  cambiarPermiso(id: number, checked: boolean): void {
    if (this.guardando() || this.cargandoPermisos() || this.rolSeleccionado()?.activo === false) return;
    const ids = new Set(this.idsPermisosSeleccionados());
    checked ? ids.add(id) : ids.delete(id);
    this.idsPermisosSeleccionados.set(ids);
    this.mensaje.set(null);
  }

  guardarPermisos(): void {
    const rol = this.rolSeleccionado();
    if (!rol || rol.activo === false || !this.cambiosPermisos() || this.guardando()) return;
    const ids = [...this.idsPermisosSeleccionados()].sort((a, b) => a - b);
    this.guardando.set(true);
    this.error.set(null);
    this.mensaje.set(null);
    this.rolesApi.actualizarPermisosRol(rol.idRol, ids)
      .pipe(finalize(() => this.guardando.set(false)))
      .subscribe({
        next: resultado => {
          const confirmados = new Set(resultado.map(p => p.idPermiso));
          this.idsOriginales.set(new Set(confirmados));
          this.idsPermisosSeleccionados.set(new Set(confirmados));
          this.mensaje.set('Permisos actualizados correctamente.');
        },
        error: () => this.error.set('No fue posible actualizar los permisos del rol.')
      });
  }

  nuevoRol(): void {
    if (!this.confirmarDescartar()) return;
    this.modoEdicion.set('CREAR');
    this.nombreFormulario.set('');
    this.descripcionFormulario.set('');
    this.error.set(null);
    this.mensaje.set(null);
  }

  editarRol(): void {
    const rol = this.rolSeleccionado();
    if (!rol || !this.confirmarDescartar()) return;
    this.modoEdicion.set('EDITAR');
    this.nombreFormulario.set(rol.nombreRol);
    this.descripcionFormulario.set(rol.descripcion ?? '');
    this.error.set(null);
  }

  cancelarFormulario(): void { this.modoEdicion.set('NINGUNO'); }

  guardarRol(): void {
    const nombre = this.nombreFormulario().trim().toUpperCase();
    if (!nombre || this.guardando()) {
      this.error.set('El nombre del rol es obligatorio.');
      return;
    }
    const data: RolGuardar = { nombreRol: nombre, descripcion: this.descripcionFormulario().trim() || null };
    const editando = this.modoEdicion() === 'EDITAR';
    const actual = this.rolSeleccionado();
    if (editando && !actual) return;
    this.guardando.set(true);
    this.error.set(null);
    const peticion = editando ? this.rolesApi.actualizar(actual!.idRol, data) : this.rolesApi.crear(data);
    peticion.pipe(finalize(() => this.guardando.set(false))).subscribe({
      next: rol => {
        this.roles.update(lista => [...lista.filter(r => r.idRol !== rol.idRol), rol]
          .sort((a, b) => a.nombreRol.localeCompare(b.nombreRol)));
        this.modoEdicion.set('NINGUNO');
        this.mensaje.set(editando ? 'Rol actualizado correctamente.' : 'Rol creado correctamente.');
        if (editando) {
          this.rolSeleccionado.set(rol);
        } else {
          this.rolSeleccionado.set(rol);
          this.idsPermisosSeleccionados.set(new Set());
          this.idsOriginales.set(new Set());
        }
      },
      error: err => this.error.set(err?.error?.message || 'No fue posible guardar el rol.')
    });
  }

  cambiarEstado(): void {
    const rol = this.rolSeleccionado();
    if (!rol || this.guardando() || !this.confirmarDescartar()) return;
    const activar = rol.activo === false;
    if (!window.confirm(activar
      ? `¿Activar el rol ${rol.nombreRol}?`
      : `¿Desactivar el rol ${rol.nombreRol}? Sus usuarios perderán los permisos efectivos de este rol.`)) return;
    this.guardando.set(true);
    this.error.set(null);
    this.rolesApi.cambiarEstado(rol.idRol, activar)
      .pipe(finalize(() => this.guardando.set(false)))
      .subscribe({
        next: actualizado => {
          this.roles.update(lista => lista.map(r => r.idRol === actualizado.idRol ? actualizado : r));
          this.rolSeleccionado.set(actualizado);
          this.mensaje.set(activar ? 'Rol activado.' : 'Rol desactivado.');
        },
        error: err => this.error.set(err?.error?.message || 'No fue posible cambiar el estado del rol.')
      });
  }

  private confirmarDescartar(): boolean {
    return !this.cambiosPermisos() || window.confirm('Hay cambios de permisos sin guardar. ¿Desea descartarlos?');
  }

  private moduloDe(codigo: string): string {
    const prefijos = ['ACTIVOS_FIJOS', 'GESTION_GERENCIAL', 'HOJA_VIDA', 'CONTABILIDAD', 'DEPOSITOS', 'TESORERIA', 'ORIGINACION', 'SEGURIDAD', 'CARTERA', 'SARLAFT', 'NOMINA', 'CAJAS', 'CAJA', 'CDAT', 'USUARIOS', 'ROLES', 'PERMISOS'];
    const encontrado = prefijos.find(p => codigo.startsWith(`${p}_`));
    if (encontrado === 'USUARIOS' || encontrado === 'ROLES' || encontrado === 'PERMISOS') return 'SEGURIDAD';
    return encontrado ?? codigo.split('_')[0];
  }
}
