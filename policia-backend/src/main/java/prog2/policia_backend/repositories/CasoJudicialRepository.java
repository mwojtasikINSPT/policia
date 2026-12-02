package prog2.policia_backend.repositories;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import prog2.policia_backend.models.CasoJudicial;

// Gestiona las consultas de persistencia de los casos judiciales.
public interface CasoJudicialRepository extends JpaRepository<CasoJudicial, Long> {
    boolean existsByAsalto_Id(Long asaltoId);

    boolean existsByJuez_Id(Long juezId);

    Optional<CasoJudicial> findByCodigo(String codigo);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    Optional<CasoJudicial> findConBloqueoByCodigo(String codigo);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    Optional<CasoJudicial> findConBloqueoById(Long id);

    List<CasoJudicial> findByFiscal_Id(Long fiscalId);

    Optional<CasoJudicial> findByCodigoAndFiscal_Id(String codigo, Long fiscalId);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    List<CasoJudicial> findConBloqueoByFiscal_IdOrderById(Long fiscalId);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CasoJudicial c where c.fiscal.id in "
            + "(select u.id from Usuario u where u.rol.id = :rolId) order by c.id")
    List<CasoJudicial> findConBloqueoByFiscal_Rol_IdOrderById(@Param("rolId") Long rolId);

    long countByFiscal_Rol_Id(Long rolId);

    List<CasoJudicial> findBySentencias_Asaltante_Id(Long asaltanteId);

    List<CasoJudicial> findByJuez_Id(Long juezId);
}
