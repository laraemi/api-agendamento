package br.com.agendamento.consulta;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ConsultaRepository extends JpaRepository<Consulta, Long> {

    @Query("""
            select c from Consulta c
            join fetch c.paciente join fetch c.horario h join fetch h.profissional
            where h.inicio >= :de and h.inicio < :ate
            order by h.inicio, c.id""")
    List<Consulta> doPeriodo(LocalDateTime de, LocalDateTime ate);

    @Query("""
            select c from Consulta c
            join fetch c.paciente join fetch c.horario h join fetch h.profissional
            where c.id = :id""")
    Optional<Consulta> comDetalhes(Long id);

    @Query("select c.horarioAtivo from Consulta c where c.inicioAtivo >= :de and c.inicioAtivo < :ate")
    Set<Long> idsDosHorariosOcupados(LocalDateTime de, LocalDateTime ate);
}
