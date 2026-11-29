package prog2.policia_backend.services;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import prog2.policia_backend.DTOs.EntidadBancariaDTO;
import prog2.policia_backend.exceptions.EntidadBancariaConSucursalesException;
import prog2.policia_backend.exceptions.EntidadInactivaException;
import prog2.policia_backend.exceptions.EntidadYaActivaException;
import prog2.policia_backend.exceptions.EntidadYaInactivaException;
import prog2.policia_backend.exceptions.MotivoBajaObligatorioException;
import prog2.policia_backend.exceptions.OperacionNoPermitidaException;
import prog2.policia_backend.exceptions.RecursoNoEncontradoException;
import prog2.policia_backend.models.EntidadBancaria;
import prog2.policia_backend.repositories.EntidadBancariaRepository;
import prog2.policia_backend.repositories.SucursalRepository;
import prog2.policia_backend.utils.GeneradorCodigo;
import prog2.policia_backend.utils.NormalizadorTexto;

@Service
@RequiredArgsConstructor
public class EntidadBancariaService {

    private final EntidadBancariaRepository entidadBancariaRepository;
    private final SucursalRepository sucursalRepository;

    public List<EntidadBancariaDTO> listar(Boolean activo) {

        List<EntidadBancaria> entidades;

        if (activo == null) {
            entidades = entidadBancariaRepository.findAll();
        } else {
            entidades = entidadBancariaRepository.findByActivo(activo);
        }

        List<EntidadBancariaDTO> resultado = new ArrayList<>();

        for (EntidadBancaria entidad : entidades) {
            resultado.add(convertirADTO(entidad));
        }

        return resultado;
    }

    public EntidadBancariaDTO buscarPorCodigo(String codigo) {
        return convertirADTO(obtenerEntidad(codigo));
    }

    @Transactional
    public EntidadBancariaDTO guardar(EntidadBancariaDTO dto) {
        EntidadBancaria entidad = convertirAEntidad(dto);

        if (entidadBancariaRepository.existsByNombreIgnoreCase(entidad.getNombre())) {
            throw new OperacionNoPermitidaException("Ya existe una entidad bancaria con ese nombre");
        }

        entidad = entidadBancariaRepository.save(entidad);

        entidad.asignarCodigo(GeneradorCodigo.generar("EBA", entidad.getId()));

        entidad = entidadBancariaRepository.save(entidad);

        return convertirADTO(entidad);
    }

    public EntidadBancariaDTO actualizar(String codigo, EntidadBancariaDTO dto) {

        EntidadBancaria entidad = obtenerEntidad(codigo);

        if (!entidad.isActivo()) {
            throw new EntidadInactivaException();
        }
        if (dto.getNombre() != null && !dto.getNombre().isBlank()) {
            String nombre = NormalizadorTexto.normalizarParaGuardar(dto.getNombre());

            if (entidadBancariaRepository.existsByNombreIgnoreCaseAndIdNot(nombre, entidad.getId())) {
                throw new OperacionNoPermitidaException("Ya existe una entidad bancaria con ese nombre");
            }

            entidad.cambiarNombre(nombre);
        }
        if (dto.getDomicilioCentral() != null && !dto.getDomicilioCentral().isBlank()) {
            entidad.cambiarDomicilioCentral(
                    NormalizadorTexto.normalizarParaGuardar(dto.getDomicilioCentral()));
        }

        return convertirADTO(entidadBancariaRepository.save(entidad));
    }

    // EB con SUC activa no se puede eliminar
    public void eliminar(String codigo, EntidadBancariaDTO dto) {

        EntidadBancaria entidadBancaria = obtenerEntidad(codigo);

        if (!entidadBancaria.isActivo()) {
            throw new EntidadYaInactivaException();
        }
        if (dto.getMotivoBaja() == null) {
            throw new MotivoBajaObligatorioException();
        }
        if (sucursalRepository.existsByEntidadBancaria_IdAndActivoTrue(entidadBancaria.getId())) {
            throw new EntidadBancariaConSucursalesException();
        }

        entidadBancaria.darDeBaja(dto.getMotivoBaja());
        entidadBancariaRepository.save(entidadBancaria);
    }

    public EntidadBancariaDTO reactivar(String codigo) {

        EntidadBancaria entidadBancaria = obtenerEntidad(codigo);

        if (entidadBancaria.isActivo()) {
            throw new EntidadYaActivaException();
        }

        entidadBancaria.reactivar();

        entidadBancaria = entidadBancariaRepository.save(entidadBancaria);

        return convertirADTO(entidadBancaria);
    }

    private EntidadBancariaDTO convertirADTO(EntidadBancaria entidad) {
        EntidadBancariaDTO dto = new EntidadBancariaDTO();

        dto.setId(entidad.getId());
        dto.setDomicilioCentral(entidad.getDomicilioCentral());
        dto.setCodigo(entidad.getCodigo());
        dto.setNombre(entidad.getNombre());
        dto.setActivo(entidad.isActivo());
        dto.setMotivoBaja(entidad.getMotivoBaja());
        dto.setFechaCreacion(entidad.getFechaCreacion());
        dto.setFechaModificacion(entidad.getFechaModificacion());
        dto.setCreadoPor(entidad.getCreadoPor());
        dto.setModificadoPor(entidad.getModificadoPor());

        return dto;
    }

    private EntidadBancaria convertirAEntidad(
            EntidadBancariaDTO dto) {

        String nombre = NormalizadorTexto.normalizarParaGuardar(dto.getNombre());
        return new EntidadBancaria(nombre, dto.getDomicilioCentral());
    }

    // --------
    private EntidadBancaria obtenerEntidad(String codigo) {
        Optional<EntidadBancaria> resultado = entidadBancariaRepository.findByCodigo(codigo);

        if (resultado.isEmpty()) {
            throw new RecursoNoEncontradoException("EntidadBancaria", codigo);
        }

        return resultado.get();
    }

}
