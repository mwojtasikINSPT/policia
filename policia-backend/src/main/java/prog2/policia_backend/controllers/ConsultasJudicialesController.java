package prog2.policia_backend.controllers;

import java.util.List;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import prog2.policia_backend.DTOs.AsaltanteFiscaliaDTO;
import prog2.policia_backend.DTOs.CasoDefensaDTO;
import prog2.policia_backend.DTOs.CasoFiscaliaDTO;
import prog2.policia_backend.DTOs.DefendidoDTO;
import prog2.policia_backend.DTOs.SentenciaAsaltanteDTO;
import prog2.policia_backend.services.ConsultasJudicialesService;

/** Expone las consultas propias de Defensa y Fiscalía y delega su autorización al servicio. */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ConsultasJudicialesController {
    private final ConsultasJudicialesService consultasJudicialesService;

    @GetMapping("/defensa/defendidos")
    public List<DefendidoDTO> listarDefendidos() {
        return consultasJudicialesService.listarDefendidos();
    }

    @GetMapping("/defensa/defendidos/{codigo}")
    public DefendidoDTO consultarDefendido(@PathVariable String codigo) {
        return consultasJudicialesService.consultarDefendido(codigo);
    }

    @GetMapping("/defensa/defendidos/{codigo}/casos-judiciales")
    public List<CasoDefensaDTO> listarCasosDefensa(@PathVariable String codigo) {
        return consultasJudicialesService.listarCasosDefensa(codigo);
    }

    @GetMapping("/defensa/defendidos/{codigo}/casos-judiciales/{casoCodigo}")
    public CasoDefensaDTO consultarCasoDefensa(@PathVariable String codigo, @PathVariable String casoCodigo) {
        return consultasJudicialesService.consultarCasoDefensa(codigo, casoCodigo);
    }

    @GetMapping("/fiscalia/casos")
    public List<CasoFiscaliaDTO> listarCasosFiscalia() {
        return consultasJudicialesService.listarCasosFiscalia();
    }

    @GetMapping("/fiscalia/casos/{codigo}")
    public CasoFiscaliaDTO consultarCasoFiscalia(@PathVariable String codigo) {
        return consultasJudicialesService.consultarCasoFiscalia(codigo);
    }

    @GetMapping("/fiscalia/casos/{codigo}/asaltantes")
    public List<AsaltanteFiscaliaDTO> listarAsaltantesFiscalia(@PathVariable String codigo) {
        return consultasJudicialesService.listarAsaltantesFiscalia(codigo);
    }

    @GetMapping("/fiscalia/casos/{codigo}/sentencias")
    public List<SentenciaAsaltanteDTO> listarSentenciasFiscalia(@PathVariable String codigo) {
        return consultasJudicialesService.listarSentenciasFiscalia(codigo);
    }
}
