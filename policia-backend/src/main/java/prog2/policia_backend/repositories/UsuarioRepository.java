package prog2.policia_backend.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import prog2.policia_backend.enums.Habilitacion;
import prog2.policia_backend.models.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    // Carga el rol y sus permisos durante la autenticación.
    @EntityGraph(attributePaths = {"rol", "rol.permisosPorEntidad"})
    Optional<Usuario> findByCodigo(String codigo);

    boolean existsByCodigo(String codigo);

    @Query("select distinct u from Usuario u join u.rol.habilitaciones h " +
            "where u.activo = true and u.rol.activo = true and h = :habilitacion")
    List<Usuario> findDisponiblesPorHabilitacion(@Param("habilitacion") Habilitacion habilitacion);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    Optional<Usuario> findConBloqueoByCodigo(String codigo);

    List<Usuario> findByActivo(Boolean activo);
    boolean existsByRol_IdAndActivoTrue(Long rolId);
    boolean existsByRol_Id(Long rolId);
}
