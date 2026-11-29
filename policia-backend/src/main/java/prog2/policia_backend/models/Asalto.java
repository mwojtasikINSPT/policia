package prog2.policia_backend.models;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Collections;
import java.util.Iterator;
import prog2.policia_backend.exceptions.RecursoDuplicadoException;
import prog2.policia_backend.exceptions.RecursoConDependenciasException;
import prog2.policia_backend.exceptions.FechaInvalidaException;
import prog2.policia_backend.exceptions.OperacionNoPermitidaException;
import prog2.policia_backend.exceptions.EstadoEntidadInvalidoException;
import lombok.Getter;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

// Un Asalto puede tener varios Asaltantes y tiene una Sucursal
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Asalto extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDate fecha;

    private String codigo;

    @ManyToMany
    @JoinTable(
            name = "asalto_asaltante",
            joinColumns = @JoinColumn(name = "asalto_id"),
            inverseJoinColumns = @JoinColumn(name = "asaltante_id")
    )
    private List<Asaltante> asaltantes = new ArrayList<>();

    @ManyToOne
    private Sucursal sucursal;

    @OneToOne(mappedBy = "asalto")
    private CasoJudicial casoJudicial;

    public Asalto(LocalDate fecha, Sucursal sucursal, List<Asaltante> asaltantes) {
        if (asaltantes == null) {
            throw new OperacionNoPermitidaException("La lista de asaltantes es obligatoria.");
        }
        cambiarFecha(fecha);
        cambiarSucursal(sucursal);
        for (Asaltante asaltante : asaltantes) {
            agregarAsaltante(asaltante);
        }
    }

    public List<Asaltante> getAsaltantes() {
        return Collections.unmodifiableList(asaltantes);
    }

    public void asignarCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new OperacionNoPermitidaException("El código del asalto es obligatorio.");
        }
        if (this.codigo != null && !this.codigo.equals(codigo)) {
            throw new OperacionNoPermitidaException("El código definitivo no puede modificarse.");
        }
        this.codigo = codigo;
    }

    private void cambiarFecha(LocalDate fecha) {
        if (fecha == null) {
            throw new OperacionNoPermitidaException("La fecha del asalto es obligatoria.");
        }
        if (fecha.isAfter(LocalDate.now())) {
            throw new FechaInvalidaException(
                    "FechaFuturaException",
                    "La fecha a guardar no puede ser futura.");
        }
        this.fecha = fecha;
    }

    public void cambiarSucursal(Sucursal sucursal) {
        if (sucursal == null) {
            throw new OperacionNoPermitidaException("La sucursal del asalto es obligatoria.");
        }
        if (casoJudicial != null) {
            throw new OperacionNoPermitidaException("No se puede cambiar la sucursal de un asalto con caso judicial.");
        }
        this.sucursal = sucursal;
    }

    public void agregarAsaltante(Asaltante asaltante) {
        if (asaltante == null) {
            throw new OperacionNoPermitidaException("El asaltante es obligatorio.");
        }
        for (Asaltante existente : asaltantes) {
            if (esMismoAsaltante(existente, asaltante)) {
                throw new RecursoDuplicadoException(
                        "AsaltanteDuplicadoException",
                        "No se puede agregar un asaltante duplicado al mismo asalto.");
            }
        }
        if (!asaltante.isActivo()) {
            throw new EstadoEntidadInvalidoException(
                    "PersonaInactivaException",
                    "No se puede modificar, la persona está dada de baja");
        }
        this.asaltantes.add(asaltante);
    }

    public void quitarAsaltante(Asaltante asaltante) {
        if (casoJudicial != null) {
            throw new RecursoConDependenciasException(
                    "AsaltanteConCasoJudicialException",
                    "No se puede eliminar al asaltante, tiene Caso Judicial iniciado. Gestionar antes de eliminar");
        }
        Iterator<Asaltante> iterator = asaltantes.iterator();
        while (iterator.hasNext()) {
            if (esMismoAsaltante(iterator.next(), asaltante)) {
                iterator.remove();
                return;
            }
        }
    }

    private boolean esMismoAsaltante(Asaltante primero, Asaltante segundo) {
        return primero == segundo || (segundo != null && primero.getId() != null
                && primero.getId().equals(segundo.getId()));
    }
}
