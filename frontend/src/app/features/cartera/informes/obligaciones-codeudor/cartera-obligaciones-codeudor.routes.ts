import { Routes } from '@angular/router';
import { permisoGuard } from '../../../../core/auth/permiso.guard';
export const CARTERA_OBLIGACIONES_CODEUDOR_ROUTES: Routes = [{path:'',canActivate:[permisoGuard],data:{permiso:'CARTERA_INFORMES_GENERALES_VIEW'},loadComponent:()=>import('./cartera-obligaciones-codeudor.component').then(m=>m.CarteraObligacionesCodeudorComponent)}];
