package pe.edu.untels.bicisafe.alertas.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.untels.bicisafe.alertas.domain.RutaGuardada;
import pe.edu.untels.bicisafe.alertas.dto.GuardarRutaRequest;
import pe.edu.untels.bicisafe.alertas.dto.RutaGuardadaResponse;
import pe.edu.untels.bicisafe.alertas.repository.RutaGuardadaRepository;
import pe.edu.untels.bicisafe.commons.error.LimiteExcedidoExcepcion;
import pe.edu.untels.bicisafe.commons.error.NoEncontradoExcepcion;
import pe.edu.untels.bicisafe.commons.error.SolicitudInvalidaExcepcion;

@Service
public class RutaGuardadaServiceImpl implements RutaGuardadaService {

    private final RutaGuardadaRepository rutas;
    private final int maximoPorUsuario;

    public RutaGuardadaServiceImpl(RutaGuardadaRepository rutas,
                                   @Value("${bicisafe.rutas.maximo-por-usuario:20}") int maximoPorUsuario) {
        this.rutas = rutas;
        this.maximoPorUsuario = maximoPorUsuario;
    }

    @Override
    @Transactional
    public RutaGuardadaResponse guardar(UUID usuarioId, GuardarRutaRequest solicitud) {
        for (double[] punto : solicitud.puntos()) {
            if (punto == null || punto.length < 2 || Math.abs(punto[0]) > 90 || Math.abs(punto[1]) > 180) {
                throw new SolicitudInvalidaExcepcion("puntos", "El trazado tiene coordenadas inválidas.");
            }
        }
        if (rutas.countByUsuarioId(usuarioId) >= maximoPorUsuario) {
            throw new LimiteExcedidoExcepcion("Puedes guardar hasta " + maximoPorUsuario + " rutas.");
        }
        RutaGuardada ruta = RutaGuardada.nueva(usuarioId, solicitud.nombre().trim(),
                texto(solicitud.origenNombre(), "Origen"), texto(solicitud.destinoNombre(), "Destino"),
                solicitud.distanciaKm(), solicitud.duracionMin(), solicitud.puntos(), Instant.now());
        return aRespuesta(rutas.save(ruta));
    }

    @Override
    @Transactional(readOnly = true)
    public List<RutaGuardadaResponse> listar(UUID usuarioId) {
        return rutas.findByUsuarioIdOrderByFechaCreacionDesc(usuarioId).stream()
                .map(RutaGuardadaServiceImpl::aRespuesta).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public RutaGuardadaResponse obtener(UUID id, UUID usuarioId) {
        return aRespuesta(buscarPropia(id, usuarioId));
    }

    @Override
    @Transactional
    public void eliminar(UUID id, UUID usuarioId) {
        rutas.delete(buscarPropia(id, usuarioId));
    }

    @Override
    @Transactional
    public RutaGuardadaResponse cambiarAlertas(UUID id, UUID usuarioId, boolean activas) {
        RutaGuardada ruta = buscarPropia(id, usuarioId);
        ruta.cambiarAlertas(activas);
        return aRespuesta(ruta);
    }

    private RutaGuardada buscarPropia(UUID id, UUID usuarioId) {
        return rutas.findById(id).filter(r -> r.perteneceA(usuarioId))
                .orElseThrow(() -> new NoEncontradoExcepcion("Ruta guardada no encontrada."));
    }

    static RutaGuardadaResponse aRespuesta(RutaGuardada r) {
        List<double[]> puntos = r.puntos();
        double[] origen = puntos.get(0);
        double[] destino = puntos.get(puntos.size() - 1);
        return new RutaGuardadaResponse(r.getId(), r.getNombre(), r.getOrigenNombre(), r.getDestinoNombre(),
                origen[0], origen[1], destino[0], destino[1], r.getDistanciaKm(), r.getDuracionMin(),
                r.isAlertasActivas(), puntos, r.getFechaCreacion());
    }

    private static String texto(String valor, String porDefecto) {
        return valor == null || valor.isBlank() ? porDefecto : valor.trim();
    }
}
