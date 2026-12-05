package pe.edu.untels.bicisafe.alertas.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

class SeguridadEndpointsTest extends PruebaWebBase {

    private static final String RUTA = """
            {"nombre":"Casa","distanciaKm":2,"duracionMin":8,"puntos":[[-12.08,-77.04],[-12.09,-77.03]]}""";

    @Autowired
    private MockMvc mvc;

    @Test
    void rutasGuardadasRequierenSesion() throws Exception {
        mvc.perform(get("/api/v1/rutas-guardadas")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/rutas-guardadas").with(conRol("SERVICIO", UUID.randomUUID())))
                .andExpect(status().isForbidden());
    }

    @Test
    void guardarYCambiarAlertasConSesion() throws Exception {
        UUID usuario = UUID.randomUUID();
        mvc.perform(post("/api/v1/rutas-guardadas").with(conRol("CICLISTA", usuario))
                        .contentType(MediaType.APPLICATION_JSON).content(RUTA))
                .andExpect(status().isCreated());
        verify(rutaGuardadaService).guardar(eq(usuario), any());
        UUID ruta = UUID.randomUUID();
        mvc.perform(patch("/api/v1/rutas-guardadas/" + ruta + "/alertas").with(conRol("CICLISTA", usuario))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"activas\":false}"))
                .andExpect(status().isOk());
        verify(rutaGuardadaService).cambiarAlertas(ruta, usuario, false);
    }

    @Test
    void trazadoConUnSoloPuntoEsInvalido() throws Exception {
        mvc.perform(post("/api/v1/rutas-guardadas").with(conRol("CICLISTA", UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"x\",\"distanciaKm\":1,\"duracionMin\":1,\"puntos\":[[-12.0,-77.0]]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void eventosSoloConTokenDeServicio() throws Exception {
        String evento = "{\"id\":\"" + UUID.randomUUID() + "\",\"tipo\":\"CuentaEliminada\",\"datos\":{}}";
        mvc.perform(post("/eventos").contentType(MediaType.APPLICATION_JSON).content(evento))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/eventos").with(conRol("CICLISTA", UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON).content(evento))
                .andExpect(status().isForbidden());
        mvc.perform(post("/eventos").with(conRol("SERVICIO", UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON).content(evento))
                .andExpect(status().isAccepted());
    }
}
