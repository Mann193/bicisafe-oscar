/**
 * Comprime la foto en el navegador a JPEG de 1 MB como máximo antes de subirla (AD-12).
 */
const TAMANO_MAXIMO = 1024 * 1024;
const LADO_MAXIMO = 1600;

export async function comprimirFoto(archivo: File): Promise<Blob> {
  if (archivo.type === 'image/jpeg' && archivo.size <= TAMANO_MAXIMO) {
    return archivo;
  }
  const imagen = await cargarImagen(archivo);
  const escala = Math.min(1, LADO_MAXIMO / Math.max(imagen.width, imagen.height));
  const lienzo = document.createElement('canvas');
  lienzo.width = Math.round(imagen.width * escala);
  lienzo.height = Math.round(imagen.height * escala);
  const contexto = lienzo.getContext('2d');
  if (!contexto) return archivo;
  contexto.fillStyle = '#fff';
  contexto.fillRect(0, 0, lienzo.width, lienzo.height);
  contexto.drawImage(imagen, 0, 0, lienzo.width, lienzo.height);
  let calidad = 0.85;
  let resultado = await aBlob(lienzo, calidad);
  while (resultado.size > TAMANO_MAXIMO && calidad > 0.35) {
    calidad -= 0.15;
    resultado = await aBlob(lienzo, calidad);
  }
  return resultado;
}

function cargarImagen(archivo: File): Promise<HTMLImageElement> {
  return new Promise((resolver, rechazar) => {
    const url = URL.createObjectURL(archivo);
    const imagen = new Image();
    imagen.onload = () => { URL.revokeObjectURL(url); resolver(imagen); };
    imagen.onerror = () => { URL.revokeObjectURL(url); rechazar(new Error('No se pudo leer la imagen.')); };
    imagen.src = url;
  });
}

function aBlob(lienzo: HTMLCanvasElement, calidad: number): Promise<Blob> {
  return new Promise((resolver, rechazar) => {
    lienzo.toBlob(b => (b ? resolver(b) : rechazar(new Error('No se pudo comprimir la foto.'))), 'image/jpeg', calidad);
  });
}
