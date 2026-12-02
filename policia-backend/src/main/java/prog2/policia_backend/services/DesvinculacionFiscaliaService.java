package prog2.policia_backend.services;

import prog2.policia_backend.exceptions.ConflictoNegocioException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import prog2.policia_backend.models.CasoJudicial;
import prog2.policia_backend.repositories.CasoJudicialRepository;

/** Centraliza la desvinculación confirmada de casos y conserva todas sus pruebas. */
@Service
@RequiredArgsConstructor
public class DesvinculacionFiscaliaService {
    private final CasoJudicialRepository casoJudicialRepository;

    @Transactional
    public int desvincularPorFiscal(Long fiscalId, boolean confirmado) {
        return desvincular(casoJudicialRepository.findConBloqueoByFiscal_IdOrderById(fiscalId), confirmado);
    }

    @Transactional
    public int desvincularPorRol(Long rolId, boolean confirmado) {
        return desvincular(casoJudicialRepository.findConBloqueoByFiscal_Rol_IdOrderById(rolId), confirmado);
    }

    @Transactional(readOnly = true)
    public long contarCasosPorRol(Long rolId) {
        return casoJudicialRepository.countByFiscal_Rol_Id(rolId);
    }

    private int desvincular(List<CasoJudicial> casos, boolean confirmado) {
        if (!casos.isEmpty() && !confirmado) {
            throw new ConflictoNegocioException("CONFIRMACION_FISCALIA_REQUERIDA",
                    "La operación dejará sin fiscal a " + casos.size()
                    + " casos. Confirme con confirmarDesvinculacionFiscalia=true. Las pruebas y su autoría se conservarán.");
        }
        for (CasoJudicial caso : casos) {
            caso.desvincularFiscal();
        }
        casoJudicialRepository.saveAll(casos);
        return casos.size();
    }
}
