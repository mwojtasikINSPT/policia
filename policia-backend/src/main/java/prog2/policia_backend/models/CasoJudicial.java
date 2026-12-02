package prog2.policia_backend.models;

import prog2.policia_backend.exceptions.ConflictoNegocioException;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Collections;
import lombok.Getter;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicUpdate;
import prog2.policia_backend.enums.EstadoCasoJudicial;
import prog2.policia_backend.enums.EstadoParticipacionJudicial;
import prog2.policia_backend.enums.Habilitacion;
import prog2.policia_backend.exceptions.OperacionNoPermitidaException;

// Relaciona el caso con su asalto, juez, participaciones y fiscal opcional.
@Entity
@DynamicUpdate
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = {
    @UniqueConstraint(columnNames = {"asalto_id"})})
public class CasoJudicial extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private boolean activo = true;

    @Column(unique = true)
    private String codigo;
    private boolean sentenciado;

    @OneToOne(optional = false)
    @JoinColumn(name = "asalto_id", nullable = false, unique = true)
    private Asalto asalto;

    @ManyToOne(optional = false)
    @JoinColumn(name = "juez_id", nullable = false)
    private Juez juez;

    //nuevo atributo para fiscal, puede ser null si no hay fiscal asignado
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fiscal_id")
    private Usuario fiscal;

    @OneToMany(mappedBy = "casoJudicial")
    private List<SentenciaAsaltante> sentencias = new ArrayList<>();

    private String motivoReapertura;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoCasoJudicial estado = EstadoCasoJudicial.EN_TRAMITE;

    public CasoJudicial(String codigo, Asalto asalto, Juez juez) {
        if (asalto == null || juez == null) {
            throw new OperacionNoPermitidaException("El asalto y el juez del caso judicial son obligatorios.");
        }
        this.codigo = codigo;
        this.asalto = asalto;
        this.juez = juez;
    }

    public void cambiarJuez(Juez nuevoJuez) {
        if (nuevoJuez == null) {
            throw new OperacionNoPermitidaException("El juez del caso judicial es obligatorio.");
        }
        this.juez = nuevoJuez;
    }

    //nuevo método para asignar fiscal, valida que el fiscal y su rol estén activos y habilitados para fiscalía
    public void asignarFiscal(Usuario fiscal) {
        validarActivo();
        if (fiscal == null) {
            throw new OperacionNoPermitidaException("El fiscal es obligatorio para asignarlo.");
        }
        if (!fiscal.isActivo() || fiscal.getRol() == null
                || !Boolean.TRUE.equals(fiscal.getRol().getActivo())
                || !fiscal.getRol().tieneHabilitacion(Habilitacion.FISCALIA)) {
            throw new ConflictoNegocioException("FiscalNoHabilitadoException",
                    "El fiscal y su rol deben estar activos y habilitados para fiscalía.");
        }
        this.fiscal = fiscal;
    }

    public void desvincularFiscal() {
        this.fiscal = null;
    }

    public void validarActivo() {
        if (!activo || estado == EstadoCasoJudicial.CERRADO) {
            throw new OperacionNoPermitidaException("El caso judicial está inactivo");
        }
    }

    public void validarPuedeAgregarParticipantes() {
        if (!activo || estado == EstadoCasoJudicial.CERRADO) {
            throw new OperacionNoPermitidaException(
                    "No se pueden agregar asaltantes a un caso judicial cerrado");
        }
    }

    public List<SentenciaAsaltante> getSentencias() {
        return Collections.unmodifiableList(sentencias);
    }

    public void actualizarEstadoSentenciado(boolean sentenciado) {
        this.sentenciado = sentenciado;
    }

    public void actualizarEstadoPorParticipaciones(List<SentenciaAsaltante> participaciones) {
        if (participaciones == null || participaciones.isEmpty()) {
            return;
        }
        boolean todasResueltas = true;
        boolean todasSentenciadas = true;
        for (SentenciaAsaltante participacion : participaciones) {
            if (participacion.getEstado() == EstadoParticipacionJudicial.PENDIENTE) {
                todasResueltas = false;
            }
            if (!participacion.isSentenciado()) {
                todasSentenciadas = false;
            }
        }
        this.sentenciado = todasSentenciadas;
        cerrarAutomaticamente(todasResueltas);
    }

    public void asignarCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new OperacionNoPermitidaException("El código del caso judicial es obligatorio.");
        }
        if (this.codigo != null && !this.codigo.equals(codigo)) {
            throw new OperacionNoPermitidaException("El código definitivo no puede modificarse.");
        }
        this.codigo = codigo;
    }

    public void reabrirPorApelacion(String motivo) {
        if (estado != EstadoCasoJudicial.CERRADO) {
            throw new OperacionNoPermitidaException("Solo se pueden reabrir casos cerrados");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new OperacionNoPermitidaException("Debe indicar el motivo de la apelación");
        }
        this.activo = true;
        this.estado = EstadoCasoJudicial.REABIERTO_POR_APELACION;
        this.motivoReapertura = motivo;
    }

    public void cerrarAutomaticamente(boolean todasParticipacionesResueltas) {
        if (todasParticipacionesResueltas && estado == EstadoCasoJudicial.EN_TRAMITE) {
            this.activo = false;
            this.estado = EstadoCasoJudicial.CERRADO;
        }
    }

    public void cerrarManualmente() {
        if (estado != EstadoCasoJudicial.REABIERTO_POR_APELACION) {
            throw new OperacionNoPermitidaException(
                    "Solo se puede cerrar manualmente un caso reabierto por apelación");
        }
        this.activo = false;
        this.estado = EstadoCasoJudicial.CERRADO;
    }
}
