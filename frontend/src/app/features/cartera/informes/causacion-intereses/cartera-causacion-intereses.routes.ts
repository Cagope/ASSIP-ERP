import { Routes } from '@angular/router';
import { permisoGuard } from '../../../../core/auth/permiso.guard';
export const CARTERA_CAUSACION_INTERESES_ROUTES: Routes = [{path:'',canActivate:[permisoGuard],data:{permiso:'CARTERA_INFORMES_GENERALES_VIEW'},loadComponent:()=>import('./cartera-causacion-intereses.component').then(m=>m.CarteraCausacionInteresesComponent)}];
