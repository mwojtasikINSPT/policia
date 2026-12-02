package prog2.policia_backend.services;

import prog2.policia_backend.exceptions.ConflictoNegocioException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import prog2.policia_backend.DTOs.SucursalDTO;
import prog2.policia_backend.enums.MotivoBajaContrato;
import prog2.policia_backend.exceptions.RecursoNoEncontradoException;
import prog2.policia_backend.models.ContratoVigilancia;
import prog2.policia_backend.models.Sucursal;
import prog2.policia_backend.repositories.EntidadBancariaRepository;
import prog2.policia_backend.repositories.SucursalRepository;
import prog2.policia_backend.models.EntidadBancaria;
import prog2.policia_backend.repositories.ContratoVigilanciaRepository;
import prog2.policia_backend.utils.GeneradorCodigo;
import prog2.policia_backend.utils.NormalizadorTexto;

@Service
@RequiredArgsConstructor
public class SucursalService {

    private final SucursalRepository sucursalRepository;
    private final EntidadBancariaRepository entidadBancariaRepository;
    private final ContratoVigilanciaRepository contratoVigilanciaRepository;

    public List<SucursalDTO> listar(Boolean activo) {
        List<Sucursal> sucursales = sucursalRepository.findAll();

        List<SucursalDTO> resultado = new ArrayList<>();

        for (Sucursal sucursal : sucursales) {
            resultado.add(convertirADTO(sucursal));
        }

        return resultado;
    }

    public SucursalDTO buscarPorCodigo(String codigo) {
        return convertirADTO(obtenerSucursal(codigo));
    }

    public List<SucursalDTO> listarPorEntidadBancaria(String codigo) {

        EntidadBancaria entidad = obtenerEntidad(codigo);

        List<Sucursal> sucursales = sucursalRepository
                .findByEntidadBancaria_Id(entidad.getId());

        List<SucursalDTO> resultado = new ArrayList<>();

        for (Sucursal sucursal : sucursales) {
            resultado.add(convertirADTO(sucursal));
        }

        return resultado;
    }

    @Transactional
    public SucursalDTO guardar(SucursalDTO dto) {

        Sucursal sucursal = convertirAEntidad(dto);
        sucursal = sucursalRepository.save(sucursal);

        sucursal.asignarCodigo(GeneradorCodigo.generar("SUC", sucursal.getId()));
        sucursal = sucursalRepository.save(sucursal);

        return convertirADTO(sucursal);
    }

    @Transactional
    public SucursalDTO actualizar(String codigo, SucursalDTO dto) {

        Sucursal sucursal = obtenerSucursal(codigo);

        if (!sucursal.isActivo()) {
            throw new ConflictoNegocioException(
                    "SucursalYaCerradaException",
                    "La sucursal ya está cerrada.");
        }
        if (dto.getDomicilio() != null && !dto.getDomicilio().isBlank()) {
            sucursal.cambiarDomicilio(NormalizadorTexto.normalizarParaGuardar(dto.getDomicilio()));
        }
        if (dto.getCantEmpleados() != null) {
            sucursal.actualizarCantidadEmpleados(dto.getCantEmpleados());
        }
        if (dto.getEntidadBancariaCodigo() != null && !dto.getEntidadBancariaCodigo().isBlank()) {
            sucursal.cambiarEntidadBancaria(obtenerEntidadBancariaActiva(dto.getEntidadBancariaCodigo()));
        }

        return convertirADTO(sucursalRepository.save(sucursal));
    }

    @Transactional // Si falla la baja de alguno de los contratos o la suc, se revierte la
    // operación
    public void eliminar(String codigo, SucursalDTO dto) {

        Sucursal sucursal = obtenerSucursal(codigo);

        sucursal.validarPuedeCerrarse(dto.getMotivoCierre());

        List<ContratoVigilancia> contratosFuturos = contratoVigilanciaRepository
                .findBySucursal_IdAndFechaGreaterThanEqualAndActivoTrue(sucursal.getId(), LocalDate.now());

        for (ContratoVigilancia contrato : contratosFuturos) {
            contrato.darDeBaja(MotivoBajaContrato.CIERRE_SUCURSAL);
        }

        contratoVigilanciaRepository.saveAll(contratosFuturos);

        sucursal.cerrar(dto.getMotivoCierre());
        sucursalRepository.save(sucursal);
    }

    @Transactional
    public SucursalDTO reactivar(String codigo) {
        Sucursal sucursal = obtenerSucursal(codigo);
        if (!sucursal.getEntidadBancaria().isActivo()) {
            throw new ConflictoNegocioException("EntidadInactivaException", "La entidad se encuentra inactiva.");
        }
        sucursal.reactivar();

        return convertirADTO(sucursalRepository.save(sucursal));
    }

    private SucursalDTO convertirADTO(Sucursal sucursal) {
        SucursalDTO dto = new SucursalDTO();

        dto.setId(sucursal.getId());
        dto.setDomicilio(sucursal.getDomicilio());
        dto.setCantEmpleados(sucursal.getCantEmpleados());
        dto.setEntidadBancariaCodigo(sucursal.getEntidadBancaria().getCodigo());
        dto.setCodigo(sucursal.getCodigo());
        dto.setActivo(sucursal.isActivo());
        dto.setMotivoCierre(sucursal.getMotivoCierre());
        dto.setFechaCreacion(sucursal.getFechaCreacion());
        dto.setFechaModificacion(sucursal.getFechaModificacion());
        dto.setCreadoPor(sucursal.getCreadoPor());
        dto.setModificadoPor(sucursal.getModificadoPor());

        return dto;
    }

    private Sucursal convertirAEntidad(SucursalDTO dto) {
        String domicilio = NormalizadorTexto.normalizarParaGuardar(dto.getDomicilio());
        EntidadBancaria entidadBancaria = obtenerEntidadBancariaActiva(dto.getEntidadBancariaCodigo());
        return new Sucursal(domicilio, dto.getCantEmpleados(), entidadBancaria);
    }

    // -----Metodos Aux----
    private EntidadBancaria obtenerEntidad(String codigo) {
        Optional<EntidadBancaria> resultado = entidadBancariaRepository.findByCodigo(codigo);

        if (resultado.isEmpty()) {
            throw new RecursoNoEncontradoException("EntidadBancaria", codigo);
        }

        return resultado.get();
    }

    private EntidadBancaria obtenerEntidadBancariaActiva(String codigo) {
        EntidadBancaria entidad = obtenerEntidad(codigo);
        if (!entidad.isActivo()) {
            throw new ConflictoNegocioException("EntidadInactivaException", "La entidad se encuentra inactiva.");
        }
        return entidad;
    }

    private Sucursal obtenerSucursal(String codigo) {
        Optional<Sucursal> resultado = sucursalRepository.findByCodigo(codigo);

        if (resultado.isEmpty()) {
            throw new RecursoNoEncontradoException("Sucursal", codigo);
        }

        return resultado.get();
    }
}
