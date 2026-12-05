package pe.edu.untels.bicisafe.incidentes.admin;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.untels.bicisafe.commons.error.NoEncontradoExcepcion;
import pe.edu.untels.bicisafe.commons.error.SolicitudInvalidaExcepcion;
import pe.edu.untels.bicisafe.incidentes.domain.CambioParametro;
import pe.edu.untels.bicisafe.incidentes.domain.Parametro;
import pe.edu.untels.bicisafe.incidentes.domain.ReglasComunitarias;
import pe.edu.untels.bicisafe.incidentes.dto.CambioParametroResponse;
import pe.edu.untels.bicisafe.incidentes.dto.ParametroResponse;
import pe.edu.untels.bicisafe.incidentes.repository.CambioParametroRepository;
import pe.edu.untels.bicisafe.incidentes.repository.ParametroRepository;

/**
 * Lee y actualiza los umbrales y tiempos de vigencia desde la base de datos (HU-18).
 * Las reglas se leen en cada operación, así que un cambio tiene efecto inmediato.
 */
@Service
public class ParametroService {

    public static final String UMBRAL_CONFIRMACION = "umbral_confirmacion";
    public static final String UMBRAL_RESOLUCION = "umbral_resolucion";
    public static final String UMBRAL_ABUSO = "umbral_abuso";
    public static final String FACTOR_VIGENCIA_CONFIRMADO = "factor_vigencia_confirmado";
    public static final String REPUTACION_VOTO_DOBLE = "reputacion_voto_doble";
    public static final String VENTANA_DUPLICADO_H = "ventana_duplicado_h";
    public static final String LIMITE_REPORTES_DIARIOS = "limite_reportes_diarios";
    public static final String RADIO_DUPLICADO_M = "radio_duplicado_m";
    public static final String RADIO_RUTA_M = "radio_ruta_m";
    public static final String PUNTOS_CONFIRMADO = "puntos_confirmado";

    private final ParametroRepository parametros;
    private final CambioParametroRepository cambios;

    public ParametroService(ParametroRepository parametros, CambioParametroRepository cambios) {
        this.parametros = parametros;
        this.cambios = cambios;
    }

    @Transactional(readOnly = true)
    public ReglasComunitarias reglas() {
        ReglasComunitarias defecto = ReglasComunitarias.porDefecto();
        return new ReglasComunitarias(
                valor(UMBRAL_CONFIRMACION, defecto.umbralConfirmacion()),
                valor(UMBRAL_RESOLUCION, defecto.umbralResolucion()),
                valor(UMBRAL_ABUSO, defecto.umbralAbuso()),
                valor(FACTOR_VIGENCIA_CONFIRMADO, defecto.factorVigenciaConfirmado()),
                valor(REPUTACION_VOTO_DOBLE, defecto.reputacionVotoDoble()));
    }

    @Transactional(readOnly = true)
    public int valor(String clave, int porDefecto) {
        return parametros.findById(clave).map(Parametro::getValor).orElse(porDefecto);
    }

    @Transactional(readOnly = true)
    public List<ParametroResponse> listar() {
        return parametros.findAllByOrderByClave().stream().map(ParametroService::aRespuesta).toList();
    }

    @Transactional
    public ParametroResponse actualizar(String clave, int nuevoValor, UUID administrador) {
        Parametro parametro = parametros.findById(clave)
                .orElseThrow(() -> new NoEncontradoExcepcion("No existe el parámetro " + clave + "."));
        if (!parametro.admite(nuevoValor)) {
            throw new SolicitudInvalidaExcepcion("valor", "El valor debe estar entre "
                    + parametro.getValorMinimo() + " y " + parametro.getValorMaximo() + ".");
        }
        Instant ahora = Instant.now();
        cambios.save(new CambioParametro(clave, parametro.getValor(), nuevoValor, administrador, ahora));
        parametro.actualizar(nuevoValor, administrador, ahora);
        return aRespuesta(parametro);
    }

    @Transactional(readOnly = true)
    public List<CambioParametroResponse> historial() {
        return cambios.findTop50ByOrderByFechaDesc().stream()
                .map(c -> new CambioParametroResponse(c.getClave(), c.getValorAnterior(), c.getValorNuevo(),
                        c.getUsuarioId(), c.getFecha()))
                .toList();
    }

    private static ParametroResponse aRespuesta(Parametro p) {
        return new ParametroResponse(p.getClave(), p.getValor(), p.getDescripcion(), p.getValorMinimo(),
                p.getValorMaximo(), p.getActualizadoPor(), p.getFechaActualizacion());
    }
}
