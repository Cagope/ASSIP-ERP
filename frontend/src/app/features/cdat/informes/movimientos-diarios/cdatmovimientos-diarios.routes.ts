import { Routes } from '@angular/router';
import { permisoGuard } from '../../../../core/auth/permiso.guard';
export const MOVIMIENTOS_DIARIOS_ROUTES: Routes = [{path:'',loadComponent:()=>import('./cdatmovimientos-diarios.component').then(m=>m.MovimientosDiariosComponent),canActivate:[permisoGuard],data:{permiso:'CDAT_INFORMES_VIEW'}}];
