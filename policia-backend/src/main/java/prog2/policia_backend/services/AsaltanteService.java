package prog2.policia_backend.services;

import prog2.policia_backend.exceptions.ConflictoNegocioException;
import java.util.ArrayList;
import org.springframework.security.access.prepost.PreAuthorize;
import prog2.policia_backend.DTOs.ProfesionalDisponibleDTO;
import prog2.policia_backend.DTOs.ResultadoAsignacionAbogadoDTO;
import prog2.policia_backend.enums.Habilitacion;
import prog2.policia_backend.models.Usuario;
import prog2.policia_backend.repositories.UsuarioRepository;
import prog2.policia_backend.repositories.RolRepository;
import java.util.List;
import java.util.Optional;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import prog2.policia_backend.DTOs.AsaltanteDTO;
import prog2.policia_backend.enums.Entidad;
import prog2.policia_backend.models.Asaltante;
import prog2.policia_backend.repositories.AsaltanteRepository;
import prog2.policia_backend.repositories.BandaRepository;
import prog2.policia_backend.exceptions.RecursoNoEncontradoException;
import prog2.policia_backend.models.Banda;
import prog2.policia_backend.models.SentenciaAsaltante;
import prog2.policia_backend.repositories.SentenciaAsaltanteRepository;
import prog2.policia_backend.security.AutorizadorPermisos;
import prog2.policia_backend.utils.GeneradorCodigo;
import prog2.policia_backend.utils.NormalizadorTexto;

@Service
@RequiredArgsConstructor
public class AsaltanteService {

    private final AsaltanteRepository asaltanteRepository;
    private final BandaRepository bandaRepository;
    private final SentenciaAsaltanteRepository sentenciaAsaltanteRepository;
    private final CasoJudicialService casoJudicialService;
    private final AutorizadorPermisos autorizadorPermisos;
    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;

    public List<AsaltanteDTO> listar(Boolean activo) {
        List<Asaltante> asaltantes = asaltanteRepository.findAll();

        List<AsaltanteDTO> resultado = new java.util.ArrayList<>();

        for (Asaltante asaltante : asaltantes) {
            resultado.add(convertirADTO(asaltante));
        }

        return resultado;
    }

    public AsaltanteDTO buscarPorCodigo(String codigo) {
        return convertirADTO(obtenerAsaltante(codigo));
    }

    @Transactional
    public AsaltanteDTO guardar(AsaltanteDTO dto) {
        Asaltante asaltante = convertirAEntidad(dto);

        asaltante = asaltanteRepository.save(asaltante);

        asaltante.asignarCodigo(GeneradorCodigo.generar("ASS", asaltante.getId()));

        asaltante = asaltanteRepository.save(asaltante);

        return convertirADTO(asaltante);
    }

    @Transactional
    public AsaltanteDTO actualizar(String codigo, AsaltanteDTO dto) {

        Asaltante asaltante = obtenerAsaltante(codigo);

        asaltante.validarActivo();

        if (dto.getNombre() != null && !dto.getNombre().isBlank()) {
            asaltante.cambiarNombre(NormalizadorTexto.normalizarParaGuardar(dto.getNombre()));
        }

        if (Boolean.TRUE.equals(dto.getQuitarDeBanda())) {
            asaltante.quitarDeBanda();
        } else if (dto.getBandaCodigo() != null && !dto.getBandaCodigo().isBlank()) {
            validarPermisosAsignacionBanda();
            asaltante.cambiarBanda(obtenerBandaActiva(dto.getBandaCodigo()));
        }

        asaltante = asaltanteRepository.save(asaltante);

        return convertirADTO(asaltante);
    }

    @Transactional
    public void eliminar(String codigo, AsaltanteDTO dto) {
        Asaltante asaltante = obtenerAsaltante(codigo);

        asaltante.validarPuedeDarseDeBaja(dto.getMotivoBaja());

        List<SentenciaAsaltante> participaciones = sentenciaAsaltanteRepository.findByAsaltante_Id(asaltante.getId());

        for (SentenciaAsaltante participacion : participaciones) {
            participacion.extinguirPorFallecimiento();
        }

        sentenciaAsaltanteRepository.saveAll(participaciones);

        for (SentenciaAsaltante participacion : participaciones) {
            casoJudicialService.actualizarEstadoCaso(participacion.getCasoJudicial().getId());
        }

        asaltante.darDeBaja(dto.getMotivoBaja());
        asaltanteRepository.save(asaltante);
    }

    private AsaltanteDTO convertirADTO(Asaltante asaltante) {
        return new AsaltanteDTO(
                asaltante.getId(),
                asaltante.getNombre(),
                asaltante.getBanda() != null ? asaltante.getBanda().getCodigo() : null,
                asaltante.getCodigo(),
                asaltante.getAbogadoDefensor() != null ? asaltante.getAbogadoDefensor().getCodigo() : null,
                asaltante.getMotivoBaja(),
                null, // quitar de Banda
                asaltante.isActivo(),
                asaltante.getFechaCreacion(),
                asaltante.getFechaModificacion(),
                asaltante.getCreadoPor(),
                asaltante.getModificadoPor());
    }

    // Convierto un AsaltanteDTO en una entidad Asaltante para el Repo
    private Asaltante convertirAEntidad(AsaltanteDTO dto) {
        Banda banda = null;

        if (dto.getBandaCodigo() != null && !dto.getBandaCodigo().isBlank()) {
            validarPermisosAsignacionBanda();
            banda = obtenerBandaActiva(dto.getBandaCodigo());
        }

        return new Asaltante(
                NormalizadorTexto.normalizarParaGuardar(dto.getNombre()),
                banda);
    }

    private void validarPermisosAsignacionBanda() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (!autorizadorPermisos.puedeEscribir(autenticacion, Entidad.ASALTANTE)
                || !autorizadorPermisos.puedeLeerTodo(autenticacion, Entidad.BANDA)) {
            throw new AccessDeniedException("Se requieren ESCRITURA_ASALTANTE y LECTURA_BANDA para asignar una banda.");
        }
    }

    // ----Métodos Aux------
    private Asaltante obtenerAsaltante(String codigo) {
        Optional<Asaltante> resultado = asaltanteRepository.findByCodigo(codigo);

        if (resultado.isEmpty()) {
            throw new RecursoNoEncontradoException("Asaltante", codigo);
        }

        return resultado.get();
    }

    private Banda obtenerBandaActiva(String bandaCodigo) {
        Optional<Banda> resultado = bandaRepository.findByCodigo(bandaCodigo);

        if (resultado.isEmpty()) {
            throw new RecursoNoEncontradoException("Banda", bandaCodigo);
        }

        Banda banda = resultado.get();

        if (!banda.isActivo()) {
            throw new ConflictoNegocioException(
                    "BandaInactivaException",
                    "No se puede asignar, la banda está dada de baja");
        }

        return banda;
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('ESCRITURA_ASALTANTE')")
    public List<ProfesionalDisponibleDTO> listarAbogadosDisponibles() {
        List<ProfesionalDisponibleDTO> resultado = new ArrayList<>();
        for (Usuario usuario : usuarioRepository.findDisponiblesPorHabilitacion(Habilitacion.DEFENSA)) {
            resultado.add(new ProfesionalDisponibleDTO(usuario.getCodigo(), usuario.getNombre()));
        }
        return resultado;
    }

    @Transactional
    @PreAuthorize("hasAuthority('ESCRITURA_ASALTANTE')")
    public ResultadoAsignacionAbogadoDTO asignarAbogadoDefensor(String asaltanteCodigo, String abogadoCodigo) {
        Usuario abogado = obtenerAbogado(abogadoCodigo);
        Asaltante asaltante = obtenerAsaltanteBloqueado(asaltanteCodigo);
        String anterior = codigoAbogado(asaltante);
        asaltante.asignarAbogadoDefensor(abogado);
        asaltanteRepository.save(asaltante);
        String mensaje = "Abogado asignado correctamente";
        if (abogado.getCodigo().equals(anterior)) {
            mensaje = "El abogado ya estaba asignado al asaltante";
        } else if (anterior != null) {
            mensaje = "Abogado reasignado correctamente";
        }
        return new ResultadoAsignacionAbogadoDTO(asaltante.getCodigo(), anterior, abogado.getCodigo(), mensaje);
    }

    @Transactional
    @PreAuthorize("hasAuthority('ESCRITURA_ASALTANTE')")
    public ResultadoAsignacionAbogadoDTO desvincularAbogadoDefensor(String codigo) {
        Asaltante asaltante = obtenerAsaltanteBloqueado(codigo);
        String anterior = codigoAbogado(asaltante);
        asaltante.desvincularAbogadoDefensor();
        asaltanteRepository.save(asaltante);
        String mensaje = anterior == null ? "El asaltante ya se encontraba sin abogado" : "Abogado desvinculado correctamente";
        return new ResultadoAsignacionAbogadoDTO(asaltante.getCodigo(), anterior, null, mensaje);
    }

    private String codigoAbogado(Asaltante asaltante) {
        return asaltante.getAbogadoDefensor() == null ? null : asaltante.getAbogadoDefensor().getCodigo();
    }

    private Asaltante obtenerAsaltanteBloqueado(String codigo) {
        Optional<Asaltante> resultado = asaltanteRepository.findConBloqueoByCodigo(codigo.trim().toUpperCase(java.util.Locale.ROOT));
        if (resultado.isEmpty()) {
            throw new RecursoNoEncontradoException("Asaltante", codigo);
        }
        return resultado.get();
    }

    private Usuario obtenerAbogado(String codigo) {
        String codigoNormalizado = codigo.trim().toUpperCase(java.util.Locale.ROOT);
        Optional<Usuario> resultado = usuarioRepository.findConBloqueoByCodigo(codigoNormalizado);
        if (resultado.isEmpty()) {
            throw new RecursoNoEncontradoException("Abogado defensor", codigo, "AbogadoNoEncontradoException");
        }
        // La consulta bloqueada valida el estado actual, incluso si el rol ya estaba cargado.
        if (rolRepository.findConBloqueoParaHabilitacionByUsuarioCodigo(
                codigoNormalizado, Habilitacion.DEFENSA).isEmpty()) {
            throw new ConflictoNegocioException("RolAbogadoInvalidoException", "El defensor debe tener usuario y rol activos y habilitación para defensa");
        }
        return resultado.get();
    }
}
