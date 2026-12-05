package pe.edu.untels.bicisafe.incidentes.admin;

import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.untels.bicisafe.commons.error.ConflictoExcepcion;
import pe.edu.untels.bicisafe.commons.error.NoEncontradoExcepcion;
import pe.edu.untels.bicisafe.incidentes.domain.Categoria;
import pe.edu.untels.bicisafe.incidentes.dto.CategoriaRequest;
import pe.edu.untels.bicisafe.incidentes.dto.CategoriaResponse;
import pe.edu.untels.bicisafe.incidentes.repository.CategoriaRepository;

/** Catálogo de categorías (HU-19). Desactivar no borra: los reportes existentes la conservan. */
@Service
public class CategoriaService {

    private final CategoriaRepository categorias;

    public CategoriaService(CategoriaRepository categorias) {
        this.categorias = categorias;
    }

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listarActivas() {
        return categorias.findByActivaTrueOrderByNombre().stream().map(CategoriaService::aRespuesta).toList();
    }

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listarTodas() {
        return categorias.findAllByOrderByNombre().stream().map(CategoriaService::aRespuesta).toList();
    }

    @Transactional
    public CategoriaResponse crear(CategoriaRequest solicitud) {
        if (categorias.existsByCodigoIgnoreCase(solicitud.codigo())) {
            throw new ConflictoExcepcion("codigo", "Ya existe una categoría con ese código.");
        }
        Categoria categoria = new Categoria(solicitud.codigo(), solicitud.nombre().trim(), solicitud.icono().trim(),
                solicitud.vigenciaMinutos());
        categoria.actualizar(categoria.getNombre(), categoria.getIcono(), categoria.getVigenciaMinutos(),
                solicitud.activa());
        return aRespuesta(categorias.save(categoria));
    }

    @Transactional
    public CategoriaResponse actualizar(UUID id, CategoriaRequest solicitud) {
        Categoria categoria = categorias.findById(id)
                .orElseThrow(() -> new NoEncontradoExcepcion("La categoría no existe."));
        categoria.actualizar(solicitud.nombre().trim(), solicitud.icono().trim(), solicitud.vigenciaMinutos(),
                solicitud.activa());
        return aRespuesta(categoria);
    }

    public static CategoriaResponse aRespuesta(Categoria c) {
        return new CategoriaResponse(c.getId(), c.getCodigo(), c.getNombre(), c.getIcono(), c.getVigenciaMinutos(),
                c.isActiva());
    }
}
