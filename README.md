# API de agendamento de consultas

API que cadastra pacientes, profissionais e horários e marca consultas sem deixar duas no mesmo horário, mesmo quando os pedidos chegam juntos. Acompanha uma tela simples para ver a API funcionando.

![Tela no computador: a agenda do dia à esquerda, com o aviso de horário ocupado, e o pedido e a resposta 409 da API à direita](capturas/computador.png)

<img src="capturas/celular.png" width="300" alt="Tela no celular com a agenda do dia e o aviso de horário ocupado">

Todas as pessoas são inventadas.

## Regras da agenda

- Um horário recebe só uma consulta ativa.
- Um paciente não pode ter duas consultas ativas no mesmo início, nem com profissionais diferentes.
- Todo horário dura 30 minutos e começa em ponto ou na meia hora, então dois horários do mesmo profissional nunca se cruzam.
- Não dá para marcar nem cancelar depois que o horário começou.
- Cancelar libera o horário e mantém a consulta no histórico.

### Como a repetição é impedida

Perguntar "está livre?" e depois gravar tem uma falha: dois pedidos podem receber "sim" ao mesmo tempo. Aqui quem decide é o banco, com restrições `unique` em [`schema.sql`](src/main/resources/schema.sql). Um pedido é gravado, e os outros recebem a resposta 409.

## Endereços

| Método | Endereço | O que faz |
| --- | --- | --- |
| POST, GET | `/api/pacientes` | cadastra e lista pacientes |
| GET | `/api/pacientes/{id}` | mostra um paciente |
| POST, GET | `/api/profissionais` | cadastra e lista profissionais |
| POST | `/api/horarios` | abre um horário |
| GET | `/api/horarios?data=2027-03-01&apenasLivres=true` | lista os horários do dia |
| POST | `/api/consultas` | marca uma consulta |
| GET | `/api/consultas?data=2027-03-01` | lista as consultas do dia, com as canceladas |
| GET | `/api/consultas/{id}` | mostra uma consulta |
| POST | `/api/consultas/{id}/cancelamento` | cancela uma consulta |

Exemplo de recusa, ao pedir um horário ocupado com `{"pacienteId": 2, "horarioId": 1}`:

```json
{
  "detail": "Este horário já está ocupado por outra consulta.",
  "status": 409,
  "title": "Pedido não permitido"
}
```

A API usa 201 para o que foi criado, 400 para dados inválidos, 404 para o que não existe e 409 para o que uma regra impede.

## Tecnologias

- Java 21 e Spring Boot 4.2 (Web MVC, Data JPA e Validation)
- Banco H2 em memória
- JUnit, MockMvc e AssertJ nos testes
- HTML, CSS e JavaScript puro na tela

## Como rodar

Precisa do JDK 21 ou mais novo, com a variável `JAVA_HOME` apontando para ele. O Maven é baixado pelo próprio projeto.

No Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

No Linux ou no macOS:

```sh
./mvnw spring-boot:run
```

Depois abra http://localhost:8080. A agenda começa com horários nos próximos cinco dias úteis e volta ao início a cada execução.

## Como testar

```powershell
.\mvnw.cmd test
```

São 27 testes, que fazem pedidos à API com um banco de verdade (H2) e o relógio parado em uma data fixa. Um deles faz oito pessoas disputarem o mesmo horário ao mesmo tempo e confere que só uma consegue.

## Como está organizado

| Pasta ou arquivo | Função |
| --- | --- |
| `paciente`, `profissional`, `horario`, `consulta` | cada assunto com seus dados, consultas ao banco e endereços |
| `consulta/AgendamentoService.java` | marca e cancela consultas |
| `comum/TratadorDeErros.java` | transforma erros em respostas claras |
| `DadosFicticios.java` | preenche a agenda de demonstração |
| `src/main/resources/static` | tela de demonstração |

## Limites conhecidos

- Não há login, por isso a API só aceita acesso do próprio computador.
- Os dados ficam em memória e se perdem ao encerrar.

## Próximos passos

- Login, com permissões diferentes para recepção e pacientes
- Banco permanente, como o PostgreSQL
- Remarcar uma consulta em um só pedido
- Documentação interativa com OpenAPI
