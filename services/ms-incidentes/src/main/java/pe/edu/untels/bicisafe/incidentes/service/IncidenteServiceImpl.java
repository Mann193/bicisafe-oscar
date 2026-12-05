package pe.edu.untels.bicisafe.incidentes.service;

import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.untels.bicisafe.commons.correlacion.CorrelacionId;
import pe.edu.untels.bicisafe.commons.error.ConflictoExcepcion;
import pe.edu.untels.bicisafe.commons.error.NoEncontradoExcepcion;
import pe.edu.untels.bicisafe.commons.error.ProhibidoExcepcion;
import pe.edu.untels.bicisafe.commons.error.SolicitudInvalidaExcepcion;
import pe.edu.untels.bicisafe.commons.geo.Polilinea;
import pe.edu.untels.bicisafe.incidentes.admin.CategoriaService;
import pe.edu.untels.bicisafe.incidentes.admin.ParametroService;
import pe.edu.untels.bicisafe.incidentes.domain.Categoria;
import pe.edu.untels.bicisafe.incidentes.domain.EstadoIncidente;
import pe.edu.untels.bicisafe.incidentes.domain.Incidente;
import pe.edu.untels.bicisafe.incidentes.domain.MotivoAbuso;
import pe.edu.untels.bicisafe.incidentes.domain.ReglasComunitarias;
import pe.edu.untels.bicisafe.incidentes.domain.ReporteAbuso;
import pe.edu.untels.bicisafe.incidentes.domain.TipoVoto;
import pe.edu.untels.bicisafe.incidentes.domain.Voto;
import pe.edu.untels.bicisafe.incidentes.dto.IncidenteRequest;
import pe.edu.untels.bicisafe.incidentes.dto.IncidenteResponse;
import pe.edu.untels.bicisafe.incidentes.evento.RegistroEventos;
import pe.edu.untels.bicisafe.incidentes.evento.TiposEvento;
import pe.edu.untels.bicisafe.incidentes.repository.CategoriaRepository;
import pe.edu.untels.bicisafe.incidentes.repository.IncidenteRepository;
import pe.edu.untels.bicisafe.incidentes.repository.ReporteAbusoRepository;
import pe.edu.untels.bicisafe.incidentes.repository.VotoRepository;
import pe.edu.untels.bicisafe.incidentes.validacion.ValidadorReportes;

/**
 * Máquina de estados de la validación comunitaria (Tabla 15 del DAS): 3 confirmaciones lo
 * pasan a Confirmado, 3 marcas «ya no existe» a Resuelto y 3 reportes de abuso a Inválido.
 * Cada cambio que interesa a otro servicio se guarda en la outbox en la misma transacción.
 */
@Service
public class IncidenteServiceImpl implements IncidenteService {

    private static final Logger LOGGER = LoggerFactory.getLogger(IncidenteServiceImpl.class);
    private static final int MAXIMO_PUNTOS_TRAZADO = 400;

    private final IncidenteRepository incidentes;
    private final VotoRepository votos;
    private final ReporteAbusoRepository reportesAbuso;
    private final CategoriaRepository categorias;
    private final ParametroService parametros;
    private final ValidadorReportes validador;
    private final RegistroEventos eventos;
    private final AlmacenFotos almacenFotos;
    private final ProcesadorFoto procesadorFoto;

    public IncidenteServiceImpl(IncidenteRepository incidentes, VotoRepository votos,
                                ReporteAbusoRepository reportesAbuso, CategoriaRepository categorias,
                                ParametroService parametros, ValidadorReportes validador, RegistroEventos eventos,
                                AlmacenFotos almacenFotos, ProcesadorFoto procesadorFoto) {
        this.incidentes = incidentes;
        this.votos = votos;
        this.reportesAbuso = reportesAbuso;
        this.categorias = categorias;
        this.parametros = parametros;
        this.validador = validador;
        this.eventos = eventos;
        this.almacenFotos = almacenFotos;
        this.procesadorFoto = procesadorFoto;
    }

    @Override
    @Transactional(readOnly = true)
    public List<IncidenteResponse> listarVigentes(UUID usuarioId) {
        List<Incidente> vigentes = incidentes.findByEstadoInAndFechaExpiracionAfterOrderByFechaCreacionDesc(
                EstadoIncidente.ACTIVOS, Instant.now());
        return aRespuestas(vigentes, usuarioId);
    }

    @Override
    @Transactional(readOnly = true)
    public IncidenteResponse obtener(UUID id, UUID usuarioId) {
        return aRespuestas(List.of(buscar(id)), usuarioId).get(0);
    }

    @Override
    @Transactional(readOnly = true)
    public List<IncidenteResponse> listarDelAutor(UUID autorId) {
        return aRespuestas(incidentes.findByAutorIdOrderByFechaCreacionDesc(autorId), autorId);
    }

    @Override
    @Transactional
    public IncidenteResponse reportar(IncidenteRequest solicitud, byte[] foto, UUID autorId) {
        Instant ahora = Instant.now();
        Categoria categoria = categorias.findByCodigoIgnoreCase(solicitud.categoria())
                .filter(Categoria::isActiva)
                .orElseThrow(() -> new SolicitudInvalidaExcepcion("categoria", "La categoría no está disponible."));
        validador.validar(autorId, categoria, solicitud.latitud(), solicitud.longitud(), ahora);

        Incidente incidente = Incidente.reportar(categoria, solicitud.titulo().trim(), solicitud.descripcion().trim(),
                solicitud.ubicacionTexto().trim(), limpiar(solicitud.distrito()), solicitud.latitud(),
                solicitud.longitud(), autorId, ahora);
        if (foto != null && foto.length > 0) {
            byte[] jpeg = procesadorFoto.normalizar(foto);
            incidente.asignarFoto(almacenFotos.guardar(incidente.getId() + ".jpg", jpeg));
        }
        incidentes.save(incidente);
        // El autor ya cuenta con un voto de confirmación: no puede volver a votar (HU-12).
        votos.save(new Voto(incidente.getId(), autorId, TipoVoto.CONFIRMAR, ahora, CorrelacionId.actual()));
        return aRespuestas(List.of(incidente), autorId).get(0);
    }

    @Override
    @Transactional
    public IncidenteResponse votar(UUID incidenteId, TipoVoto tipo, UUID usuarioId, Integer reputacion) {
        Instant ahora = Instant.now();
        Incidente incidente = buscarVigente(incidenteId, ahora);
        if (votos.existsByIncidenteIdAndUsuarioId(incidenteId, usuarioId)) {
            throw new ConflictoExcepcion("Ya votaste en este incidente.");
        }
        ReglasComunitarias reglas = parametros.reglas();
        int peso = tipo == TipoVoto.CONFIRMAR ? reglas.pesoConfirmacion(reputacion) : 1;
        votos.save(new Voto(incidenteId, usuarioId, tipo, ahora, CorrelacionId.actual()).conPeso(peso));
        if (tipo == TipoVoto.CONFIRMAR) {
            if (incidente.confirmar(reglas, ahora, peso)) {
                publicarConfirmacion(incidente);
            }
        } else {
            incidente.marcarYaNoExiste(reglas, ahora);
        }
        LOGGER.info("Voto {} (peso {}) de {} sobre {} -> {}", tipo, peso, usuarioId, incidenteId, incidente.getEstado());
        return aRespuestas(List.of(incidente), usuarioId).get(0);
    }

    @Override
    @Transactional
    public IncidenteResponse reportarAbuso(UUID incidenteId, String motivo, String comentario, UUID usuarioId) {
        Instant ahora = Instant.now();
        Incidente incidente = buscar(incidenteId);
        if (usuarioId.equals(incidente.getAutorId())) {
            throw new ProhibidoExcepcion("No puedes reportar tu propio incidente.");
        }
        if (incidente.getEstado() == EstadoIncidente.INVALIDO) {
            throw new ConflictoExcepcion("Este incidente ya fue ocultado por la comunidad.");
        }
        if (reportesAbuso.existsByIncidenteIdAndUsuarioId(incidenteId, usuarioId)) {
            throw new ConflictoExcepcion("Ya reportaste este incidente.");
        }
        reportesAbuso.save(new ReporteAbuso(incidenteId, usuarioId, MotivoAbuso.desde(motivo), limpiar(comentario), ahora));
        if (incidente.reportarAbuso(parametros.reglas(), ahora) && incidente.getAutorId() != null) {
            // Solo una vez, al pasar a Inválido: el autor pierde 5 puntos (HU-14).
            eventos.registrar(TiposEvento.REPORTE_OCULTADO, TiposEvento.DESTINO_USUARIOS, Map.of(
                    "autorId", incidente.getAutorId().toString(),
                    "incidenteId", incidente.getId().toString()));
        }
        return aRespuestas(List.of(incidente), usuarioId).get(0);
    }

    @Override
    @Transactional(readOnly = true)
    public List<IncidenteResponse> cercanosATrazado(String polilinea, Double radioMetros) {
        List<double[]> puntos;
        try {
            puntos = Polilinea.simplificar(Polilinea.decodificar(polilinea), MAXIMO_PUNTOS_TRAZADO);
        } catch (IllegalArgumentException e) {
            throw new SolicitudInvalidaExcepcion("ruta", "El trazado no tiene un formato válido.");
        }
        if (puntos.isEmpty()) {
            return List.of();
        }
        double radio = radioMetros != null ? radioMetros : parametros.valor(ParametroService.RADIO_RUTA_M, 150);
        return aRespuestas(incidentes.buscarCercanosATrazado(aWkt(puntos), radio, Instant.now()), null);
    }

    @Override
    @Transactional
    public int expirarVencidos() {
        Instant ahora = Instant.now();
        List<Incidente> vencidos = incidentes.findByEstadoInAndFechaExpiracionLessThanEqual(EstadoIncidente.ACTIVOS, ahora);
        vencidos.forEach(i -> i.expirarSiVencio(ahora));
        return vencidos.size();
    }

    @Override
    public byte[] leerFoto(String ruta) {
        return almacenFotos.leer(ruta);
    }

    private void publicarConfirmacion(Incidente incidente) {
        Map<String, Object> alerta = new LinkedHashMap<>();
        alerta.put("incidenteId", incidente.getId().toString());
        alerta.put("categoria", incidente.getCategoria().getNombre());
        alerta.put("titulo", incidente.getTitulo());
        alerta.put("descripcion", incidente.getDescripcion());
        alerta.put("ubicacion", incidente.getUbicacionTexto());
        alerta.put("latitud", incidente.getLatitud());
        alerta.put("longitud", incidente.getLongitud());
        eventos.registrar(TiposEvento.INCIDENTE_CONFIRMADO, TiposEvento.DESTINO_ALERTAS, alerta);
        if (incidente.getAutorId() != null) {
            eventos.registrar(TiposEvento.INCIDENTE_CONFIRMADO_POR_COMUNIDAD, TiposEvento.DESTINO_USUARIOS, Map.of(
                    "autorId", incidente.getAutorId().toString(),
                    "incidenteId", incidente.getId().toString(),
                    "puntos", parametros.valor(ParametroService.PUNTOS_CONFIRMADO, 2)));
        }
    }

    private Incidente buscar(UUID id) {
        return incidentes.findById(id).orElseThrow(() -> new NoEncontradoExcepcion("El incidente no existe."));
    }

    private Incidente buscarVigente(UUID id, Instant ahora) {
        Incidente incidente = buscar(id);
        if (!incidente.estaVigente(ahora)) {
            throw new ConflictoExcepcion("Este incidente ya no está vigente.");
        }
        return incidente;
    }

    private List<IncidenteResponse> aRespuestas(List<Incidente> lista, UUID usuarioId) {
        if (lista.isEmpty()) {
            return List.of();
        }
        ReglasComunitarias reglas = parametros.reglas();
        Map<UUID, TipoVoto> misVotos = Map.of();
        Set<UUID> misReportes = Set.of();
        if (usuarioId != null) {
            Set<UUID> ids = lista.stream().map(Incidente::getId).collect(Collectors.toSet());
            misVotos = votos.findByUsuarioIdAndIncidenteIdIn(usuarioId, ids).stream()
                    .collect(Collectors.toMap(Voto::getIncidenteId, Voto::getTipo, (a, b) -> a));
            misReportes = new HashSet<>(reportesAbuso.incidentesReportadosPor(usuarioId, ids));
        }
        Instant ahora = Instant.now();
        Map<UUID, TipoVoto> votosFinal = misVotos;
        Set<UUID> reportesFinal = misReportes;
        return lista.stream().map(i -> aRespuesta(i, reglas, ahora,
                votosFinal.get(i.getId()), reportesFinal.contains(i.getId()), usuarioId)).toList();
    }

    private IncidenteResponse aRespuesta(Incidente i, ReglasComunitarias reglas, Instant ahora, TipoVoto miVoto,
                                         boolean reportado, UUID usuarioId) {
        long restantes = i.estaVigente(ahora) ? Math.max(0, Duration.between(ahora, i.getFechaExpiracion()).toMinutes()) : 0;
        String foto = i.getFotoRuta() == null ? null : almacenFotos.url(i.getFotoRuta());
        return new IncidenteResponse(i.getId(), CategoriaService.aRespuesta(i.getCategoria()), i.getTitulo(),
                i.getDescripcion(), i.getUbicacionTexto(), i.getDistrito(), i.getLatitud(), i.getLongitud(), foto,
                i.getEstado().name(), i.getConfirmaciones(), i.getMarcasYaNoExiste(), reglas.umbralConfirmacion(),
                restantes, Duration.between(i.getFechaCreacion(), ahora).toMinutes(), i.getFechaCreacion(),
                miVoto == null ? null : miVoto.name(), reportado,
                usuarioId != null && usuarioId.equals(i.getAutorId()));
    }

    /** Trazado como WKT en orden (longitud latitud), que es el que usa PostGIS. */
    static String aWkt(List<double[]> puntos) {
        if (puntos.size() == 1) {
            return "POINT(" + puntos.get(0)[1] + " " + puntos.get(0)[0] + ")";
        }
        return puntos.stream().map(p -> p[1] + " " + p[0])
                .collect(Collectors.joining(", ", "LINESTRING(", ")"));
    }

    private static String limpiar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
