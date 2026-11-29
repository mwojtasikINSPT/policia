package prog2.policia_backend.repositories;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import jakarta.persistence.LockModeType;

import prog2.policia_backend.enums.Habilitacion;
import prog2.policia_backend.models.Rol;


@Repository
public interface RolRepository extends JpaRepository<Rol, Long> {

    Optional<Rol> findByNombre(String nombre);

    boolean existsByNombre(String nombre);

    Optional<Rol> findByCodigo(String codigo);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Rol> findConBloqueoByCodigo(String codigo);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Rol r join r.usuarios u join r.habilitaciones h " +
            "where u.codigo = :codigo and u.activo = true and r.activo = true and h = :habilitacion")
    Optional<Rol> findConBloqueoParaHabilitacionByUsuarioCodigo(
            @Param("codigo") String codigo,
            @Param("habilitacion") Habilitacion habilitacion);

    boolean existsByCodigo(String codigo);
    
    List<Rol> findByActivo(Boolean activo);
}
