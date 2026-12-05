package pe.edu.untels.bicisafe.incidentes.service;

/**
 * Puerto del almacén de fotos (AD-12). Lo implementa {@code FotoStorageAdapter}
 * (Supabase Storage) o, en desarrollo local, un adaptador de archivos.
 */
public interface AlmacenFotos {

    /** Guarda la imagen JPEG y devuelve la ruta del objeto. */
    String guardar(String nombre, byte[] jpeg);

    /** URL (firmada o local) para mostrar la foto. */
    String url(String ruta);

    /** Contenido de la foto (solo lo usa el adaptador local). */
    byte[] leer(String ruta);
}
