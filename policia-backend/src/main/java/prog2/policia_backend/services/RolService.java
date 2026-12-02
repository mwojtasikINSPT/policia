package prog2.policia_backend.services;

import prog2.policia_backend.exceptions.ConflictoNegocioException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import prog2.policia_backend.DTOs.RolDTO;
import prog2.policia_backend.DTOs.RolPermisoEntidadDTO;
import prog2.policia_backend.exceptions.OperacionNoPermitidaException;
import prog2.policia_backend.exceptions.RecursoNoEncontradoException;
import prog2.policia_backend.models.Rol;
import prog2.policia_backend.models.RolPermisoEntidad;
import prog2.policia_backend.repositories.RolRepository;
import prog2.policia_backend.repositories.UsuarioRepository;
import prog2.policia_backend.services.rules.ReglaRetiroHabilitacion;
import prog2.policia_backend.utils.GeneradorCodigo;
import prog2.policia_backend.utils.NormalizadorTexto;

@Service
@RequiredArgsConstructor
public class RolService {

    private final RolRepository rolRepository;
    private final UsuarioRepository usuarioRepository;
    private final List<ReglaRetiroHabilitacion> reglasRetiroHabilitacion;
    private final DesvinculacionDefensaService desvinculacionDefensaService;
    private final DesvinculacionFiscaliaService desvinculacionFiscaliaService;

    public List<RolDTO> listar(Boolean activo) {
        List<Rol> roles = rolRepository.findAll();

        List<RolDTO> resultado = new ArrayList<>();

        for (Rol rol : roles) {
            resultado.add(convertirADTO(rol));
        }

        return resultado;
    }

    public RolDTO buscarPorCodigo(String codigo) {
        return convertirADTO(obtenerRol(codigo));
    }

    // Cuenta la cantidad de defendidos asociados a los usuarios de ese rol
    @Transactional(readOnly = true)
    public long contarDefendidos(String codigo) {
        Rol rol = obtenerRol(codigo);
        return desvinculacionDefensaService.contarDefendidosPorRol(rol.getId());
    }

    @Transactional(readOnly = true)
    public long contarCasosFiscalia(String codigo) {
        Rol rol = obtenerRol(codigo);
        return desvinculacionFiscaliaService.contarCasosPorRol(rol.getId());
    }

    @Transactional
    public RolDTO guardar(RolDTO dto) {
        String nombreNormalizado = NormalizadorTexto.normalizarConstante(dto.getNombre());

        if (rolRepository.existsByNombre(nombreNormalizado)) {
            throw new ConflictoNegocioException("RolExistenteException", "Ya existe ese Rol");
        }

        Rol rol = convertirAEntidad(dto);

        rol = rolRepository.save(rol);
        rol.asignarCodigo(GeneradorCodigo.generar("ROL", rol.getId()));
        rol = rolRepository.save(rol);

        return convertirADTO(rol);
    }

    @Transactional
    public RolDTO actualizar(String codigo, RolDTO dto) {
        Rol rol = obtenerRol(codigo, true);
        gestionarRetiroHabilitacion(rol, dto);

        if (dto.getNombre() != null && !dto.getNombre().isBlank()) {
            String nombreNormalizado = NormalizadorTexto.normalizarConstante(dto.getNombre());

            if (!rol.getNombre().equals(nombreNormalizado)) {
                // La baja de un usuario no permite cambiar indirectamente su rol.
                if (usuarioRepository.existsByRol_Id(rol.getId())) {
                    throw new OperacionNoPermitidaException(
                            "No se puede renombrar un rol con usuarios asociados, activos o inactivos.");
                }
                if (rolRepository.existsByNombre(nombreNormalizado)) {
                    throw new ConflictoNegocioException("RolExistenteException", "Ya existe ese Rol");
                }
                rol.cambiarNombre(nombreNormalizado);
            }
        }

        if (dto.getDescripcion() != null) {
            rol.cambiarDescripcion(NormalizadorTexto.normalizarParaGuardar(dto.getDescripcion()));
        }

        if (dto.getPermisosPorEntidad() != null) {
            asignarPermisos(rol, dto.getPermisosPorEntidad());
        }

        if (dto.getPrefijo() != null) {
            rol.cambiarPrefijo(NormalizadorTexto.normalizarConstante(dto.getPrefijo()));
        }

        if (dto.isHabilitacionInformada()) {
            rol.cambiarHabilitacion(dto.getHabilitacion());
        }

        return convertirADTO(rolRepository.save(rol));
    }

    @Transactional
    public RolDTO eliminar(String codigo) {
        Rol rol = obtenerRol(codigo);

        rol.validarPuedeDarseDeBaja();

        if (usuarioRepository.existsByRol_IdAndActivoTrue(rol.getId())) {
            throw new OperacionNoPermitidaException("No se puede dar de baja un rol con usuarios activos asignados");
        }

        rol.darDeBaja();
        return convertirADTO(rolRepository.save(rol));
    }

    @Transactional
    public RolDTO reactivar(String codigo) {
        Rol rol = obtenerRol(codigo);

        rol.reactivar();

        return convertirADTO(rolRepository.save(rol));
    }

    // --- Métodos de Mapeo ---
    private RolDTO convertirADTO(Rol rol) {
        RolDTO dto = new RolDTO();

        dto.setId(rol.getId());
        dto.setCodigo(rol.getCodigo());
        dto.setNombre(rol.getNombre());
        dto.setDescripcion(rol.getDescripcion());
        dto.setPrefijo(rol.getPrefijo());
        dto.setHabilitacion(rol.getHabilitacion());

        Set<RolPermisoEntidadDTO> permisos = new HashSet<>();

        for (RolPermisoEntidad relacion : rol.getPermisosPorEntidad()) {
            RolPermisoEntidadDTO permisoDTO = new RolPermisoEntidadDTO();
            permisoDTO.setPermiso(relacion.getPermiso());
            permisoDTO.setEntidad(relacion.getEntidad());
            permisos.add(permisoDTO);
        }

        dto.setPermisosPorEntidad(permisos);
        dto.setActivo(rol.getActivo());
        dto.setFechaCreacion(rol.getFechaCreacion());
        dto.setFechaModificacion(rol.getFechaModificacion());
        dto.setCreadoPor(rol.getCreadoPor());
        dto.setModificadoPor(rol.getModificadoPor());

        return dto;
    }

    private Rol convertirAEntidad(RolDTO dto) {
        String nombre = NormalizadorTexto.normalizarConstante(dto.getNombre());
        String prefijo = NormalizadorTexto.normalizarConstante(dto.getPrefijo());
        String descripcion = NormalizadorTexto.normalizarParaGuardar(dto.getDescripcion());
        Rol rol = new Rol(
                nombre,
                prefijo,
                descripcion,
                dto.getHabilitacion());

        asignarPermisos(rol, dto.getPermisosPorEntidad());

        return rol;
    }

    // --- Métodos Auxiliares ---
    private Rol obtenerRol(String codigo) {
        return obtenerRol(codigo, false);
    }

    private Rol obtenerRol(String codigo, boolean bloquear) {
        String codigoNormalizado = codigo != null ? codigo.trim().toUpperCase() : null;

        Optional<Rol> resultado;
        if (bloquear) {
            resultado = rolRepository.findConBloqueoByCodigo(codigoNormalizado);
        } else {
            resultado = rolRepository.findByCodigo(codigoNormalizado);
        }

        if (resultado.isEmpty()) {
            throw new RecursoNoEncontradoException("Rol", "código: " + codigo);
        }

        return resultado.get();
    }

    private void gestionarRetiroHabilitacion(Rol rol, RolDTO dto) {
        if (!dto.isHabilitacionInformada() || rol.getHabilitacion() == dto.getHabilitacion()) {
            return;
        }

        for (ReglaRetiroHabilitacion regla : reglasRetiroHabilitacion) {
            if (rol.tieneHabilitacion(regla.getHabilitacion())) {
                regla.prepararRetiro(rol, Boolean.TRUE.equals(dto.getConfirmarDesvinculacionFiscalia()));
            }
        }
    }

    private void asignarPermisos(Rol rol, Set<RolPermisoEntidadDTO> permisosDTO) {
        if (permisosDTO == null) {
            rol.actualizarPermisos(null);
            return;
        }

        List<RolPermisoEntidad> permisos = new ArrayList<>();
        for (RolPermisoEntidadDTO dto : permisosDTO) {
            if (dto == null) {
                permisos.add(null);
            } else {
                permisos.add(new RolPermisoEntidad(rol, dto.getPermiso(), dto.getEntidad()));
            }
        }
        rol.actualizarPermisos(permisos);
    }
}
