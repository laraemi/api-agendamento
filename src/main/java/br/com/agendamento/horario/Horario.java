package br.com.agendamento.horario;

import br.com.agendamento.profissional.Profissional;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.time.LocalDateTime;

/** Um espaço de 30 minutos na agenda de um profissional. */
@Entity
public class Horario {

    public static final int DURACAO_EM_MINUTOS = 30;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    private Profissional profissional;
    private LocalDateTime inicio;

    protected Horario() {
        // exigido pelo JPA
    }

    public Horario(Profissional profissional, LocalDateTime inicio) {
        this.profissional = profissional;
        this.inicio = inicio;
    }

    public static boolean inicioValido(LocalDateTime inicio) {
        return inicio.getMinute() % DURACAO_EM_MINUTOS == 0 && inicio.getSecond() == 0 && inicio.getNano() == 0;
    }

    public Long getId() {
        return id;
    }

    public Profissional getProfissional() {
        return profissional;
    }

    public LocalDateTime getInicio() {
        return inicio;
    }

    public LocalDateTime getFim() {
        return inicio.plusMinutes(DURACAO_EM_MINUTOS);
    }
}
