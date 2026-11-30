import { Routes } from '@angular/router';
import { permisoGuard } from '../../../../core/auth/permiso.guard';
export const CAUSACION_MENSUAL_INTERESES_ROUTES: Routes = [{path:'',loadComponent:()=>import('./cdatcausacion-mensual-intereses.component').then(m=>m.CausacionMensualInteresesComponent),canActivate:[permisoGuard],data:{permiso:'CDAT_INFORMES_VIEW'}}];
