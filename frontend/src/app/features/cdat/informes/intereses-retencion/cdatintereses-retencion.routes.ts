import { Routes } from '@angular/router';
import { permisoGuard } from '../../../../core/auth/permiso.guard';
export const INTERESES_RETENCION_ROUTES: Routes = [{path:'',loadComponent:()=>import('./cdatintereses-retencion.component').then(m=>m.InteresesRetencionComponent),canActivate:[permisoGuard],data:{permiso:'CDAT_INFORMES_VIEW'}}];
