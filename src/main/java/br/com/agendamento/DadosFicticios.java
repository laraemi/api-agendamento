package br.com.agendamento;

import br.com.agendamento.consulta.AgendamentoService;
import br.com.agendamento.horario.Horario;
import br.com.agendamento.horario.HorarioRepository;
import br.com.agendamento.paciente.Paciente;
import br.com.agendamento.paciente.PacienteRepository;
import br.com.agendamento.profissional.Profissional;
import br.com.agendamento.profissional.ProfissionalRepository;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.stereotype.Component;

/** Preenche a agenda dos próximos cinco dias úteis com pessoas inventadas. */
@Component
@ConditionalOnBooleanProperty("app.dados-ficticios")
class DadosFicticios implements ApplicationRunner {

    private final PacienteRepository pacientes;
    private final ProfissionalRepository profissionais;
    private final HorarioRepository horarios;
    private final AgendamentoService agendamento;
    private final Clock relogio;

    DadosFicticios(PacienteRepository pacientes, ProfissionalRepository profissionais,
                   HorarioRepository horarios, AgendamentoService agendamento, Clock relogio) {
        this.pacientes = pacientes;
        this.profissionais = profissionais;
        this.horarios = horarios;
        this.agendamento = agendamento;
        this.relogio = relogio;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<Paciente> pessoas = pacientes.saveAll(List.of(
                new Paciente("Beatriz Nogueira", "beatriz@example.com"),
                new Paciente("Caio Mendonça", "caio@example.com"),
                new Paciente("Helena Prado", "helena@example.com"),
                new Paciente("Otávio Lins", "otavio@example.com")));
        List<Profissional> equipe = profissionais.saveAll(List.of(
                new Profissional("Dra. Marina Falcão", "Clínica geral"),
                new Profissional("Dr. Renato Queiroz", "Dermatologia")));

        for (LocalDate dia : proximosDiasUteis(5)) {
            List<Horario> doDia = new ArrayList<>();
            for (LocalTime hora = LocalTime.of(9, 0); hora.isBefore(LocalTime.NOON); hora = hora.plusMinutes(30)) {
                for (Profissional profissional : equipe) {
                    doDia.add(new Horario(profissional, dia.atTime(hora)));
                }
            }
            horarios.saveAll(doDia);
            agendamento.marcar(pessoas.get(0).getId(), doDia.get(0).getId());
            agendamento.marcar(pessoas.get(1).getId(), doDia.get(5).getId());
            agendamento.marcar(pessoas.get(2).getId(), doDia.get(6).getId());
        }
    }

    private List<LocalDate> proximosDiasUteis(int quantidade) {
        return LocalDate.now(relogio).plusDays(1).datesUntil(LocalDate.MAX)
                .filter(dia -> dia.getDayOfWeek() != DayOfWeek.SATURDAY && dia.getDayOfWeek() != DayOfWeek.SUNDAY)
                .limit(quantidade)
                .toList();
    }
}
