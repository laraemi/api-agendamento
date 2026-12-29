package br.com.agendamento;

import br.com.agendamento.horario.Horario;
import br.com.agendamento.paciente.Paciente;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;
import org.junit.jupiter.api.RepeatedTest;

import static org.assertj.core.api.Assertions.assertThat;

/** Várias pessoas disputam o mesmo horário no mesmo instante: só uma pode conseguir. */
class PedidosSimultaneosTest extends BaseDeTeste {

    private static final int PESSOAS = 8;

    @RepeatedTest(5)
    void apenasUmPedidoFicaComOHorario() throws Exception {
        Horario disputado = horario(clinica, NOVE_HORAS);
        List<Paciente> pessoas = pacientes.saveAll(IntStream.range(0, PESSOAS)
                .mapToObj(n -> new Paciente("Pessoa " + n, "pessoa" + n + "@example.com"))
                .toList());
        CountDownLatch largada = new CountDownLatch(1);
        List<Integer> respostas = new ArrayList<>();

        try (ExecutorService fila = Executors.newFixedThreadPool(PESSOAS)) {
            List<Future<Integer>> pedidos = pessoas.stream()
                    .map(pessoa -> fila.submit(() -> {
                        largada.await();
                        return marcar(pessoa, disputado).andReturn().getResponse().getStatus();
                    }))
                    .toList();
            largada.countDown();
            for (Future<Integer> pedido : pedidos) {
                respostas.add(pedido.get());
            }
        }

        assertThat(respostas).filteredOn(codigo -> codigo == 201).hasSize(1);
        assertThat(respostas).filteredOn(codigo -> codigo == 409).hasSize(PESSOAS - 1);
        assertThat(consultas.count()).isEqualTo(1);
    }
}
