package prog2.policia_backend.models;

import prog2.policia_backend.exceptions.ConflictoNegocioException;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.AccessLevel;
import prog2.policia_backend.enums.EstadoParticipacionJudicial;
import prog2.policia_backend.exceptions.DatosCondenaInvalidosException;
import prog2.policia_backend.exceptions.OperacionNoPermitidaException;

//Clase para registrar el resultado individual de un asaltante dentro de un caso
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = {
        @UniqueConstraint(columnNames = { "caso_judicial_id", "asaltante_id" })
})
public class SentenciaAsaltante extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "caso_judicial_id", nullable = false)
    private CasoJudicial casoJudicial;

    @ManyToOne(optional = false)
    @JoinColumn(name = "asaltante_id", nullable = false)
    private Asaltante asaltante;

    private boolean sentenciado;
    private boolean condenado;
    private int tiempoCarcel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoParticipacionJudicial estado = EstadoParticipacionJudicial.PENDIENTE;

    public SentenciaAsaltante(CasoJudicial casoJudicial, Asaltante asaltante) {
        if (casoJudicial == null || asaltante == null) {
            throw new OperacionNoPermitidaException(
                    "El caso judicial y el asaltante son obligatorios");
        }
        this.casoJudicial = casoJudicial;
        this.asaltante = asaltante;
    }

    public void registrarSentencia(boolean condenado, int tiempoCarcel) {
        validarDatosCondena(condenado, tiempoCarcel);

        if (sentenciado) {
            throw new ConflictoNegocioException("CasoSentenciadoException", "El caso judicial ya se encuentra sentenciado y fue cerrado. Modifique estado para cambiar sentencia");
        }

        if (estado == EstadoParticipacionJudicial.EXTINGUIDO_POR_FALLECIMIENTO) {
            throw new OperacionNoPermitidaException(
                    "No se puede sentenciar una participación extinguida por fallecimiento");
        }

        this.condenado = condenado;
        this.tiempoCarcel = tiempoCarcel;
        this.sentenciado = true;
        this.estado = EstadoParticipacionJudicial.SENTENCIADO;
    }

    public void extinguirPorFallecimiento() {
        if (estado == EstadoParticipacionJudicial.PENDIENTE) {
            this.estado = EstadoParticipacionJudicial.EXTINGUIDO_POR_FALLECIMIENTO;
        }
    }

    public void modificarSentencia(boolean condenado, int tiempoCarcel) {
        validarDatosCondena(condenado, tiempoCarcel);
        if (!sentenciado) {
            throw new OperacionNoPermitidaException("El asaltante todavía no tiene una sentencia registrada");
        }
        this.condenado = condenado;
        this.tiempoCarcel = tiempoCarcel;
    }

    private void validarDatosCondena(boolean condenado, int tiempoCarcel) {
        if (tiempoCarcel < 0) {
            throw new DatosCondenaInvalidosException();
        }
        if (condenado && tiempoCarcel == 0) {
            throw new DatosCondenaInvalidosException(
                    "CasoCondenadoSinCarcelException",
                    "Un caso condenado debe tener un tiempo de cárcel válido");
        }
        if (!condenado && tiempoCarcel != 0) {
            throw new DatosCondenaInvalidosException(
                    "CasoSinCondenaConCarcelException",
                    "Un caso sin condena no puede tener tiempo de cárcel");
        }
    }
}
