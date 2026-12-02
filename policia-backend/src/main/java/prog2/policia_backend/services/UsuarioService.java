package prog2.policia_backend.services;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.EnumMap;
import java.util.Optional;

import lombok.RequiredArgsConstructor;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

import prog2.policia_backend.DTOs.CambioPasswordDTO;
import prog2.policia_backend.DTOs.RestablecerPasswordDTO;
import prog2.policia_backend.repositories.UsuarioRepository;
import prog2.policia_backend.DTOs.UsuarioDTO;
import prog2.policia_backend.enums.Entidad;
import prog2.policia_backend.exceptions.OperacionNoPermitidaException;
import prog2.policia_backend.exceptions.RecursoNoEncontradoException;
import prog2.policia_backend.models.Rol;
import prog2.policia_backend.models.Usuario;
import prog2.policia_backend.security.AutorizadorPermisos;
import prog2.policia_backend.services.rules.ReglaBajaUsuario;
import prog2.policia_backend.services.rules.ResultadoReglaBajaUsuario;
import prog2.policia_backend.DTOs.ResultadoBajaUsuarioDTO;
import prog2.policia_backend.repositories.RolRepository;
import prog2.policia_backend.utils.GeneradorCodigo;
import prog2.policia_backend.utils.NormalizadorTexto;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;
    private final List<ReglaBajaUsuario> reglasBajaUsuario;
    private final AutorizadorPermisos autorizadorPermisos;

    public List<UsuarioDTO> listarAutorizados(Boolean activo, Authentication autenticacion) {
        if (autorizadorPermisos.puedeLeerTodo(autenticacion, Entidad.USUARIO)) {
            return listar(activo);
        }
        if (!autorizadorPermisos.puedeLeerPropios(autenticacion, Entidad.USUARIO)) {
            throw new AccessDeniedException("No tiene permiso para consultar usuarios");
        }
        return listarPropio(autenticacion.getName(), activo);
    }

    @Transactional(readOnly = true)
    public UsuarioDTO buscarPorCodigoAutorizado(String codigo, Authentication autenticacion) {
        if (!autorizadorPermisos.puedeLeerTodo(autenticacion, Entidad.USUARIO)
                && (!autorizadorPermisos.puedeLeerPropios(autenticacion, Entidad.USUARIO)
                || !codigo.equalsIgnoreCase(autenticacion.getName()))) {
            throw new AccessDeniedException("No tiene permiso para consultar este usuario");
        }
        return buscarPorCodigo(codigo);
    }

    public List<UsuarioDTO> listar(Boolean activo) {
        List<Usuario> usuarios = usuarioRepository.findAll();

        List<UsuarioDTO> resultado = new ArrayList<>();

        for (Usuario usuario : usuarios) {
            resultado.add(convertirADTO(usuario));
        }

        return resultado;
    }

    public List<UsuarioDTO> listarPropio(String codigo, Boolean activo) {
        Usuario usuario = obtenerUsuario(codigo);
        List<UsuarioDTO> resultado = new ArrayList<>();
        resultado.add(convertirADTO(usuario));

        return resultado;
    }

    @Transactional(readOnly = true)
    public UsuarioDTO buscarPorCodigo(String codigo) {
        Usuario usuario = obtenerUsuario(codigo);
        UsuarioDTO dto = convertirADTO(usuario);
        dto.setHabilitacion(usuario.getRol().getHabilitacion());
        return dto;
    }

    @Transactional
    public UsuarioDTO guardar(UsuarioDTO dto) {
        String nombreRol = NormalizadorTexto.normalizarConstante(dto.getRol());
        Rol rol = obtenerRol(nombreRol);

        Usuario usuario = new Usuario(
                NormalizadorTexto.normalizarParaGuardar(dto.getNombre()),
                dto.getFechaNacimiento(),
                rol);
        usuario.cambiarPassword(passwordEncoder.encode(dto.getPassword()));

        usuario = usuarioRepository.save(usuario);

        usuario.asignarCodigo(generarCodigoDisponible(rol.getPrefijo()));

        usuario = usuarioRepository.save(usuario);

        return convertirADTO(usuario);
    }

    @Transactional
    public UsuarioDTO actualizar(String codigo, UsuarioDTO dto) {
        Usuario usuario = obtenerUsuarioBloqueado(codigo);

        usuario.validarActivo();

        if (dto.getRol() != null) {
            String nombreRol = NormalizadorTexto.normalizarConstante(dto.getRol());

            if (!usuario.getRol().getNombre().equalsIgnoreCase(nombreRol)) {
                throw new OperacionNoPermitidaException("No se puede cambiar el rol de un usuario existente.");
            }
        }

        if (dto.getNombre() != null && !dto.getNombre().isBlank()) {
            usuario.cambiarNombre(NormalizadorTexto.normalizarParaGuardar(dto.getNombre()));
        }

        if (dto.getFechaNacimiento() != null) {
            usuario.cambiarFechaNacimiento(dto.getFechaNacimiento());
        }

        if (dto.getPassword() != null && !dto.getPassword().isBlank()) {
            usuario.cambiarPassword(passwordEncoder.encode(dto.getPassword()));
        }

        return convertirADTO(usuarioRepository.save(usuario));
    }

    @Transactional
    public ResultadoBajaUsuarioDTO eliminar(String codigo, UsuarioDTO dto) {
        Usuario usuario = obtenerUsuarioBloqueado(codigo);

        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();

        if (usuario.getCodigo().equals(autenticacion.getName())) {
            throw new OperacionNoPermitidaException("Un usuario no puede darse de baja a sí mismo");
        }

        usuario.validarPuedeDarseDeBaja(dto.getMotivoBaja());

        List<ResultadoReglaBajaUsuario> resultados = prepararBajaUsuario(usuario,
                Boolean.TRUE.equals(dto.getConfirmarDesvinculacionFiscalia()));
        usuario.darDeBaja(dto.getMotivoBaja());

        usuarioRepository.save(usuario);
        Map<Entidad, Integer> desvinculaciones = new EnumMap<>(Entidad.class);
        StringBuilder mensaje = new StringBuilder("Usuario dado de baja.");
        for (ResultadoReglaBajaUsuario resultado : resultados) {
            if (resultado.getCantidad() > 0) {
                Integer anterior = desvinculaciones.get(resultado.getEntidad());
                int cantidad = resultado.getCantidad() + (anterior == null ? 0 : anterior);
                desvinculaciones.put(resultado.getEntidad(), cantidad);
                mensaje.append(" ").append(resultado.getMensaje());
            }
        }
        return new ResultadoBajaUsuarioDTO(usuario.getCodigo(), desvinculaciones.get(Entidad.ASALTANTE),
                mensaje.toString(), desvinculaciones);
    }

    private List<ResultadoReglaBajaUsuario> prepararBajaUsuario(Usuario usuario, boolean desvinculacionConfirmada) {
        List<ResultadoReglaBajaUsuario> resultados = new ArrayList<>();
        for (ReglaBajaUsuario regla : reglasBajaUsuario) {
            resultados.add(regla.prepararBaja(usuario, desvinculacionConfirmada));
        }
        return resultados;
    }

    private Usuario obtenerUsuarioBloqueado(String codigo) {
        Optional<Usuario> resultado = usuarioRepository.findConBloqueoByCodigo(codigo.trim().toUpperCase(java.util.Locale.ROOT));
        if (resultado.isEmpty()) {
            throw new RecursoNoEncontradoException("Usuario", codigo);
        }
        return resultado.get();
    }

    @Transactional
    public UsuarioDTO reactivar(String codigo) {
        Usuario usuario = obtenerUsuario(codigo);
        if (!Boolean.TRUE.equals(usuario.getRol().getActivo())) {
            throw new OperacionNoPermitidaException("No se puede reactivar un usuario asociado a un rol inactivo.");
        }
        usuario.reactivar();

        return convertirADTO(usuarioRepository.save(usuario));
    }

    // Métodos de mapeo
    private UsuarioDTO convertirADTO(Usuario usuario) {
        UsuarioDTO dto = new UsuarioDTO();

        dto.setMotivoBaja(usuario.getMotivoBaja());
        dto.setId(usuario.getId());
        dto.setCodigo(usuario.getCodigo());
        dto.setNombre(usuario.getNombre());
        dto.setFechaNacimiento(usuario.getFechaNacimiento());

        if (usuario.getFechaNacimiento() != null) {
            dto.setEdad(usuario.getEdad());
        }

        dto.setRol(usuario.getRol().getNombre());
        dto.setActivo(usuario.isActivo());

        dto.setFechaCreacion(usuario.getFechaCreacion());
        dto.setFechaModificacion(usuario.getFechaModificacion());
        dto.setCreadoPor(usuario.getCreadoPor());
        dto.setModificadoPor(usuario.getModificadoPor());

        return dto;
    }

    // Métodos auxiliares
    private Usuario obtenerUsuario(String codigo) {
        String codigoNormalizado = codigo != null ? codigo.trim().toUpperCase() : null;

        Optional<Usuario> resultado = usuarioRepository.findByCodigo(codigoNormalizado);

        if (resultado.isEmpty()) {
            throw new RecursoNoEncontradoException("Usuario", "código: " + codigo);
        }

        return resultado.get();
    }

    private String generarCodigoDisponible(String prefijo) {
        long numero = 1;
        String codigo;

        do {
            codigo = GeneradorCodigo.generar(prefijo, numero);
            numero++;
        } while (usuarioRepository.existsByCodigo(codigo));

        return codigo;
    }

    private Rol obtenerRol(String nombreRol) {
        Optional<Rol> resultado = rolRepository.findByNombre(nombreRol);

        if (resultado.isEmpty()) {
            throw new RecursoNoEncontradoException("Rol", nombreRol);
        }

        Rol rol = resultado.get();

        if (!Boolean.TRUE.equals(rol.getActivo())) {
            throw new OperacionNoPermitidaException("No se puede crear un usuario con un rol inactivo.");
        }

        return rol;
    }

    @Transactional
    public void cambiarPassword(CambioPasswordDTO dto) {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();

        Usuario usuario = obtenerUsuario(autenticacion.getName());

        if (!passwordEncoder.matches(dto.getPasswordActual(), usuario.getPassword())) {
            throw new OperacionNoPermitidaException("La contraseña actual es incorrecta");
        }

        usuario.validarActivo();

        usuario.cambiarPassword(passwordEncoder.encode(dto.getPasswordNueva()));

        usuarioRepository.save(usuario);
    }

    @Transactional
    public void restablecerPassword(String codigo, RestablecerPasswordDTO dto) {
        Usuario usuario = obtenerUsuario(codigo);

        usuario.validarActivo();

        usuario.cambiarPassword(passwordEncoder.encode(dto.getPasswordNueva()));
        usuarioRepository.save(usuario);
    }
}
