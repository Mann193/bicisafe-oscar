package pe.edu.untels.bicisafe.incidentes.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import pe.edu.untels.bicisafe.commons.error.ConflictoExcepcion;
import pe.edu.untels.bicisafe.incidentes.domain.TipoVoto;

/** Respuestas 401 y 403 esperadas en cada punto de acceso (Tabla 22). */
class SeguridadEndpointsTest extends PruebaWebBase {

    private static final String REPORTE = """
            {"categoria":"BACHE","titulo":"Bache","descripcion":"Hueco","ubicacionTexto":"Av. Arequipa",
             "latitud":-12.09,"longitud":-77.03}""";

    @Autowired
    private MockMvc mvc;

    @Test
    void elMapaEsPublico() throws Exception {
        when(incidenteService.listarVigentes(null)).thenReturn(List.of());
        mvc.perform(get("/api/v1/incidentes")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/incidentes/categorias")).andExpect(status().isOk());
    }

    @Test
    void reportarYVotarRequierenSesion() throws Exception {
        mvc.perform(post("/api/v1/incidentes").contentType(MediaType.APPLICATION_JSON).content(REPORTE))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/incidentes/" + UUID.randomUUID() + "/votos")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"tipo\":\"CONFIRMAR\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void cercanosSoloParaTokensDeServicio() throws Exception {
        mvc.perform(get("/api/v1/incidentes/cercanos").param("ruta", "abc")
                        .with(conRol("CICLISTA", UUID.randomUUID())))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/incidentes/cercanos").param("ruta", "abc").with(conRol("SERVICIO", UUID.randomUUID())))
                .andExpect(status().isOk());
    }

    @Test
    void panelDeAdministracionSoloParaAdmin() throws Exception {
        mvc.perform(get("/api/v1/admin/parametros").with(conRol("CICLISTA", UUID.randomUUID())))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/admin/parametros").with(conRol("ADMIN", UUID.randomUUID())))
                .andExpect(status().isOk());
        UUID admin = UUID.randomUUID();
        mvc.perform(put("/api/v1/admin/parametros/umbral_confirmacion").with(conRol("ADMIN", admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"valor\":5}"))
                .andExpect(status().isOk());
        verify(parametroService).actualizar("umbral_confirmacion", 5, admin);
    }

    @Test
    void votoDuplicadoResponde409() throws Exception {
        UUID usuario = UUID.randomUUID();
        UUID incidente = UUID.randomUUID();
        when(incidenteService.votar(incidente, TipoVoto.CONFIRMAR, usuario, null))
                .thenThrow(new ConflictoExcepcion("Ya votaste en este incidente."));
        mvc.perform(post("/api/v1/incidentes/" + incidente + "/votos").with(conRol("CICLISTA", usuario))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"tipo\":\"CONFIRMAR\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya votaste en este incidente."));
    }

    @Test
    void reporteValidaUbicacionDentroDeLima() throws Exception {
        String fueraDeLima = REPORTE.replace("-12.09", "-13.50");
        mvc.perform(post("/api/v1/incidentes").with(conRol("CICLISTA", UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON).content(fueraDeLima))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.latitud").exists());
    }

    @Test
    void reporteConFotoEnMultipart() throws Exception {
        UUID usuario = UUID.randomUUID();
        MockMultipartFile datos = new MockMultipartFile("datos", "", "application/json", REPORTE.getBytes());
        MockMultipartFile foto = new MockMultipartFile("foto", "f.jpg", "image/jpeg", new byte[] {1, 2, 3});
        mvc.perform(multipart("/api/v1/incidentes").file(datos).file(foto).with(conRol("CICLISTA", usuario)))
                .andExpect(status().isCreated());
        verify(incidenteService).reportar(any(), eq(new byte[] {1, 2, 3}), eq(usuario));
    }
}
