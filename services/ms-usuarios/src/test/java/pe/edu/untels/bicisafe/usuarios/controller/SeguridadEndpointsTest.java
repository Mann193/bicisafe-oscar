package pe.edu.untels.bicisafe.usuarios.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pe.edu.untels.bicisafe.commons.error.ManejadorGlobalExcepciones;
import pe.edu.untels.bicisafe.commons.error.NoAutenticadoExcepcion;
import pe.edu.untels.bicisafe.commons.seguridad.ConvertidorRoles;
import pe.edu.untels.bicisafe.usuarios.dto.RespuestaUsuario;
import pe.edu.untels.bicisafe.usuarios.evento.ProcesadorEventos;
import pe.edu.untels.bicisafe.usuarios.evento.ReceptorEventos;
import pe.edu.untels.bicisafe.usuarios.seguridad.ClavesFirma;
import pe.edu.untels.bicisafe.usuarios.seguridad.ConfiguracionSeguridad;
import pe.edu.untels.bicisafe.usuarios.seguridad.EmisorJwt;
import pe.edu.untels.bicisafe.usuarios.service.EstadisticasUsuariosService;
import pe.edu.untels.bicisafe.usuarios.service.ServicioAutenticacion;
import pe.edu.untels.bicisafe.usuarios.service.ServicioPerfil;
import pe.edu.untels.bicisafe.usuarios.service.ServicioRegistro;

/**
 * Seguridad de los puntos de acceso (Tabla 22): sin token, con rol incorrecto y con un
 * token RS256 válido firmado por el propio ms-usuarios.
 */
@WebMvcTest(controllers = {AuthController.class, UsuarioController.class, AdminUsuarioController.class,
        ReceptorEventos.class})
@Import({ConfiguracionSeguridad.class, ClavesFirma.class, EmisorJwt.class, ConvertidorRoles.class,
        ManejadorGlobalExcepciones.class})
class SeguridadEndpointsTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private EmisorJwt emisor;

    @MockitoBean
    private ServicioRegistro servicioRegistro;
    @MockitoBean
    private ServicioAutenticacion servicioAutenticacion;
    @MockitoBean
    private ServicioPerfil servicioPerfil;
    @MockitoBean
    private EstadisticasUsuariosService estadisticas;
    @MockitoBean
    private ProcesadorEventos procesadorEventos;
    @MockitoBean
    private pe.edu.untels.bicisafe.usuarios.service.RevocacionService revocacionService;
    @MockitoBean
    private pe.edu.untels.bicisafe.usuarios.repository.TokenRevocadoRepository tokenRevocadoRepository;

    @Test
    void perfilSinTokenResponde401() throws Exception {
        mvc.perform(get("/api/v1/usuarios/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Debes iniciar sesión para acceder a este recurso."));
    }

    @Test
    void tokenAlteradoResponde401() throws Exception {
        String token = emisor.tokenDeUsuario(UUID.randomUUID(), "CICLISTA");
        mvc.perform(get("/api/v1/usuarios/me").header("Authorization", "Bearer " + token + "x"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void perfilConTokenValidoResponde200() throws Exception {
        UUID id = UUID.randomUUID();
        when(servicioPerfil.obtener(id)).thenReturn(
                new RespuestaUsuario(id, "ana@test.pe", "Ana", "CICLISTA", "ACTIVO", 15, Instant.now()));
        mvc.perform(get("/api/v1/usuarios/me").header("Authorization", "Bearer " + emisor.tokenDeUsuario(id, "CICLISTA")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("ana@test.pe"));
    }

    @Test
    void ciclistaNoAccedeAEstadisticasDeAdmin() throws Exception {
        mvc.perform(get("/api/v1/admin/estadisticas/usuarios")
                        .header("Authorization", "Bearer " + emisor.tokenDeUsuario(UUID.randomUUID(), "CICLISTA")))
                .andExpect(status().isForbidden());
    }

    @Test
    void eventosRequierenRolServicio() throws Exception {
        String evento = "{\"id\":\"" + UUID.randomUUID() + "\",\"tipo\":\"ReporteOcultado\",\"datos\":{}}";
        mvc.perform(post("/eventos").contentType(MediaType.APPLICATION_JSON).content(evento)
                        .header("Authorization", "Bearer " + emisor.tokenDeUsuario(UUID.randomUUID(), "CICLISTA")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/eventos").contentType(MediaType.APPLICATION_JSON).content(evento)
                        .header("Authorization", "Bearer " + emisor.tokenDeServicio("ms-incidentes")))
                .andExpect(status().isAccepted());
    }

    @Test
    void loginEsPublicoYDevuelveErrorComun() throws Exception {
        when(servicioAutenticacion.iniciarSesion(any())).thenThrow(new NoAutenticadoExcepcion("Correo o contraseña incorrectos."));
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"a@b.pe\",\"password\":\"x\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Correo o contraseña incorrectos."));
    }

    @Test
    void registroValidaLosCampos() throws Exception {
        mvc.perform(post("/api/v1/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"no-es-correo\",\"password\":\"123\",\"nombre\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.correo").exists())
                .andExpect(jsonPath("$.errores.password").exists());
    }

    @Test
    void unTokenCerradoConLogoutYaNoSirve() throws Exception {
        UUID id = UUID.randomUUID();
        String token = emisor.tokenDeUsuario(id, "CICLISTA", 15);
        mvc.perform(post("/api/v1/auth/logout").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        org.mockito.Mockito.verify(revocacionService).cerrarSesion(token);
        when(tokenRevocadoRepository.existsById(org.mockito.ArgumentMatchers.anyString())).thenReturn(true);
        mvc.perform(get("/api/v1/usuarios/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/auth/revocados")).andExpect(status().isOk());
    }

    @Test
    void jwksEsPublico() throws Exception {
        when(servicioAutenticacion.clavePublica()).thenReturn(java.util.Map.of("keys", java.util.List.of()));
        mvc.perform(get("/api/v1/auth/jwks")).andExpect(status().isOk());
    }
}
