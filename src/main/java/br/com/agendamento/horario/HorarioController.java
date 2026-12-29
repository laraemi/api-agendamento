package br.com.agendamento.horario;

import br.com.agendamento.comum.NaoEncontradoException;
import br.com.agendamento.comum.RegraVioladaException;
import br.com.agendamento.consulta.ConsultaRepository;
import br.com.agendamento.profissional.Profissional;
import br.com.agendamento.profissional.ProfissionalRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/horarios")
class HorarioController {

    record NovoHorario(
            @NotNull(message = "Informe o profissional.")
            Long profissionalId,
            @NotNull(message = "Informe o início, como 2027-03-01T09:30.")
            LocalDateTime inicio) {

        @AssertTrue(message = "O horário deve começar em ponto ou na meia hora.")
        boolean isInicioRedondo() {
            return inicio == null || Horario.inicioValido(inicio);
        }
    }

    record HorarioResposta(Long id, Long profissionalId, String profissional,
                           LocalDateTime inicio, LocalDateTime fim, boolean livre) {
        HorarioResposta(Horario horario, boolean livre) {
            this(horario.getId(), horario.getProfissional().getId(), horario.getProfissional().getNome(),
                    horario.getInicio(), horario.getFim(), livre);
        }
    }

    private final HorarioRepository horarios;
    private final ProfissionalRepository profissionais;
    private final ConsultaRepository consultas;
    private final Clock relogio;

    HorarioController(HorarioRepository horarios, ProfissionalRepository profissionais,
                      ConsultaRepository consultas, Clock relogio) {
        this.horarios = horarios;
        this.profissionais = profissionais;
        this.consultas = consultas;
        this.relogio = relogio;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    HorarioResposta abrir(@Valid @RequestBody NovoHorario novo) {
        Profissional profissional = profissionais.findById(novo.profissionalId())
                .orElseThrow(() -> new NaoEncontradoException(
                        "Não há profissional com o id " + novo.profissionalId() + "."));
        if (!novo.inicio().isAfter(LocalDateTime.now(relogio))) {
            throw new RegraVioladaException("Só é possível abrir horários no futuro.");
        }
        return new HorarioResposta(horarios.save(new Horario(profissional, novo.inicio())), true);
    }

    @GetMapping
    List<HorarioResposta> listar(@RequestParam LocalDate data,
                                 @RequestParam(defaultValue = "false") boolean apenasLivres) {
        LocalDateTime de = data.atStartOfDay();
        LocalDateTime ate = de.plusDays(1);
        Set<Long> ocupados = consultas.idsDosHorariosOcupados(de, ate);
        return horarios.doPeriodo(de, ate).stream()
                .map(horario -> new HorarioResposta(horario, !ocupados.contains(horario.getId())))
                .filter(horario -> horario.livre() || !apenasLivres)
                .toList();
    }
}
