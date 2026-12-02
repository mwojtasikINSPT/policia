package prog2.policia_backend.services;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import lombok.RequiredArgsConstructor;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import prog2.policia_backend.DTOs.ArchivoPruebaDTO;
import prog2.policia_backend.DTOs.PresentacionPruebaCulpabilidadDTO;
import prog2.policia_backend.DTOs.PresentacionPruebaDefensaDTO;
import prog2.policia_backend.DTOs.PruebaCulpabilidadDTO;
import prog2.policia_backend.DTOs.PruebaDefensaDTO;
import prog2.policia_backend.enums.EstadoCasoJudicial;
import prog2.policia_backend.exceptions.ConflictoNegocioException;
import prog2.policia_backend.exceptions.RecursoNoEncontradoException;
import prog2.policia_backend.models.ArchivoPruebaDefensa;
import prog2.policia_backend.models.CasoJudicial;
import prog2.policia_backend.models.PruebaCulpabilidad;
import prog2.policia_backend.models.PruebaDefensa;
import prog2.policia_backend.models.SentenciaAsaltante;
import prog2.policia_backend.models.Usuario;
import prog2.policia_backend.repositories.ArchivoPruebaDefensaRepository;
import prog2.policia_backend.repositories.PruebaCulpabilidadRepository;
import prog2.policia_backend.repositories.PruebaDefensaRepository;

/** Presenta y consulta pruebas específicas, conservando su autoría y adjuntos históricos. */
@Service
@RequiredArgsConstructor
public class PruebasService {
    private final PruebaDefensaRepository pruebaDefensaRepository;
    private final PruebaCulpabilidadRepository pruebaCulpabilidadRepository;
    private final ArchivoPruebaDefensaRepository archivoPruebaDefensaRepository;
    private final AccesoJudicialService accesoJudicialService;
    private final ValidadorArchivoPruebaService validadorArchivoPruebaService;

    @Transactional
    @PreAuthorize("hasAuthority('ESCRITURA_PRUEBA_DEFENSA')")
    public PruebaDefensaDTO presentarDefensa(PresentacionPruebaDefensaDTO dto) {
        return presentarDefensa(dto, Collections.<MultipartFile>emptyList());
    }

    @Transactional
    @PreAuthorize("hasAuthority('ESCRITURA_PRUEBA_DEFENSA')")
    public PruebaDefensaDTO presentarDefensa(PresentacionPruebaDefensaDTO dto, List<MultipartFile> archivos) {
        SentenciaAsaltante participacion = accesoJudicialService
                .obtenerParticipacionDefensaParaPresentacion(dto.getAsaltanteCodigo(), dto.getCasoCodigo());
        CasoJudicial caso = participacion.getCasoJudicial();
        validarCasoAdmitePruebas(caso);
        Usuario abogado = accesoJudicialService.obtenerAbogadoAutenticado();
        // Validar antes de insertar; ambos registros pertenecen a esta transaccion.
        ArchivoPruebaDTO archivo = validadorArchivoPruebaService.validar(archivos);
        PruebaDefensa prueba = new PruebaDefensa(dto.getDescripcion().trim(), abogado,
                participacion.getAsaltante(), caso);
        prueba = pruebaDefensaRepository.save(prueba);
        if (archivo != null) {
            archivoPruebaDefensaRepository.save(new ArchivoPruebaDefensa(prueba,
                    archivo.getNombreOriginal(), archivo.getTipoContenido(), archivo.getContenido()));
        }
        return convertirDefensaADTO(prueba, archivo);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyAuthority('LECTURA_PRUEBA_DEFENSA', 'LECTURA_DATOS_PROPIOS_PRUEBA_DEFENSA')")
    public List<PruebaDefensaDTO> consultarDefensa(String asaltanteCodigo, String casoCodigo) {
        SentenciaAsaltante participacion = accesoJudicialService
                .obtenerParticipacionParaConsultaPruebasDefensa(asaltanteCodigo, casoCodigo);
        return pruebaDefensaRepository.consultarMetadatos(
                participacion.getAsaltante().getId(), participacion.getCasoJudicial().getId());
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyAuthority('LECTURA_PRUEBA_DEFENSA', 'LECTURA_DATOS_PROPIOS_PRUEBA_DEFENSA')")
    public ArchivoPruebaDTO descargarArchivoDefensa(Long id) {
        Optional<PruebaDefensa> resultado = pruebaDefensaRepository.findById(id);
        if (resultado.isEmpty()) {
            throw new RecursoNoEncontradoException("Prueba de defensa", id);
        }
        PruebaDefensa prueba = resultado.get();
        // Autorizar ANTES de recuperar la tabla que contiene el MEDIUMBLOB.
        accesoJudicialService.obtenerParticipacionParaConsultaPruebasDefensa(
                prueba.getAsaltante().getCodigo(), prueba.getCasoJudicial().getCodigo());
        Optional<ArchivoPruebaDefensa> adjunto = archivoPruebaDefensaRepository.findById(id);
        if (adjunto.isEmpty()) {
            throw new RecursoNoEncontradoException("Archivo adjunto de la prueba", id);
        }
        ArchivoPruebaDefensa archivo = adjunto.get();
        return new ArchivoPruebaDTO(archivo.getNombreOriginal(), archivo.getTipoContenido(), archivo.getTamano(), archivo.getContenido());
    }

    private PruebaDefensaDTO convertirDefensaADTO(PruebaDefensa prueba, ArchivoPruebaDTO archivo) {
        return new PruebaDefensaDTO(prueba.getId(), prueba.getDescripcion(), prueba.getFechaPresentacion(),
                prueba.getAbogado().getCodigo(), prueba.getAsaltante().getCodigo(), prueba.getCasoJudicial().getCodigo(),
                archivo == null ? null : archivo.getNombreOriginal(),
                archivo == null ? null : archivo.getTipoContenido(), archivo == null ? null : archivo.getTamano());
    }

    @Transactional
    @PreAuthorize("hasAuthority('ESCRITURA_PRUEBA_CULPABILIDAD')")
    public PruebaCulpabilidadDTO presentarCulpabilidad(PresentacionPruebaCulpabilidadDTO dto) {
        CasoJudicial caso = accesoJudicialService.obtenerCasoFiscaliaParaPresentacion(dto.getCasoCodigo());
        validarCasoAdmitePruebas(caso);
        // El acceso bloqueado ya verificó que el fiscal coincide con la identidad autenticada.
        PruebaCulpabilidad prueba = new PruebaCulpabilidad(dto.getDescripcion(), caso.getFiscal(), caso);
        return convertirCulpabilidadADTO(pruebaCulpabilidadRepository.save(prueba));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyAuthority('LECTURA_PRUEBA_CULPABILIDAD', 'LECTURA_DATOS_PROPIOS_PRUEBA_CULPABILIDAD')")
    public List<PruebaCulpabilidadDTO> consultarCulpabilidad(String casoCodigo) {
        CasoJudicial caso = accesoJudicialService.obtenerCasoParaConsultaPruebasCulpabilidad(casoCodigo);
        return pruebaCulpabilidadRepository.consultarPorCaso(caso.getId());
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyAuthority('LECTURA_PRUEBA_CULPABILIDAD', 'LECTURA_DATOS_PROPIOS_PRUEBA_CULPABILIDAD')")
    public PruebaCulpabilidadDTO consultarCulpabilidadPorId(Long id) {
        Optional<PruebaCulpabilidad> resultado = pruebaCulpabilidadRepository.findById(id);
        if (resultado.isEmpty()) {
            throw new RecursoNoEncontradoException("Prueba de culpabilidad", id);
        }
        PruebaCulpabilidad prueba = resultado.get();
        accesoJudicialService.obtenerCasoParaConsultaPruebasCulpabilidad(prueba.getCasoJudicial().getCodigo());
        return convertirCulpabilidadADTO(prueba);
    }

    private PruebaCulpabilidadDTO convertirCulpabilidadADTO(PruebaCulpabilidad prueba) {
        return new PruebaCulpabilidadDTO(prueba.getId(), prueba.getDescripcion(), prueba.getFechaPresentacion(),
                prueba.getFiscal().getCodigo(), prueba.getCasoJudicial().getCodigo());
    }

    private void validarCasoAdmitePruebas(CasoJudicial caso) {
        if (!caso.isActivo() || caso.getEstado() == EstadoCasoJudicial.CERRADO) {
            throw new ConflictoNegocioException("CasoCerradoParaPruebaException", "Solo se pueden presentar pruebas en casos judiciales activos y no cerrados");
        }
    }
}
