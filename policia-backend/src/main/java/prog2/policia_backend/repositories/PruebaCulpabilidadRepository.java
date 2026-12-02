package prog2.policia_backend.repositories;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import prog2.policia_backend.DTOs.PruebaCulpabilidadDTO;
import prog2.policia_backend.models.PruebaCulpabilidad;

/** Ofrece inserción y lectura de pruebas históricas, sin operaciones de borrado. */
public interface PruebaCulpabilidadRepository extends Repository<PruebaCulpabilidad, Long> {
    PruebaCulpabilidad save(PruebaCulpabilidad prueba);

    Optional<PruebaCulpabilidad> findById(Long id);

    @Query("""
            select new prog2.policia_backend.DTOs.PruebaCulpabilidadDTO(
                p.id, p.descripcion, p.fechaPresentacion, p.fiscal.codigo, p.casoJudicial.codigo)
            from PruebaCulpabilidad p where p.casoJudicial.id = :casoId
            order by p.fechaPresentacion asc, p.id asc
            """)
    List<PruebaCulpabilidadDTO> consultarPorCaso(@Param("casoId") Long casoId);
}
