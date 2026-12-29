package br.com.agendamento.consulta;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/consultas")
class ConsultaController {

    record NovaConsulta(
            @NotNull(message = "Informe o paciente.") Long pacienteId,
            @NotNull(message = "Informe o horário.") Long horarioId) {
    }

    record ConsultaResposta(Long id, Consulta.Situacao situacao, Long pacienteId, String paciente,
                            Long horarioId, String profissional, LocalDateTime inicio, LocalDateTime fim) {
        ConsultaResposta(Consulta consulta) {
            this(consulta.getId(), consulta.getSituacao(),
                    consulta.getPaciente().getId(), consulta.getPaciente().getNome(),
                    consulta.getHorario().getId(), consulta.getHorario().getProfissional().getNome(),
                    consulta.getHorario().getInicio(), consulta.getHorario().getFim());
        }
    }

    private final AgendamentoService agendamento;
    private final ConsultaRepository consultas;

    ConsultaController(AgendamentoService agendamento, ConsultaRepository consultas) {
        this.agendamento = agendamento;
        this.consultas = consultas;
    }

    @PostMapping
    ResponseEntity<ConsultaResposta> marcar(@Valid @RequestBody NovaConsulta nova) {
        Long id = agendamento.marcar(nova.pacienteId(), nova.horarioId());
        return ResponseEntity.created(URI.create("/api/consultas/" + id)).body(buscar(id));
    }

    @GetMapping
    List<ConsultaResposta> listar(@RequestParam LocalDate data) {
        return consultas.doPeriodo(data.atStartOfDay(), data.plusDays(1).atStartOfDay()).stream()
                .map(ConsultaResposta::new)
                .toList();
    }

    @GetMapping("/{id}")
    ConsultaResposta buscar(@PathVariable Long id) {
        return consultas.comDetalhes(id).map(ConsultaResposta::new)
                .orElseThrow(() -> AgendamentoService.naoEncontrada(id));
    }

    @PostMapping("/{id}/cancelamento")
    ConsultaResposta cancelar(@PathVariable Long id) {
        agendamento.cancelar(id);
        return buscar(id);
    }
}
