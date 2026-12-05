export interface Agencia { id_agencia: number; codigo_agencia: string; nombre_agencia: string; }
export interface Solicitud { idAgencia: number | null; tipo: string; desde: string; hasta: string; comparar: boolean; incluirVencidos: boolean; }
export interface Fila {
  departamento_residencia: string | null;
  ciudad_residencia: string | null;
  nombre_zona: string | null;
  nombre_sub_zona: string | null;
  barrio: string | null;
  direccion_residencia: string | null;
  telefono: string | null;
  celular_uno: string | null;
  celular_dos: string | null;
  correo_personal: string | null;

  id_cuenta_cdat: number; id_datos_personal: number; codigo_agencia: string; codigo_cdat: string;
  documento: string | null; titular: string; descripcion_estado_cdat: string; situacion_vencimiento: string;
  fecha_apertura_cdat: string; fecha_vencimiento_cdat: string; fecha_cancelacion_cdat: string | null;
  fecha_referencia: string; plazo_meses: number; plazo_dias: number; nombre_amortizacion: string;
  tasa_nominal_anual: number | null; valor_apertura_cdat: number; saldo_actual_cdat: number; valor_informe: number;
}
export interface Resumen { cantidad: number; titulares: number; valor: number; valorPromedio: number | null; tasaPonderada: number | null; }
export interface Resultado { solicitud: Solicitud; detalle: Fila[]; resumen: Resumen; anterior: Fila[]; resumenAnterior: Resumen | null; avisoComparativo: string | null; }
export interface Grupo { nombre: string; cantidad: number; valor: number; participacion: number; }
export interface Panel { titulo: string; hoja: string; grupos: Grupo[]; maximo: number; }
export function paneles(r: Resultado): Panel[] {
  const definiciones: [string,string,(f: Fila)=>string][] = [
    ['Evolución diaria','EVOLUCION DIARIA',f=>f.fecha_referencia],
    ['Evolución mensual','EVOLUCION MENSUAL',f=>f.fecha_referencia.slice(0,7)],
    ['Por agencia','POR AGENCIA',f=>f.codigo_agencia],
    ['Por amortización','POR AMORTIZACION',f=>f.nombre_amortizacion],
    ['Por plazo (meses)','POR PLAZO',f=>String(f.plazo_meses ?? 'NO DISPONIBLE')],
    ['Por tasa nominal anual','POR TASA',f=>String(f.tasa_nominal_anual ?? 'NO DISPONIBLE')]
  ];
  return definiciones.map(([titulo,hoja,clave])=>{
    const mapa = new Map<string,Grupo>();
    for (const f of r.detalle) {
      const nombre = clave(f) || 'NO DISPONIBLE';
      const g = mapa.get(nombre) ?? {nombre,cantidad:0,valor:0,participacion:0};
      g.cantidad++; g.valor += Math.round(Number(f.valor_informe ?? 0)*100); mapa.set(nombre,g);
    }
    const grupos = [...mapa.values()].sort((a,b)=>a.nombre.localeCompare(b.nombre,'es',{numeric:true}));
    for(const g of grupos) { g.valor /= 100; g.participacion = r.resumen.valor ? g.valor/r.resumen.valor*100 : 0; }
    return {titulo,hoja,grupos,maximo:Math.max(1,...grupos.map(g=>g.valor))};
  });
}
