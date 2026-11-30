package prog2.policia_backend.services;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import prog2.policia_backend.models.Asaltante;
import prog2.policia_backend.repositories.AsaltanteRepository;

//centraliza la desvinculación de defendidos
@Service
@RequiredArgsConstructor
public class DesvinculacionDefensaService {

    private final AsaltanteRepository asaltanteRepository;

    @Transactional
    public int desvincularPorAbogado(Long abogadoId) {
        return desvincular(
                asaltanteRepository.findByAbogadoDefensor_Id(abogadoId));
    }

    @Transactional
    public int desvincularPorRol(Long rolId) {
        return desvincular(
                asaltanteRepository.findByAbogadoDefensor_Rol_Id(rolId));
    }

    @Transactional(readOnly = true)
    public long contarDefendidosPorRol(Long rolId) {
        return asaltanteRepository.countByAbogadoDefensor_Rol_Id(rolId);
    }

    private int desvincular(List<Asaltante> defendidos) {
        for (Asaltante defendido : defendidos) {
            defendido.desvincularAbogadoDefensor();
        }

        asaltanteRepository.saveAll(defendidos);
        return defendidos.size();
    }
}