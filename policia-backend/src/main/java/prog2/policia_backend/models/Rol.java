package prog2.policia_backend.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import lombok.Getter;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import prog2.policia_backend.validations.OnCreate;
import prog2.policia_backend.enums.Entidad;
import prog2.policia_backend.enums.Permiso;
import prog2.policia_backend.exceptions.OperacionNoPermitidaException;
import prog2.policia_backend.exceptions.EstadoEntidadInvalidoException;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Rol extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String codigo;

    @Column(unique = true, nullable = false)
    @NotBlank(groups = OnCreate.class)
    private String nombre;

    @Column(nullable = false, unique = true)
    @NotBlank(groups = OnCreate.class)
    private String prefijo;

    private String descripcion;

    private Boolean activo = true;

    @Column(nullable = false)
    private boolean habilitadoParaDefensa;

    @Column(nullable = false)
    private boolean habilitadoParaVigilancia;

    @OneToMany(mappedBy = "rol")
    private List<Usuario> usuarios = new ArrayList<>();

    @OneToMany(mappedBy = "rol", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<RolPermisoEntidad> permisosPorEntidad = new HashSet<>();

    public Rol(
            String nombre,
            String prefijo,
            String descripcion,
            boolean habilitadoParaDefensa,
            boolean habilitadoParaVigilancia) {
        cambiarNombre(nombre);
        cambiarPrefijo(prefijo);
        cambiarDescripcion(descripcion);
        actualizarHabilitacionDefensa(habilitadoParaDefensa);
        actualizarHabilitacionVigilancia(habilitadoParaVigilancia);
    }

    public void asignarCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new OperacionNoPermitidaException("El código del rol es obligatorio.");
        }
        if (this.codigo != null && !this.codigo.equals(codigo)) {
            throw new OperacionNoPermitidaException("El código definitivo no puede modificarse.");
        }
        this.codigo = codigo;
    }

    public void cambiarNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new OperacionNoPermitidaException("El nombre del rol es obligatorio");
        }
        this.nombre = nombre;
    }

    public void cambiarPrefijo(String prefijo) {
        if (prefijo == null || prefijo.isBlank()) {
            throw new OperacionNoPermitidaException("El prefijo del rol es obligatorio");
        }
        this.prefijo = prefijo;
    }

    public void cambiarDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public void actualizarHabilitacionDefensa(boolean habilitado) {
        this.habilitadoParaDefensa = habilitado;
    }

    public void actualizarHabilitacionVigilancia(boolean habilitado) {
        this.habilitadoParaVigilancia = habilitado;
    }

    public void validarPuedeDarseDeBaja() {
        if (!activo) {
            throw new EstadoEntidadInvalidoException(
                    "RolYaInactivoException",
                    "El rol ya se encuentra inactivo");
        }
    }

    public void darDeBaja() {
        validarPuedeDarseDeBaja();
        this.activo = false;
    }

    public void reactivar() {
        if (activo) {
            throw new EstadoEntidadInvalidoException(
                    "RolYaActivoException",
                    "El rol ya se encuentra activo");
        }
        this.activo = true;
    }

    public List<Usuario> getUsuarios() {
        return Collections.unmodifiableList(usuarios);
    }

    public Set<RolPermisoEntidad> getPermisosPorEntidad() {
        return Collections.unmodifiableSet(permisosPorEntidad);
    }

    public void actualizarPermisos(Collection<RolPermisoEntidad> nuevosPermisos) {
        if (nuevosPermisos == null || nuevosPermisos.isEmpty()) {
            throw new OperacionNoPermitidaException("El rol debe tener al menos un permiso");
        }
        Set<String> combinaciones = new HashSet<>();
        for (RolPermisoEntidad relacion : nuevosPermisos) {
            if (relacion == null || relacion.getPermiso() == null || relacion.getEntidad() == null) {
                throw new OperacionNoPermitidaException("El permiso y la entidad son obligatorios");
            }
            if (!combinaciones.add(clavePermiso(relacion))) {
                throw new OperacionNoPermitidaException("No se permiten permisos duplicados sobre una entidad");
            }
        }
        exigirLectura(combinaciones, Entidad.USUARIO, Entidad.ROL);
        exigirLectura(combinaciones, Entidad.ASALTO, Entidad.ASALTANTE);
        exigirLectura(combinaciones, Entidad.ASALTO, Entidad.SUCURSAL);
        exigirLectura(combinaciones, Entidad.CASO_JUDICIAL, Entidad.ASALTO);
        exigirLectura(combinaciones, Entidad.CASO_JUDICIAL, Entidad.JUEZ);
        exigirLectura(combinaciones, Entidad.SUCURSAL, Entidad.ENTIDAD_BANCARIA);
        exigirLectura(combinaciones, Entidad.BANDA, Entidad.BANDA);

        Iterator<RolPermisoEntidad> iterator = permisosPorEntidad.iterator();
        while (iterator.hasNext()) {
            if (!combinaciones.contains(clavePermiso(iterator.next()))) {
                iterator.remove();
            }
        }
        for (RolPermisoEntidad nueva : nuevosPermisos) {
            boolean existe = false;
            for (RolPermisoEntidad actual : permisosPorEntidad) {
                if (actual.getPermiso() == nueva.getPermiso() && actual.getEntidad() == nueva.getEntidad()) {
                    existe = true;
                    break;
                }
            }
            if (!existe) {
                permisosPorEntidad.add(new RolPermisoEntidad(this, nueva.getPermiso(), nueva.getEntidad()));
            }
        }
    }

    private String clavePermiso(RolPermisoEntidad relacion) {
        return relacion.getPermiso().name() + ":" + relacion.getEntidad().name();
    }

    private void exigirLectura(Set<String> combinaciones, Entidad entidadEscritura, Entidad entidadLectura) {
        String escritura = Permiso.ESCRITURA.name() + ":" + entidadEscritura.name();
        String lectura = Permiso.LECTURA.name() + ":" + entidadLectura.name();
        if (combinaciones.contains(escritura) && !combinaciones.contains(lectura)) {
            throw new OperacionNoPermitidaException("La escritura de " + entidadEscritura + " requiere lectura de " + entidadLectura + ".");
        }
    }

}
