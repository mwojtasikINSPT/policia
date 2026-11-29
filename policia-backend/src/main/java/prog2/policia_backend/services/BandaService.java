package prog2.policia_backend.services;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import prog2.policia_backend.DTOs.AsaltanteDTO;
import prog2.policia_backend.DTOs.BandaDTO;
import prog2.policia_backend.exceptions.RecursoConDependenciasException;
import prog2.policia_backend.exceptions.RecursoNoEncontradoException;
import prog2.policia_backend.models.Asaltante;
import prog2.policia_backend.models.Banda;
import prog2.policia_backend.repositories.BandaRepository;
import prog2.policia_backend.repositories.AsaltanteRepository;
import prog2.policia_backend.utils.GeneradorCodigo;

@Service
@RequiredArgsConstructor
public class BandaService {

    private final BandaRepository bandaRepository;
    private final AsaltanteRepository asaltanteRepository;

    public List<BandaDTO> listar(Boolean activo) {
        List<Banda> bandas = bandaRepository.findAll();

        List<BandaDTO> resultado = new ArrayList<>();

        for (Banda banda : bandas) {
            resultado.add(convertirADTO(banda));
        }

        return resultado;
    }

    public BandaDTO buscarPorCodigo(String codigo) {
        return convertirADTO(obtenerBanda(codigo));
    }

    @Transactional
    public BandaDTO guardar() {
        Banda banda = new Banda();

        banda = bandaRepository.save(banda);

        banda.asignarCodigo(GeneradorCodigo.generar("BAN", banda.getId()));

        banda = bandaRepository.save(banda);

        return convertirADTO(banda);
    }

    @Transactional
    public void eliminar(String codigo) {
        Banda banda = obtenerBanda(codigo);

        banda.validarPuedeDarseDeBaja();

        if (asaltanteRepository.existsByBanda_IdAndActivoTrue(banda.getId())) {
            throw new RecursoConDependenciasException(
                    "BandaConMiembrosException",
                    "No se puede eliminar la banda porque tiene miembros activos");
        }

        banda.darDeBaja();
        bandaRepository.save(banda);
    }

    @Transactional
    public BandaDTO reactivar(String codigo) {
        Banda banda = obtenerBanda(codigo);

        banda.reactivar();

        banda = bandaRepository.save(banda);

        return convertirADTO(banda);
    }

    private BandaDTO convertirADTO(Banda banda) {
        return new BandaDTO(
                banda.getId(),
                banda.getCantMiembros(),
                banda.getCodigo(),
                banda.isActivo(),
                banda.getFechaCreacion(),
                banda.getFechaModificacion(),
                banda.getCreadoPor(),
                banda.getModificadoPor());
    }

    // -----------Métodos Aux---
    private Banda obtenerBanda(String codigo) {
        Optional<Banda> resultado = bandaRepository.findByCodigo(codigo);

        if (resultado.isEmpty()) {
            throw new RecursoNoEncontradoException("Banda", codigo);
        }

        return resultado.get();
    }

    @Transactional(readOnly = true)
    public List<AsaltanteDTO> listarIntegrantes(String codigo) {
        Banda banda = obtenerBanda(codigo);

        List<Asaltante> integrantes = asaltanteRepository.findByBanda_IdAndActivoTrue(banda.getId());
        List<AsaltanteDTO> resultado = new ArrayList<>();

        for (Asaltante asaltante : integrantes) {
            AsaltanteDTO dto = new AsaltanteDTO(
                    asaltante.getId(),
                    asaltante.getNombre(),
                    banda.getCodigo(),
                    asaltante.getCodigo(),
                    asaltante.getAbogadoDefensor() != null ? asaltante.getAbogadoDefensor().getCodigo() : null,
                    asaltante.getMotivoBaja(),
                    null,
                    asaltante.isActivo(),
                    asaltante.getFechaCreacion(),
                    asaltante.getFechaModificacion(),
                    asaltante.getCreadoPor(),
                    asaltante.getModificadoPor()
            );

            resultado.add(dto);
        }
        return resultado;
    }

}
