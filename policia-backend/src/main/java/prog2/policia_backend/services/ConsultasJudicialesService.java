package prog2.policia_backend.services;

import java.util.ArrayList;
import java.util.List;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import prog2.policia_backend.DTOs.AsaltanteFiscaliaDTO;
import prog2.policia_backend.DTOs.CasoDefensaDTO;
import prog2.policia_backend.DTOs.CasoFiscaliaDTO;
import prog2.policia_backend.DTOs.DefendidoDTO;
import prog2.policia_backend.DTOs.SentenciaAsaltanteDTO;
import prog2.policia_backend.enums.Entidad;
import prog2.policia_backend.models.Asaltante;
import prog2.policia_backend.models.CasoJudicial;
import prog2.policia_backend.models.SentenciaAsaltante;
import prog2.policia_backend.models.Usuario;
import prog2.policia_backend.repositories.AsaltanteRepository;
import prog2.policia_backend.repositories.CasoJudicialRepository;
import prog2.policia_backend.repositories.SentenciaAsaltanteRepository;

/** Consulta defendidos y casos de fiscalía con DTO restringidos a cada alcance. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ConsultasJudicialesService {
    private final AccesoJudicialService accesoJudicialService;
    private final AsaltanteRepository asaltanteRepository;
    private final CasoJudicialRepository casoJudicialRepository;
    private final SentenciaAsaltanteRepository sentenciaAsaltanteRepository;

    public List<DefendidoDTO> listarDefendidos() {
        Usuario abogado = accesoJudicialService.obtenerAbogadoAutenticado();
        List<DefendidoDTO> resultado = new ArrayList<>();
        for (Asaltante defendido : asaltanteRepository.findByAbogadoDefensor_Codigo(abogado.getCodigo())) {
            resultado.add(convertirDefendido(defendido));
        }
        return resultado;
    }

    public DefendidoDTO consultarDefendido(String codigo) {
        return convertirDefendido(accesoJudicialService.obtenerDefendidoAutorizado(codigo));
    }

    public List<CasoDefensaDTO> listarCasosDefensa(String codigo) {
        Asaltante defendido = accesoJudicialService.obtenerDefendidoParaConsultaJudicial(codigo);
        List<CasoDefensaDTO> resultado = new ArrayList<>();
        for (SentenciaAsaltante participacion : sentenciaAsaltanteRepository.findByAsaltante_Id(defendido.getId())) {
            resultado.add(convertirCasoDefensa(participacion));
        }
        return resultado;
    }

    public CasoDefensaDTO consultarCasoDefensa(String codigo, String casoCodigo) {
        return convertirCasoDefensa(accesoJudicialService.obtenerParticipacionDefensaParaConsulta(codigo, casoCodigo));
    }

    private DefendidoDTO convertirDefendido(Asaltante defendido) {
        return new DefendidoDTO(defendido.getCodigo(), defendido.getNombre(), defendido.isActivo(), defendido.getMotivoBaja());
    }

    private CasoDefensaDTO convertirCasoDefensa(SentenciaAsaltante participacion) {
        CasoJudicial caso = participacion.getCasoJudicial();
        Boolean condenado = null;
        Integer tiempoCarcel = null;
        if (participacion.isSentenciado()) {
            condenado = participacion.isCondenado();
            tiempoCarcel = participacion.getTiempoCarcel();
        }
        return new CasoDefensaDTO(caso.getCodigo(), participacion.getAsaltante().getCodigo(),
                caso.getAsalto().getCodigo(), caso.getAsalto().getFecha(), caso.getJuez().getCodigo(),
                caso.isActivo(), caso.getEstado(), participacion.getEstado(),
                participacion.isSentenciado(), condenado, tiempoCarcel);
    }

    public List<CasoFiscaliaDTO> listarCasosFiscalia() {
        Usuario fiscal = accesoJudicialService.obtenerFiscalAutenticado();
        List<CasoFiscaliaDTO> resultado = new ArrayList<>();
        for (CasoJudicial caso : casoJudicialRepository.findByFiscal_Id(fiscal.getId())) {
            resultado.add(convertirCasoFiscalia(caso));
        }
        return resultado;
    }

    public CasoFiscaliaDTO consultarCasoFiscalia(String codigo) {
        return convertirCasoFiscalia(accesoJudicialService.obtenerCasoFiscaliaAutorizado(codigo));
    }

    public List<AsaltanteFiscaliaDTO> listarAsaltantesFiscalia(String codigo) {
        CasoJudicial caso = accesoJudicialService.obtenerCasoFiscaliaAutorizado(codigo);
        accesoJudicialService.exigirLecturaPropiaFiscalia(Entidad.ASALTANTE);
        List<AsaltanteFiscaliaDTO> resultado = new ArrayList<>();
        for (SentenciaAsaltante participacion : sentenciaAsaltanteRepository.findByCasoJudicial_Id(caso.getId())) {
            Asaltante asaltante = participacion.getAsaltante();
            resultado.add(new AsaltanteFiscaliaDTO(asaltante.getCodigo(), asaltante.getNombre(), asaltante.isActivo()));
        }
        return resultado;
    }

    public List<SentenciaAsaltanteDTO> listarSentenciasFiscalia(String codigo) {
        CasoJudicial caso = accesoJudicialService.obtenerCasoFiscaliaAutorizado(codigo);
        accesoJudicialService.exigirLecturaPropiaFiscalia(Entidad.SENTENCIA_ASALTANTE);
        List<SentenciaAsaltanteDTO> resultado = new ArrayList<>();
        for (SentenciaAsaltante participacion : sentenciaAsaltanteRepository.findByCasoJudicial_Id(caso.getId())) {
            SentenciaAsaltanteDTO dto = new SentenciaAsaltanteDTO();
            dto.setCasoCodigo(caso.getCodigo());
            dto.setAsaltanteCodigo(participacion.getAsaltante().getCodigo());
            dto.setEstado(participacion.getEstado());
            dto.setSentenciado(participacion.isSentenciado());
            dto.setCondenado(participacion.isSentenciado() ? participacion.isCondenado() : null);
            dto.setTiempoCarcel(participacion.isSentenciado() ? participacion.getTiempoCarcel() : null);
            resultado.add(dto);
        }
        return resultado;
    }

    private CasoFiscaliaDTO convertirCasoFiscalia(CasoJudicial caso) {
        return new CasoFiscaliaDTO(caso.getCodigo(), caso.getAsalto().getCodigo(), caso.getAsalto().getFecha(),
                caso.getJuez().getCodigo(), caso.isActivo(), caso.getEstado(), caso.isSentenciado());
    }
}
