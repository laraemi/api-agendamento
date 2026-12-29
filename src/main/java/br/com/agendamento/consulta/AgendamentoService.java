package br.com.agendamento.consulta;

import br.com.agendamento.comum.NaoEncontradoException;
import br.com.agendamento.horario.Horario;
import br.com.agendamento.horario.HorarioRepository;
import br.com.agendamento.paciente.Paciente;
import br.com.agendamento.paciente.PacienteRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AgendamentoService {

    private final ConsultaRepository consultas;
    private final PacienteRepository pacientes;
    private final HorarioRepository horarios;
    private final Clock relogio;

    AgendamentoService(ConsultaRepository consultas, PacienteRepository pacientes,
                       HorarioRepository horarios, Clock relogio) {
        this.consultas = consultas;
        this.pacientes = pacientes;
        this.horarios = horarios;
        this.relogio = relogio;
    }

    /**
     * Marca a consulta. Não há um "if" perguntando se o horário está livre: entre
     * a pergunta e a gravação, outro pedido poderia ocupá-lo. Quem decide é a
     * restrição "unique" do banco, que aceita só um dos pedidos simultâneos.
     */
    @Transactional
    public Long marcar(Long pacienteId, Long horarioId) {
        Paciente paciente = pacientes.findById(pacienteId)
                .orElseThrow(() -> new NaoEncontradoException("Não há paciente com o id " + pacienteId + "."));
        Horario horario = horarios.findById(horarioId)
                .orElseThrow(() -> new NaoEncontradoException("Não há horário com o id " + horarioId + "."));
        return consultas.save(new Consulta(paciente, horario, LocalDateTime.now(relogio))).getId();
    }

    @Transactional
    public void cancelar(Long id) {
        consultas.comDetalhes(id)
                .orElseThrow(() -> naoEncontrada(id))
                .cancelar(LocalDateTime.now(relogio));
    }

    static NaoEncontradoException naoEncontrada(Long id) {
        return new NaoEncontradoException("Não há consulta com o id " + id + ".");
    }
}
