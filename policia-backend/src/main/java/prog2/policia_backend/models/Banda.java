package prog2.policia_backend.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import prog2.policia_backend.exceptions.EstadoEntidadInvalidoException;
import prog2.policia_backend.exceptions.OperacionNoPermitidaException;
import org.hibernate.annotations.Formula;

//Relacion: Banda 1 - N Asaltante
@Entity
@Getter
@NoArgsConstructor
public class Banda extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Formula("(SELECT COUNT(*) FROM asaltante a WHERE a.banda_id = id AND a.activo = true)")
    private int cantMiembros;

    @OneToMany(mappedBy = "banda")
    private List<Asaltante> asaltantes = new ArrayList<>();

    @Column(unique = true)
    private String codigo;

    private boolean activo = true;

    public List<Asaltante> getAsaltantes() {
        return Collections.unmodifiableList(asaltantes);
    }

    public void asignarCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new OperacionNoPermitidaException("El código de la banda es obligatorio.");
        }
        if (this.codigo != null && !this.codigo.equals(codigo)) {
            throw new OperacionNoPermitidaException("El código definitivo no puede modificarse.");
        }
        this.codigo = codigo;
    }

    public void validarPuedeDarseDeBaja() {
        if (!activo) {
            throw new EstadoEntidadInvalidoException(
                    "BandaYaInactivaException",
                    "La banda ya se encuentra inactiva.");
        }
    }

    public void darDeBaja() {
        validarPuedeDarseDeBaja();
        activo = false;
    }

    public void reactivar() {
        if (activo) {
            throw new EstadoEntidadInvalidoException(
                    "BandaYaActivaException",
                    "La banda ya se encuentra activa.");
        }
        activo = true;
    }
}
