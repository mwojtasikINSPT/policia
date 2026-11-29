package prog2.policia_backend.services;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import prog2.policia_backend.DTOs.JuezDTO;
import prog2.policia_backend.exceptions.RecursoConDependenciasException;
import prog2.policia_backend.exceptions.EstadoEntidadInvalidoException;
import prog2.policia_backend.exceptions.RecursoNoEncontradoException;
import prog2.policia_backend.models.Juez;
import prog2.policia_backend.repositories.JuezRepository;
import prog2.policia_backend.repositories.CasoJudicialRepository;
import prog2.policia_backend.utils.GeneradorCodigo;
import prog2.policia_backend.utils.NormalizadorTexto;

@Service
@RequiredArgsConstructor
public class JuezService {

    private final JuezRepository juezRepository;
    private final CasoJudicialRepository casoJudicialRepository;

    public List<JuezDTO> listar(Boolean activo) {
        List<Juez> jueces = juezRepository.findAll();

        List<JuezDTO> resultado = new ArrayList<>();

        for (Juez juez : jueces) {
            resultado.add(convertirADTO(juez));
        }

        return resultado;
    }

    public JuezDTO buscarPorCodigo(String codigo) {
        return convertirADTO(obtenerJuez(codigo));
    }

    @Transactional
    public JuezDTO guardar(JuezDTO dto) {
        Juez juez = convertirAEntidad(dto);

        juez = juezRepository.save(juez);

        juez.asignarCodigo(GeneradorCodigo.generar("JUE", juez.getId()));

        juez = juezRepository.save(juez);

        return convertirADTO(juez);
    }

    @Transactional
    public JuezDTO actualizar(String codigo, JuezDTO dto) {

        Juez juez = obtenerJuez(codigo);

        if (!juez.isActivo()) {
            throw new EstadoEntidadInvalidoException(
                    "PersonaInactivaException",
                    "No se puede modificar, la persona está dada de baja");
        }

        if (dto.getNombre() != null && !dto.getNombre().isBlank()) {
            juez.cambiarNombre(NormalizadorTexto.normalizarParaGuardar(dto.getNombre()));
        }

        if (dto.getJuezDesde() != null) {
            juez.cambiarJuezDesde(dto.getJuezDesde());
        }

        return convertirADTO(juezRepository.save(juez));
    }

    @Transactional
    public void eliminar(String codigo, JuezDTO dto) {

        Juez juez = obtenerJuez(codigo);

        if (casoJudicialRepository.existsByJuez_Id(juez.getId())) {
            throw new RecursoConDependenciasException(
                    "JuezConCasosJudicialesException",
                    "El juez tiene casos judiciales asociados, Asignar nuevo");
        }

        juez.darDeBaja(dto.getMotivoBaja());

        juezRepository.save(juez);
    }

    @Transactional
    public JuezDTO reactivar(String codigo) {

        Juez juez = obtenerJuez(codigo);
        juez.reactivar();
        juez = juezRepository.save(juez);

        return convertirADTO(juez);
    }

    private JuezDTO convertirADTO(Juez juez) {
        JuezDTO dto = new JuezDTO();

        dto.setId(juez.getId());
        dto.setNombre(juez.getNombre());
        dto.setJuezDesde(juez.getJuezDesde());
        dto.setAniosServicio(juez.calcularAniosServicio());
        dto.setCodigo(juez.getCodigo());
        dto.setActivo(juez.isActivo());
        dto.setMotivoBaja(juez.getMotivoBaja());
        dto.setFechaCreacion(juez.getFechaCreacion());
        dto.setFechaModificacion(juez.getFechaModificacion());
        dto.setCreadoPor(juez.getCreadoPor());
        dto.setModificadoPor(juez.getModificadoPor());

        return dto;
    }

    private Juez convertirAEntidad(JuezDTO dto) {
        String nombre = NormalizadorTexto.normalizarParaGuardar(dto.getNombre());
        return new Juez(nombre, dto.getJuezDesde());
    }

    // -------Aux--------
    private Juez obtenerJuez(String codigo) {
        Optional<Juez> resultado = juezRepository.findByCodigo(codigo);

        if (resultado.isEmpty()) {
            throw new RecursoNoEncontradoException("Juez", codigo);
        }

        return resultado.get();
    }
}
