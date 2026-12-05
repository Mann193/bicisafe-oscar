package pe.edu.untels.bicisafe.incidentes.integracion.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import pe.edu.untels.bicisafe.commons.error.NoEncontradoExcepcion;
import pe.edu.untels.bicisafe.commons.error.ServicioExternoExcepcion;
import pe.edu.untels.bicisafe.incidentes.service.AlmacenFotos;

/**
 * Almacén de fotos en disco para desarrollo local (docker-compose), cuando no hay
 * credenciales de Supabase. En producción se usa {@link FotoStorageAdapter}.
 */
public class FotoLocalAdapter implements AlmacenFotos {

    private final Path directorio;
    private final String urlPublica;

    public FotoLocalAdapter(String directorio, String urlPublica) {
        this.directorio = Path.of(directorio).toAbsolutePath();
        this.urlPublica = urlPublica.replaceAll("/$", "");
    }

    @Override
    public String guardar(String nombre, byte[] jpeg) {
        try {
            Files.createDirectories(directorio);
            Files.write(directorio.resolve(nombre), jpeg);
            return nombre;
        } catch (IOException e) {
            throw new ServicioExternoExcepcion("No se pudo guardar la foto.");
        }
    }

    @Override
    public String url(String ruta) {
        return urlPublica + "/api/v1/incidentes/fotos/" + ruta;
    }

    @Override
    public byte[] leer(String ruta) {
        Path archivo = directorio.resolve(ruta).normalize();
        if (!archivo.startsWith(directorio) || !Files.exists(archivo)) {
            throw new NoEncontradoExcepcion("La foto no existe.");
        }
        try {
            return Files.readAllBytes(archivo);
        } catch (IOException e) {
            throw new NoEncontradoExcepcion("La foto no existe.");
        }
    }
}
