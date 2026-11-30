package prog2.policia_backend.repositories;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import prog2.policia_backend.models.Asaltante;

public interface AsaltanteRepository extends JpaRepository<Asaltante, Long> {// proporciona automáticamente save(),
                                                                             // findById(), findAll(), deleteById(),
                                                                             // existsById().

    List<Asaltante> findByActivo(boolean activo);

    // Consulta restringida de lectura; no utiliza el bloqueo de la baja de
    // usuarios.
    List<Asaltante> findByAbogadoDefensor_Codigo(String codigo);

    //cantidad de defendidos asociados a los usuarios de ese rol
    long countByAbogadoDefensor_Rol_Id(Long rolId);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    List<Asaltante> findByAbogadoDefensor_Id(Long abogadoId);

    //recupera todos los defendidos cuyos abogados pertenecen al rol que está siendo modificado
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    List<Asaltante> findByAbogadoDefensor_Rol_Id(Long rolId);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    Optional<Asaltante> findConBloqueoByCodigo(String codigo);

    // Comprueba si la banda tiene al menos un asaltante activo
    boolean existsByBanda_IdAndActivoTrue(Long bandaId);

    Optional<Asaltante> findByCodigo(String codigo);

    List<Asaltante> findByBanda_IdAndActivoTrue(Long bandaId);
}
