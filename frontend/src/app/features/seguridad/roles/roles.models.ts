export interface Rol {
  idRol: number;
  nombreRol: string;
  descripcion: string | null;
  activo: boolean;
}

export interface RolGuardar {
  nombreRol: string;
  descripcion: string | null;
}

export interface PermisoRol {
  idPermiso: number;
  codigo: string;
  descripcion?: string | null;
  activo?: boolean;
}
