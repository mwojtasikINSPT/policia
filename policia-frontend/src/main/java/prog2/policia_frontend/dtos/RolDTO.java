
package prog2.policia_frontend.dtos;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.HashSet;
import java.util.Set;

/*
 * Representa en el frontend la información
 * de un rol recibido desde el backend.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class RolDTO {

    private Long id;
    private String codigo;
    private String nombre;
    private String prefijo;
    private String descripcion;
    private String habilitacion;
    private Set<RolPermisoEntidadDTO> permisosPorEntidad = new HashSet<>();
    private Boolean activo;
    private boolean confirmarDesvinculacionFiscalia;

    public boolean isConfirmarDesvinculacionFiscalia() { return confirmarDesvinculacionFiscalia; }
    public void setConfirmarDesvinculacionFiscalia(boolean confirmar) { this.confirmarDesvinculacionFiscalia = confirmar; }

    public RolDTO() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getPrefijo() {
        return prefijo;
    }

    public void setPrefijo(String prefijo) {
        this.prefijo = prefijo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getHabilitacion() {
        return habilitacion;
    }

    public void setHabilitacion(String habilitacion) {
        this.habilitacion = habilitacion;
    }

    public Set<RolPermisoEntidadDTO> getPermisosPorEntidad() {
        return permisosPorEntidad;
    }

    public void setPermisosPorEntidad(Set<RolPermisoEntidadDTO> permisosPorEntidad) {
        this.permisosPorEntidad = permisosPorEntidad;
    }

    public Boolean getActivo() {
        return activo;
    }

    public void setActivo(Boolean activo) {
        this.activo = activo;
    }

    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaModificacion;
    private String creadoPor;
    private String modificadoPor;
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(LocalDateTime value) { this.fechaCreacion = value; }
    public LocalDateTime getFechaModificacion() { return fechaModificacion; }
    public void setFechaModificacion(LocalDateTime value) { this.fechaModificacion = value; }
    public String getCreadoPor() { return creadoPor; }
    public void setCreadoPor(String value) { this.creadoPor = value; }
    public String getModificadoPor() { return modificadoPor; }
    public void setModificadoPor(String value) { this.modificadoPor = value; }
}
