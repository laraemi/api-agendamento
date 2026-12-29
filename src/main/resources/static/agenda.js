const el = (id) => document.getElementById(id);
const formatoDia = new Intl.DateTimeFormat("pt-BR", { weekday: "long", day: "numeric", month: "short" });

let dia = proximoDiaUtil(new Date(), 1);
let profissionais = [];

function proximoDiaUtil(data, passo) {
  const outro = new Date(data);
  do {
    outro.setDate(outro.getDate() + passo);
  } while (outro.getDay() === 0 || outro.getDay() === 6);
  return outro;
}

function dataIso(data) {
  const doisDigitos = (n) => String(n).padStart(2, "0");
  return `${data.getFullYear()}-${doisDigitos(data.getMonth() + 1)}-${doisDigitos(data.getDate())}`;
}

function criar(nome, texto = "", classe = "") {
  const novo = document.createElement(nome);
  novo.textContent = texto;
  novo.className = classe;
  return novo;
}

function avisar(texto, recusado = false) {
  el("aviso").textContent = texto;
  el("aviso").classList.toggle("recusado", recusado);
}

async function ler(caminho) {
  const resposta = await fetch(caminho);
  if (!resposta.ok) throw new Error(`${caminho}: ${resposta.status}`);
  return resposta.json();
}

/** Envia um POST e mostra na tela o pedido e a resposta, inclusive as recusas. */
async function enviar(caminho, corpo) {
  const resposta = await fetch(caminho, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: corpo && JSON.stringify(corpo),
  });
  const json = await resposta.json();
  el("pedido").textContent = `POST ${caminho}`;
  el("enviado").hidden = !corpo;
  el("enviado").textContent = corpo ? JSON.stringify(corpo, null, 2) : "";
  el("codigo").textContent = `Resposta ${resposta.status}`;
  el("recebido").textContent = JSON.stringify(json, null, 2);
  return { ok: resposta.ok, json };
}

async function executar(caminho, corpo, mensagem) {
  el("tabela").querySelectorAll("button").forEach((botao) => (botao.disabled = true));
  try {
    const { ok, json } = await enviar(caminho, corpo);
    avisar(ok ? mensagem(json) : json.detail, !ok);
    await mostrarDia();
  } catch {
    avisar("Não foi possível falar com a API. Confira se ela está rodando.", true);
    el("tabela").querySelectorAll("button").forEach((botao) => (botao.disabled = false));
  }
}

const hora = (consulta) => consulta.inicio.slice(11, 16);

function marcar(horario) {
  return executar("/api/consultas",
    { pacienteId: Number(el("paciente").value), horarioId: horario.id },
    (consulta) => `Consulta marcada: ${consulta.paciente}, às ${hora(consulta)}.`);
}

function cancelar(consulta) {
  return executar(`/api/consultas/${consulta.id}/cancelamento`, null,
    () => `Consulta de ${consulta.paciente} cancelada. O horário das ${hora(consulta)} está livre.`);
}

function botao(texto, descricao, classe, acao) {
  const novo = criar("button", texto, classe);
  novo.type = "button";
  novo.setAttribute("aria-label", descricao);
  novo.addEventListener("click", acao);
  return novo;
}

function celula(horario, consulta) {
  const td = criar("td");
  if (!horario) return td;
  const quando = `${hora(horario)} com ${horario.profissional}`;
  if (!consulta) {
    td.append(botao("Marcar", `Marcar ${quando}`, "livre", () => marcar(horario)));
    return td;
  }
  const ocupado = criar("div", "", "ocupado");
  ocupado.append(
    criar("strong", consulta.paciente),
    botao("Tentar marcar", `Tentar marcar ${quando}, já ocupado`, "", () => marcar(horario)),
    botao("Cancelar", `Cancelar a consulta de ${consulta.paciente}, ${quando}`, "", () => cancelar(consulta)));
  td.append(ocupado);
  return td;
}

async function mostrarDia() {
  const pedido = dataIso(dia);
  const [horarios, consultas] = await Promise.all([
    ler(`/api/horarios?data=${pedido}`),
    ler(`/api/consultas?data=${pedido}`),
  ]);
  if (pedido !== dataIso(dia)) return; // a pessoa já mudou de dia
  el("dia").textContent = formatoDia.format(dia);

  const ativas = new Map(consultas.filter((c) => c.situacao === "AGENDADA").map((c) => [c.horarioId, c]));
  const cabecalho = criar("tr");
  cabecalho.append(criar("th", "Hora"), ...profissionais.map((p) => {
    const th = criar("th", p.nome);
    th.append(criar("small", p.especialidade));
    return th;
  }));
  const linhas = [...new Set(horarios.map((h) => h.inicio))].map((inicio) => {
    const tr = criar("tr");
    tr.append(criar("th", inicio.slice(11, 16)), ...profissionais.map((p) => {
      const horario = horarios.find((h) => h.inicio === inicio && h.profissionalId === p.id);
      return celula(horario, horario && ativas.get(horario.id));
    }));
    return tr;
  });
  if (linhas.length === 0) {
    const tr = criar("tr");
    const td = criar("td", "Nenhum horário aberto neste dia.");
    td.colSpan = profissionais.length + 1;
    tr.append(td);
    linhas.push(tr);
  }
  const thead = criar("thead");
  const tbody = criar("tbody");
  thead.append(cabecalho);
  tbody.append(...linhas);
  el("tabela").replaceChildren(thead, tbody);
}

function mudarDia(passo) {
  dia = proximoDiaUtil(dia, passo);
  avisar("Escolha um horário.");
  mostrarDia().catch(falhaAoCarregar);
}

function falhaAoCarregar() {
  avisar("Não foi possível carregar a agenda. Confira se a API está rodando.", true);
}

el("anterior").addEventListener("click", () => mudarDia(-1));
el("proximo").addEventListener("click", () => mudarDia(1));

try {
  const [pacientes, equipe] = await Promise.all([ler("/api/pacientes"), ler("/api/profissionais")]);
  profissionais = equipe;
  el("paciente").append(...pacientes.map((p) => new Option(p.nome, p.id)));
  el("pedido").textContent = "Marque ou cancele uma consulta para ver o pedido e a resposta aqui.";
  avisar("Escolha um horário.");
  await mostrarDia();
} catch {
  falhaAoCarregar();
}
