package prog2.policia_backend.services;

import prog2.policia_backend.exceptions.ConflictoNegocioException;
import java.util.Locale;
import org.springframework.security.access.prepost.PreAuthorize;
import prog2.policia_backend.DTOs.ProfesionalDisponibleDTO;
import prog2.policia_backend.DTOs.ResultadoAsignacionFiscalDTO;
import prog2.policia_backend.enums.Habilitacion;
import prog2.policia_backend.models.Usuario;
import prog2.policia_backend.repositories.RolRepository;
import prog2.policia_backend.repositories.UsuarioRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import prog2.policia_backend.DTOs.CasoJudicialDTO;
import prog2.policia_backend.DTOs.SentenciaAsaltanteDTO;
import prog2.policia_backend.exceptions.OperacionNoPermitidaException;
import prog2.policia_backend.exceptions.RecursoNoEncontradoException;
import prog2.policia_backend.models.Asaltante;
import prog2.policia_backend.models.Asalto;
import prog2.policia_backend.models.CasoJudicial;
import prog2.policia_backend.models.Juez;
import prog2.policia_backend.models.SentenciaAsaltante;
import prog2.policia_backend.repositories.AsaltanteRepository;
import prog2.policia_backend.repositories.AsaltoRepository;
import prog2.policia_backend.repositories.CasoJudicialRepository;
import prog2.policia_backend.repositories.JuezRepository;
import prog2.policia_backend.repositories.SentenciaAsaltanteRepository;
import prog2.policia_backend.utils.GeneradorCodigo;

// Gestiona los casos judiciales, sus jueces, estados y consultas.
@Service
@RequiredArgsConstructor
public class CasoJudicialService {

    private final CasoJudicialRepository casoJudicialRepository;
    private final AsaltoRepository asaltoRepository;
    private final JuezRepository juezRepository;
    private final AsaltanteRepository asaltanteRepository;
    private final SentenciaAsaltanteRepository sentenciaAsaltanteRepository;
    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;

    @Transactional(readOnly = true)
    public List<CasoJudicialDTO> listar() {
        List<CasoJudicial> casos = casoJudicialRepository.findAll();
        List<CasoJudicialDTO> resultado = new ArrayList<>();
        for (CasoJudicial entidad : casos) {
            resultado.add(convertirADTO(entidad));
        }
        return resultado;
    }

    @Transactional(readOnly = true)
    public CasoJudicialDTO buscarPorCodigo(String codigo) {
        return convertirADTO(obtenerCaso(codigo));
    }

    @Transactional
    public CasoJudicialDTO guardar(CasoJudicialDTO dto) {
        Asalto asalto = obtenerAsalto(dto.getAsaltoCodigo());
        Juez juez = obtenerJuezActivo(dto.getJuezCodigo());

        if (casoJudicialRepository.existsByAsalto_Id(asalto.getId())) {
            throw new ConflictoNegocioException(
                    "CasoJudicialYaExistenteException",
                    "Ya existe un caso judicial para este asalto y asaltante");
        }

        if (asalto.getAsaltantes().isEmpty()) {
            throw new OperacionNoPermitidaException("El asalto debe tener al menos un asaltante");
        }

        for (Asaltante asaltante : asalto.getAsaltantes()) {
            if (!asaltante.isActivo()) {
                throw new ConflictoNegocioException(
                        "PersonaInactivaException",
                        "No se puede modificar, la persona está dada de baja");
            }
        }

        CasoJudicial caso = new CasoJudicial(null, asalto, juez);
        caso = casoJudicialRepository.saveAndFlush(caso);

        caso.asignarCodigo(GeneradorCodigo.generar("CJU", caso.getId()));

        List<SentenciaAsaltante> sentencias = new ArrayList<>();

        for (Asaltante asaltante : asalto.getAsaltantes()) {
            sentencias.add(new SentenciaAsaltante(caso, asaltante));
        }

        sentenciaAsaltanteRepository.saveAll(sentencias);

        return convertirADTO(casoJudicialRepository.save(caso));
    }

    @Transactional
    public CasoJudicialDTO actualizar(String codigo, CasoJudicialDTO dto) {
        CasoJudicial caso = obtenerCasoBloqueado(codigo);

        caso.validarActivo();

        if (dto.getJuezCodigo() != null && !dto.getJuezCodigo().isBlank()) {
            Juez juez = obtenerJuezActivo(dto.getJuezCodigo());
            caso.cambiarJuez(juez);
        }

        return convertirADTO(casoJudicialRepository.save(caso));
    }

    @Transactional(readOnly = true)
    public List<CasoJudicialDTO> listarPorAsaltante(String codigo) {
        Asaltante asaltante = obtenerAsaltante(codigo);
        List<CasoJudicial> casos = casoJudicialRepository.findBySentencias_Asaltante_Id(asaltante.getId());
        List<CasoJudicialDTO> resultado = new ArrayList<>();

        for (CasoJudicial caso : casos) {
            resultado.add(convertirADTO(caso));
        }

        return resultado;
    }

    @Transactional(readOnly = true)
    public List<CasoJudicialDTO> listarPorJuez(String codigo) {
        Juez juez = obtenerJuez(codigo);
        List<CasoJudicial> casos = casoJudicialRepository.findByJuez_Id(juez.getId());
        List<CasoJudicialDTO> resultado = new ArrayList<>();

        for (CasoJudicial caso : casos) {
            resultado.add(convertirADTO(caso));
        }

        return resultado;
    }

    @Transactional
    public void eliminar(String codigo) {
        CasoJudicial caso = obtenerCasoBloqueado(codigo);
        caso.cerrarManualmente();
        casoJudicialRepository.save(caso);
    }

    @Transactional
    public CasoJudicialDTO reactivar(String codigo, String motivo) {
        CasoJudicial caso = obtenerCasoBloqueado(codigo);
        caso.reabrirPorApelacion(motivo);

        return convertirADTO(casoJudicialRepository.save(caso));
    }

    @Transactional
    public void actualizarEstadoSentenciado(Long casoId) {
        actualizarEstadoCaso(casoId);
    }

    private CasoJudicialDTO convertirADTO(CasoJudicial caso) {
        CasoJudicialDTO dto = new CasoJudicialDTO();

        dto.setId(caso.getId());
        dto.setCodigo(caso.getCodigo());
        dto.setActivo(caso.isActivo());
        dto.setSentenciado(caso.isSentenciado());
        dto.setAsaltoCodigo(caso.getAsalto().getCodigo());
        dto.setJuezCodigo(caso.getJuez().getCodigo());
        dto.setFiscalCodigo(caso.getFiscal() == null ? null : caso.getFiscal().getCodigo());
        dto.setEstado(caso.getEstado());
        dto.setMotivoReapertura(caso.getMotivoReapertura());

        List<String> codigos = new ArrayList<>();

        for (Asaltante asaltante : caso.getAsalto().getAsaltantes()) {
            codigos.add(asaltante.getCodigo());
        }

        dto.setAsaltanteCodigos(codigos);
        dto.setFechaCreacion(caso.getFechaCreacion());
        dto.setFechaModificacion(caso.getFechaModificacion());
        dto.setCreadoPor(caso.getCreadoPor());
        dto.setModificadoPor(caso.getModificadoPor());

        return dto;
    }

    private CasoJudicial obtenerCasoBloqueado(String codigo) {
        Optional<CasoJudicial> resultado = casoJudicialRepository.findConBloqueoByCodigo(codigo);
        if (resultado.isEmpty()) {
            throw new RecursoNoEncontradoException("CasoJudicial", codigo);
        }
        return resultado.get();
    }

    private CasoJudicial obtenerCaso(String codigo) {
        Optional<CasoJudicial> resultado = casoJudicialRepository.findByCodigo(codigo);

        if (resultado.isEmpty()) {
            throw new RecursoNoEncontradoException("CasoJudicial", codigo);
        }

        return resultado.get();
    }

    private Asalto obtenerAsalto(String codigo) {
        Optional<Asalto> resultado = asaltoRepository.findByCodigo(codigo);

        if (resultado.isEmpty()) {
            throw new RecursoNoEncontradoException("Asalto", codigo);
        }

        return resultado.get();
    }

    private Asaltante obtenerAsaltante(String codigo) {
        Optional<Asaltante> resultado = asaltanteRepository.findByCodigo(codigo);

        if (resultado.isEmpty()) {
            throw new RecursoNoEncontradoException("Asaltante", codigo);
        }

        return resultado.get();
    }

    private Juez obtenerJuez(String codigo) {
        Optional<Juez> resultado = juezRepository.findByCodigo(codigo);

        if (resultado.isEmpty()) {
            throw new RecursoNoEncontradoException("Juez", codigo);
        }

        return resultado.get();
    }

    private Juez obtenerJuezActivo(String codigo) {
        Juez juez = obtenerJuez(codigo);

        if (!juez.isActivo()) {
            throw new ConflictoNegocioException(
                    "PersonaInactivaException",
                    "No se puede modificar, la persona está dada de baja");
        }

        return juez;
    }

    @Transactional
    public void registrarSentencia(String casoCodigo, String asaltanteCodigo, boolean condenado, int tiempoCarcel) {
        CasoJudicial caso = obtenerCasoBloqueado(casoCodigo);
        Asaltante asaltante = obtenerAsaltante(asaltanteCodigo);

        caso.validarActivo();

        boolean participa = false;

        for (Asaltante participante : caso.getAsalto().getAsaltantes()) {
            if (participante.getId().equals(asaltante.getId())) {
                participa = true;
                break;
            }
        }

        if (!participa) {
            throw new ConflictoNegocioException("AsaltanteNoParticipaEnAsaltoException", "El asaltante indicado no participó del asalto");
        }

        Optional<SentenciaAsaltante> resultado = sentenciaAsaltanteRepository.findByCasoJudicial_IdAndAsaltante_Id(caso.getId(), asaltante.getId());

        if (resultado.isEmpty()) {
            throw new RecursoNoEncontradoException("SentenciaAsaltante", asaltanteCodigo);
        }

        SentenciaAsaltante sentencia = resultado.get();

        sentencia.registrarSentencia(condenado, tiempoCarcel);
        sentenciaAsaltanteRepository.save(sentencia);

        actualizarEstadoSentenciado(caso.getId());
    }

    @Transactional
    public void modificarSentencia(String casoCodigo, String asaltanteCodigo, boolean condenado, int tiempoCarcel) {
        CasoJudicial caso = obtenerCasoBloqueado(casoCodigo);
        Asaltante asaltante = obtenerAsaltante(asaltanteCodigo);

        caso.validarActivo();

        Optional<SentenciaAsaltante> resultado = sentenciaAsaltanteRepository.findByCasoJudicial_IdAndAsaltante_Id(caso.getId(), asaltante.getId());

        if (resultado.isEmpty()) {
            throw new RecursoNoEncontradoException("SentenciaAsaltante", asaltanteCodigo);
        }

        SentenciaAsaltante sentencia = resultado.get();

        sentencia.modificarSentencia(condenado, tiempoCarcel);
        sentenciaAsaltanteRepository.save(sentencia);
    }

    @Transactional(readOnly = true)
    public List<SentenciaAsaltanteDTO> listarSentenciasPorCaso(String casoCodigo) {
        CasoJudicial caso = obtenerCaso(casoCodigo);
        List<SentenciaAsaltante> sentencias = sentenciaAsaltanteRepository.findByCasoJudicial_Id(caso.getId());
        return convertirSentenciasADTO(sentencias);
    }

    @Transactional(readOnly = true)
    public List<SentenciaAsaltanteDTO> listarSentenciasPorAsaltante(String asaltanteCodigo) {
        Asaltante asaltante = obtenerAsaltante(asaltanteCodigo);
        List<SentenciaAsaltante> sentencias = sentenciaAsaltanteRepository.findByAsaltante_Id(asaltante.getId());
        return convertirSentenciasADTO(sentencias);
    }

    private List<SentenciaAsaltanteDTO> convertirSentenciasADTO(List<SentenciaAsaltante> sentencias) {
        List<SentenciaAsaltanteDTO> resultado = new ArrayList<>();

        for (SentenciaAsaltante sentencia : sentencias) {
            SentenciaAsaltanteDTO dto = new SentenciaAsaltanteDTO();
            dto.setAsaltanteCodigo(sentencia.getAsaltante().getCodigo());
            dto.setCasoCodigo(sentencia.getCasoJudicial().getCodigo());
            dto.setEstado(sentencia.getEstado());
            dto.setSentenciado(sentencia.isSentenciado());
            dto.setCondenado(sentencia.isSentenciado() ? sentencia.isCondenado() : null);
            dto.setTiempoCarcel(sentencia.isSentenciado() ? sentencia.getTiempoCarcel() : null);
            resultado.add(dto);
        }

        return resultado;
    }

    @Transactional
    public void actualizarEstadoCaso(Long casoId) {
        Optional<CasoJudicial> resultado = casoJudicialRepository.findConBloqueoById(casoId);

        if (resultado.isEmpty()) {
            throw new RecursoNoEncontradoException("CasoJudicial", String.valueOf(casoId));
        }

        CasoJudicial caso = resultado.get();
        List<SentenciaAsaltante> participaciones = sentenciaAsaltanteRepository.findByCasoJudicial_Id(casoId);

        if (participaciones.isEmpty()) {
            return;
        }

        caso.actualizarEstadoPorParticipaciones(participaciones);

        casoJudicialRepository.save(caso);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('ESCRITURA_CASO_JUDICIAL')")
    public List<ProfesionalDisponibleDTO> listarFiscalesDisponibles() {
        List<ProfesionalDisponibleDTO> resultado = new ArrayList<>();
        for (Usuario usuario : usuarioRepository.findDisponiblesPorHabilitacion(Habilitacion.FISCALIA)) {
            resultado.add(new ProfesionalDisponibleDTO(usuario.getCodigo(), usuario.getNombre()));
        }
        return resultado;
    }

    @Transactional
    @PreAuthorize("hasAuthority('ESCRITURA_CASO_JUDICIAL')")
    public ResultadoAsignacionFiscalDTO asignarFiscal(String casoCodigo, String fiscalCodigo) {
        Usuario fiscal = obtenerFiscal(fiscalCodigo);
        CasoJudicial caso = obtenerCasoParaAsignacion(casoCodigo);
        String anterior = codigoFiscal(caso);
        caso.asignarFiscal(fiscal);
        casoJudicialRepository.save(caso);
        String mensaje = "Fiscal asignado correctamente.";
        if (fiscal.getCodigo().equals(anterior)) {
            mensaje = "El fiscal ya estaba asignado al caso.";
        } else if (anterior != null) {
            mensaje = "Fiscal reasignado correctamente.";
        }
        return new ResultadoAsignacionFiscalDTO(caso.getCodigo(), anterior, fiscal.getCodigo(), mensaje);
    }

    @Transactional
    @PreAuthorize("hasAuthority('ESCRITURA_CASO_JUDICIAL')")
    public ResultadoAsignacionFiscalDTO desvincularFiscal(String codigo) {
        CasoJudicial caso = obtenerCasoParaAsignacion(codigo);
        String anterior = codigoFiscal(caso);
        caso.desvincularFiscal();
        casoJudicialRepository.save(caso);
        String mensaje = anterior == null ? "El caso ya se encontraba sin fiscal." : "Fiscal desvinculado correctamente.";
        return new ResultadoAsignacionFiscalDTO(caso.getCodigo(), anterior, null, mensaje);
    }

    private Usuario obtenerFiscal(String codigo) {
        String normalizado = codigo.trim().toUpperCase(Locale.ROOT);
        Optional<Usuario> resultado = usuarioRepository.findConBloqueoByCodigo(normalizado);
        if (resultado.isEmpty()) {
            throw new RecursoNoEncontradoException("Fiscal", codigo);
        }
        // El orden usuario, rol, caso coincide con la presentación de pruebas.
        if (rolRepository.findConBloqueoParaHabilitacionByUsuarioCodigo(normalizado, Habilitacion.FISCALIA).isEmpty()) {
            throw new ConflictoNegocioException("FiscalNoHabilitadoException",
                    "El fiscal y su rol deben estar activos y habilitados para fiscalía.");
        }
        return resultado.get();
    }

    private CasoJudicial obtenerCasoParaAsignacion(String codigo) {
        Optional<CasoJudicial> resultado = casoJudicialRepository
                .findConBloqueoByCodigo(codigo.trim().toUpperCase(Locale.ROOT));
        if (resultado.isEmpty()) {
            throw new RecursoNoEncontradoException("Caso judicial", codigo);
        }
        return resultado.get();
    }

    private String codigoFiscal(CasoJudicial caso) {
        return caso.getFiscal() == null ? null : caso.getFiscal().getCodigo();
    }
}
