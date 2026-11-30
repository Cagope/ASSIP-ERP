/**
 * Obtiene el mensaje legible de una respuesta HTTP.
 * Admite cuerpos de error en texto y objetos JSON con `message`.
 * Si no existe mensaje, conserva el texto alternativo del proceso.
 */
export function obtenerMensajeErrorHttp(
  error: unknown,
  mensajeAlternativo: string
): string {
  if (error === null || typeof error !== 'object' || !('error' in error)) {
    return mensajeAlternativo;
  }

  const respuesta = (error as { error?: unknown }).error;

  if (typeof respuesta === 'string' && respuesta.trim()) {
    return respuesta;
  }

  if (respuesta !== null && typeof respuesta === 'object' && 'message' in respuesta) {
    const mensaje = (respuesta as { message?: unknown }).message;
    if (typeof mensaje === 'string' && mensaje.trim()) {
      return mensaje;
    }
  }

  return mensajeAlternativo;
}
