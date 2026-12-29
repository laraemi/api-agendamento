package br.com.agendamento.consulta;

import br.com.agendamento.comum.RegraVioladaException;
import br.com.agendamento.horario.Horario;
import br.com.agendamento.paciente.Paciente;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.time.LocalDateTime;

@Entity
public class Consulta {

    public enum Situacao { AGENDADA, CANCELADA }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    private Paciente paciente;
    @ManyToOne(fetch = FetchType.LAZY)
    private Horario horario;
    private LocalDateTime criadaEm;
    private LocalDateTime canceladaEm;

    // Estes dois campos sustentam as restrições "unique" do schema.sql.
    private Long horarioAtivo;
    private LocalDateTime inicioAtivo;

    protected Consulta() {
        // exigido pelo JPA
    }

    public Consulta(Paciente paciente, Horario horario, LocalDateTime agora) {
        if (!horario.getInicio().isAfter(agora)) {
            throw new RegraVioladaException("Este horário já passou.");
        }
        this.paciente = paciente;
        this.horario = horario;
        this.criadaEm = agora;
        this.horarioAtivo = horario.getId();
        this.inicioAtivo = horario.getInicio();
    }

    /** Libera o horário e mantém a consulta no histórico. */
    public void cancelar(LocalDateTime agora) {
        if (canceladaEm != null) {
            throw new RegraVioladaException("Esta consulta já foi cancelada.");
        }
        if (!horario.getInicio().isAfter(agora)) {
            throw new RegraVioladaException("Não é possível cancelar uma consulta que já começou.");
        }
        this.canceladaEm = agora;
        this.horarioAtivo = null;
        this.inicioAtivo = null;
    }

    public Long getId() {
        return id;
    }

    public Paciente getPaciente() {
        return paciente;
    }

    public Horario getHorario() {
        return horario;
    }

    public Situacao getSituacao() {
        return canceladaEm == null ? Situacao.AGENDADA : Situacao.CANCELADA;
    }
}
