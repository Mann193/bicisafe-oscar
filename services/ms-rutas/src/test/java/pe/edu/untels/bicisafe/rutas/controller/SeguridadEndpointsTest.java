package pe.edu.untels.bicisafe.rutas.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.test.web.servlet.MockMvc;

class SeguridadEndpointsTest extends PruebaWebBase {

    @Autowired
    private MockMvc mvc;

    @Test
    void calcularRutaEsPublicoParaVisitantes() throws Exception {
        mvc.perform(get("/api/v1/rutas").param("latOrigen", "-12.08").param("lngOrigen", "-77.04")
                .param("latDestino", "-12.1").param("lngDestino", "-77.03")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/rutas/lugares").param("texto", "arequipa")).andExpect(status().isOk());
    }

    @Test
    void unTokenInvalidoSeRechazaAunqueLaRutaSeaPublica() throws Exception {
        when(jwtDecoder.decode(any())).thenThrow(new BadJwtException("firma inválida"));
        mvc.perform(get("/api/v1/rutas/lugares").param("texto", "arequipa").header("Authorization", "Bearer x.y.z"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void parametrosFaltantesOMetodosNoDeclaradosSeRechazan() throws Exception {
        mvc.perform(get("/api/v1/rutas").param("latOrigen", "-12.08")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/rutas")).andExpect(status().isUnauthorized());
    }
}
