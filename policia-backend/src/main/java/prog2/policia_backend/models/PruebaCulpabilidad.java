package prog2.policia_backend.models;

import java.time.LocalDateTime;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;
import prog2.policia_backend.exceptions.OperacionNoPermitidaException;

/** Prueba de texto inmutable que conserva al fiscal autor y el caso original. */
@Entity
@Immutable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(indexes = @Index(name = "idx_prueba_culpabilidad_caso", columnList = "caso_judicial_id"))
public class PruebaCulpabilidad extends EntidadAuditable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 4000, updatable = false)
    private String descripcion;

    @Column(nullable = false, updatable = false)
    private LocalDateTime fechaPresentacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fiscal_id", nullable = false, updatable = false)
    private Usuario fiscal;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "caso_judicial_id", nullable = false, updatable = false)
    private CasoJudicial casoJudicial;

    public PruebaCulpabilidad(String descripcion, Usuario fiscal, CasoJudicial casoJudicial) {
        if (descripcion == null || descripcion.isBlank()) {
            throw new OperacionNoPermitidaException("La descripción es obligatoria.");
        }
        if (descripcion.length() > 4000) {
            throw new OperacionNoPermitidaException("La descripción no puede superar los 4000 caracteres.");
        }
        if (fiscal == null || casoJudicial == null) {
            throw new OperacionNoPermitidaException("El fiscal y el caso judicial son obligatorios.");
        }
        this.descripcion = descripcion.trim();
        this.fechaPresentacion = LocalDateTime.now();
        this.fiscal = fiscal;
        this.casoJudicial = casoJudicial;
    }
}
