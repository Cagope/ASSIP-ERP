export interface PermisoInforme {
  idPermiso: number;
  codigo: string;
  descripcion: string | null;
  activo: boolean | null;
  efectivo: boolean | null;
}

export interface RolAsignadoInforme {
  idUsuarioRol: number;
  idRol: number;
  nombreRol: string;
  descripcionRol: string | null;
  rolActivo: boolean | null;
  asignacionActiva: boolean | null;
  fechaDesde: string | null;
  fechaHasta: string | null;
  asignacionVigente: boolean | null;
  accesoEfectivo: boolean | null;
  permisos: PermisoInforme[];
}

export interface UsuarioRolesPermisosInforme {
  idUsuario: number;
  username: string;
  nombreCompleto: string | null;
  documento: string | null;
  nombres: string | null;
  primerApellido: string | null;
  segundoApellido: string | null;
  email: string | null;
  usuarioActivo: boolean | null;
  usuarioBloqueado: boolean | null;
  fechaInicioVigencia: string | null;
  fechaFinVigencia: string | null;
  accesoUsuarioVigente: boolean | null;
  roles: RolAsignadoInforme[];
  permisosEfectivos: PermisoInforme[];
}
