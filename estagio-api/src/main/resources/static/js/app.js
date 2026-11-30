/*
 * Interface web do Sistema de Gestao de Estagios (EXTRA do TP5).
 *
 * Funciona como a CLI: so le o que a pessoa digita, chama a API REST com fetch
 * e mostra a resposta. As regras (RN01 a RN04, MR4, MR5...) continuam todas nos
 * services da API; quando uma regra bloqueia, a mensagem da API aparece na tela.
 */

// ===================== ESTADO =====================

let usuario = JSON.parse(sessionStorage.getItem('usuario') || 'null'); // quem esta logado
let telaAtual = null;
let nomes = {};                // id -> nome dos usuarios (so o RH pode listar todos)
let vagaSelecionada = null;    // vaga escolhida na tela de candidaturas

// ===================== ACESSO A API =====================

// Faz a requisicao e devolve o JSON. Se a API responder erro, lanca Error com a mensagem dela.
async function api(metodo, uri, corpo) {
    const opcoes = {method: metodo, headers: {'Content-Type': 'application/json'}};
    if (usuario) {
        opcoes.headers['X-Usuario'] = usuario.id;
    }
    if (corpo !== undefined) {
        opcoes.body = JSON.stringify(corpo);
    }
    const resposta = await fetch(uri, opcoes);
    if (resposta.status === 204) {
        return null;
    }
    const dados = await resposta.json().catch(() => null);
    if (!resposta.ok) {
        throw new Error(dados && dados.message ? dados.message : 'Erro ' + resposta.status);
    }
    return dados;
}

// Executa uma acao (POST/PUT/DELETE), mostra o resultado e atualiza a tela
async function executar(acao, mensagemSucesso) {
    try {
        await acao();
        avisar(mensagemSucesso, 'success');
        await recarregar();
    } catch (erro) {
        avisar(erro.message, 'danger');
    }
}

// ===================== LOGIN =====================

document.getElementById('form-login').addEventListener('submit', async function (evento) {
    evento.preventDefault();
    const erro = document.getElementById('login-erro');
    erro.classList.add('d-none');
    try {
        usuario = await api('POST', '/login', {
            email: document.getElementById('login-email').value,
            senha: document.getElementById('login-senha').value
        });
        sessionStorage.setItem('usuario', JSON.stringify(usuario));
        await iniciarSistema();
    } catch (e) {
        erro.textContent = e.message;
        erro.classList.remove('d-none');
    }
});

// UC03, passo 5: o estudante cria o proprio cadastro (sem login)
function abrirCadastroEstudante() {
    formulario('Cadastro de estudante', [
        {nome: 'nome', rotulo: 'Nome completo'},
        {nome: 'email', rotulo: 'Email', tipo: 'email'},
        {nome: 'senha', rotulo: 'Senha', tipo: 'password'},
        {nome: 'instituicao', rotulo: 'Instituição de ensino', ajuda: 'Ex.: Faculdade de Tecnologia Exemplo'},
        {nome: 'curso', rotulo: 'Curso'}
    ], async function (v) {
        v.perfil = 'ESTUDANTE';
        await api('POST', '/usuarios', v);
        document.getElementById('login-email').value = v.email;
        avisar('Cadastro feito! Agora é só entrar com o seu email e senha.', 'success');
    }, 'Cadastrar');
}

function sair() {
    usuario = null;
    nomes = {};
    sessionStorage.removeItem('usuario');
    document.getElementById('form-login').reset();
    document.getElementById('tela-sistema').classList.add('d-none');
    document.getElementById('tela-login').classList.remove('d-none');
}

// ===================== MENU POR PERFIL =====================

// Cada perfil so ve as telas que lhe pertencem (a API tambem confere o perfil em cada chamada)
const MENUS = {
    RH: [
        ['painel', 'Painel', 'speedometer2'],
        ['vagas', 'Vagas', 'briefcase'],
        ['candidaturas', 'Candidaturas', 'people'],
        ['contratos', 'Contratos', 'file-earmark-text'],
        ['avisos', 'Avisos e prazos', 'bell'],
        ['relatorios', 'Relatórios', 'bar-chart'],
        ['usuarios', 'Usuários', 'person-gear'],
        ['parametros', 'Parâmetros', 'sliders']
    ],
    GESTOR: [
        ['painelGestor', 'Painel', 'speedometer2'],
        ['minhasVagas', 'Minhas vagas', 'briefcase'],
        ['candidaturas', 'Candidatos', 'people'],
        ['estagiarios', 'Meus estagiários', 'person-badge'],
        ['avaliacoes', 'Avaliações', 'clipboard-check'],
        ['avisos', 'Avisos', 'bell']
    ],
    ESTUDANTE: [
        ['vagasAbertas', 'Vagas abertas', 'search'],
        ['minhasCandidaturas', 'Minhas candidaturas', 'send'],
        ['meuEstagio', 'Meu estágio', 'mortarboard'],
        ['avisos', 'Avisos', 'bell']
    ],
    COORDENADOR: [
        ['vinculos', 'Confirmação de vínculo', 'patch-check'],
        ['avisos', 'Avisos', 'bell']
    ]
};

async function iniciarSistema() {
    document.getElementById('tela-login').classList.add('d-none');
    document.getElementById('tela-sistema').classList.remove('d-none');
    document.getElementById('nome-usuario').textContent = usuario.nome;
    document.getElementById('perfil-usuario').textContent = usuario.perfil;

    const menu = document.getElementById('menu');
    menu.innerHTML = '';
    for (const [id, titulo, icone] of MENUS[usuario.perfil]) {
        menu.innerHTML += `<a class="nav-link" id="menu-${id}" onclick="abrir('${id}')">
            <i class="bi bi-${icone}"></i> ${titulo}</a>`;
    }
    if (usuario.perfil === 'RH') {
        for (const u of await api('GET', '/usuarios')) {
            nomes[u.id] = u.nome;
        }
    }
    await abrir(MENUS[usuario.perfil][0][0]);
}

async function abrir(id) {
    telaAtual = id;
    document.querySelectorAll('#menu .nav-link').forEach(link => link.classList.remove('active'));
    document.getElementById('menu-' + id).classList.add('active');
    const item = MENUS[usuario.perfil].find(m => m[0] === id);
    document.getElementById('titulo-pagina').textContent = item[1];
    await recarregar();
}

async function recarregar() {
    if (!telaAtual) {
        return;
    }
    const conteudo = document.getElementById('conteudo');
    const tela = telaAtual;
    let html;
    try {
        html = await TELAS[tela]();
    } catch (erro) {
        html = `<div class="alert alert-danger">${esc(erro.message)}</div>`;
    }
    // se a pessoa trocou de tela enquanto esta carregava, nao sobrescreve a tela nova
    if (tela === telaAtual) {
        conteudo.innerHTML = html;
    }
}

// ===================== TELAS DO RH =====================

const TELAS = {};

// UC13 (visao consolidada) + atividades recentes
TELAS.painel = async function () {
    const r = await api('GET', '/relatorios/consolidado');
    const usuarios = await api('GET', '/usuarios');
    const estudantes = usuarios.filter(u => u.perfil === 'ESTUDANTE').length;
    const avisos = (await api('GET', '/notificacoes')).slice(-6).reverse();
    return `
        <div class="row g-3 mb-4">
            ${cartaoNumero('people', estudantes, 'Estudantes cadastrados')}
            ${cartaoNumero('briefcase', r.vagasAbertas, 'Vagas com inscrições abertas')}
            ${cartaoNumero('hourglass-split', r.candidaturasEmAndamento, 'Processos seletivos em andamento')}
            ${cartaoNumero('person-badge', r.estagiariosAtivos, 'Estagiários ativos')}
            ${cartaoNumero('exclamation-triangle', r.avaliacoesVencidas, 'Avaliações vencidas')}
            ${cartaoNumero('calendar-x', r.contratosAVencer, 'Contratos a vencer')}
        </div>
        <div class="card">
            <div class="card-header bg-white d-flex justify-content-between align-items-center">
                <span class="card-titulo">Atividades recentes</span>
                <button class="btn btn-primary btn-sm" onclick="verificarPrazos()">
                    <i class="bi bi-arrow-repeat"></i> Verificar prazos</button>
            </div>
            <div class="card-body">${listaAvisos(avisos)}</div>
        </div>`;
};

// UC02 - revisar e divulgar vagas
TELAS.vagas = async function () {
    const vagas = await api('GET', '/vagas');
    return tabela(['Id', 'Área', 'Atividades', 'Carga', 'Qtd.', 'Gestor', 'Status', 'Inscrições até', 'Ações'],
        vagas.map(v => [v.id, esc(v.area), esc(v.atividades), v.cargaHoraria + 'h', v.quantidade, nome(v.gestorId),
            badge(v.status), data(v.fimInscricoes), acoesVagaRh(v)]),
        'Nenhuma vaga cadastrada');
};

function acoesVagaRh(v) {
    let botoes = `<button class="btn btn-outline-primary btn-sm" onclick="verCandidatos(${v.id})">Candidatos</button>`;
    if (v.status === 'AGUARDANDO_REVISAO') {
        botoes += `
            <button class="btn btn-primary btn-sm" onclick="divulgarVaga(${v.id})">Divulgar</button>
            <button class="btn btn-outline-secondary btn-sm" onclick="devolverVaga(${v.id})">Devolver</button>
            <button class="btn btn-outline-danger btn-sm" onclick="cancelarVaga(${v.id})">Cancelar</button>`;
    }
    return `<div class="acoes">${botoes}</div>`;
}

function divulgarVaga(id) {
    formulario('Divulgar vaga ' + id, [{nome: 'fimInscricoes', rotulo: 'Inscrições abertas até', tipo: 'date'}],
        v => api('POST', `/vagas/${id}/divulgar`, v), 'Divulgar');
}

function devolverVaga(id) {
    formulario('Devolver vaga ' + id + ' ao gestor', [{nome: 'motivo', rotulo: 'Observações para o gestor', tipo: 'textarea'}],
        v => api('POST', `/vagas/${id}/devolver`, v), 'Devolver');
}

function cancelarVaga(id) {
    formulario('Cancelar vaga ' + id, [{nome: 'motivo', rotulo: 'Motivo do cancelamento', tipo: 'textarea'}],
        v => api('POST', `/vagas/${id}/cancelar`, v), 'Cancelar vaga');
}

function verCandidatos(vagaId) {
    vagaSelecionada = vagaId;
    abrir('candidaturas');
}

// UC04, UC05, UC06 e UC07 - candidaturas de uma vaga (RH e gestor)
TELAS.candidaturas = async function () {
    let vagas = await api('GET', '/vagas');
    if (usuario.perfil === 'GESTOR') {
        vagas = vagas.filter(v => v.gestorId === usuario.id);
    }
    if (vagas.length === 0) {
        return vazio('briefcase', 'Nenhuma vaga para acompanhar');
    }
    if (!vagas.some(v => v.id === vagaSelecionada)) {
        vagaSelecionada = vagas[0].id;
    }
    const opcoes = vagas.map(v => `<option value="${v.id}" ${v.id === vagaSelecionada ? 'selected' : ''}>
        Vaga ${v.id} - ${esc(v.area)} (${v.status})</option>`).join('');
    const candidaturas = await api('GET', '/candidaturas?vagaId=' + vagaSelecionada);
    return `
        <div class="d-flex align-items-center gap-2 mb-3">
            <label class="text-secondary small">Vaga</label>
            <select class="form-select w-auto" onchange="vagaSelecionada = Number(this.value); recarregar()">${opcoes}</select>
        </div>
        ${tabela(['Id', 'Estudante', 'Data', 'Status', 'Vínculo com a IE', 'Observação', 'Ações'],
            candidaturas.map(c => [c.id, nome(c.estudanteId), data(c.data), badge(c.status),
                badge(c.statusVinculo) + (c.motivoVinculo ? `<div class="texto-pequeno">${esc(c.motivoVinculo)}</div>` : ''),
                esc(c.observacao || ''), acoesCandidatura(c)]),
            'Nenhuma candidatura nesta vaga')}`;
};

function acoesCandidatura(c) {
    const emAndamento = ['INSCRITO', 'EM_TRIAGEM', 'EM_ENTREVISTA'].includes(c.status);
    let botoes = '';
    if (emAndamento) {
        botoes += `<button class="btn btn-success btn-sm" onclick="resultadoEtapa(${c.id}, true)">Aprovar etapa</button>
                   <button class="btn btn-outline-danger btn-sm" onclick="resultadoEtapa(${c.id}, false)">Reprovar</button>`;
    }
    if (c.status === 'EM_ENTREVISTA') {
        botoes += `<button class="btn btn-outline-primary btn-sm" onclick="agendarEntrevista(${c.id})">Entrevista</button>`;
    }
    if (emAndamento) {
        botoes += `<button class="btn btn-primary btn-sm" onclick="selecionar(${c.id})">Selecionar</button>`;
    }
    if (usuario.perfil === 'RH' && c.status === 'SELECIONADO'
        && (c.statusVinculo === 'NAO_SOLICITADO' || c.statusVinculo === 'RECUSADO')) {
        botoes += `<button class="btn btn-outline-primary btn-sm" onclick="pedirVinculo(${c.id})">Pedir confirmação à IE</button>`;
    }
    if (usuario.perfil === 'RH' && c.status === 'SELECIONADO') {
        botoes += `<button class="btn btn-primary btn-sm" onclick="contratar(${c.id})">Contratar</button>`;
    }
    return `<div class="acoes">${botoes}</div>`;
}

function resultadoEtapa(id, aprovado) {
    formulario((aprovado ? 'Aprovar' : 'Reprovar') + ' candidatura ' + id,
        [{nome: 'observacao', rotulo: 'Observação', tipo: 'textarea', obrigatorio: false}],
        v => api('POST', `/candidaturas/${id}/resultado`, {aprovado: aprovado, observacao: v.observacao}),
        aprovado ? 'Aprovar' : 'Reprovar');
}

function selecionar(id) {
    executar(() => api('POST', `/candidaturas/${id}/selecionar`, {}), 'Candidato selecionado');
}

function agendarEntrevista(id) {
    formulario('Agendar entrevista', [
        {nome: 'dataHora', rotulo: 'Data e hora', tipo: 'datetime-local'},
        {nome: 'formato', rotulo: 'Formato', tipo: 'select', opcoes: ['ONLINE', 'PRESENCIAL']},
        {nome: 'local', rotulo: 'Local ou link'}
    ], v => api('POST', '/entrevistas', {candidaturaId: id, dataHora: v.dataHora + ':00', formato: v.formato, local: v.local}),
        'Agendar');
}

function pedirVinculo(id) {
    executar(() => api('POST', `/candidaturas/${id}/vinculo`, {}), 'Pedido enviado ao coordenador da instituição');
}

// UC07 - a API confere RN01, RN02 e RN03
function contratar(id) {
    formulario('Registrar contratação', [
        {nome: 'dataInicio', rotulo: 'Data de início', tipo: 'date'},
        {nome: 'dataTermino', rotulo: 'Data de término prevista', tipo: 'date'}
    ], v => api('POST', '/contratos', {candidaturaId: id, dataInicio: v.dataInicio, dataTermino: v.dataTermino}),
        'Contratar');
}

// UC11 - prorrogar, efetivar ou encerrar (a API aplica RN02 e RN04/MR5)
TELAS.contratos = async function () {
    const contratos = await api('GET', '/contratos');
    return tabela(['Id', 'Estagiário', 'Vaga', 'Supervisor', 'Início', 'Término', 'Status', 'Recomendação', 'Ações'],
        contratos.map(c => [c.id, nome(c.estudanteId), c.vagaId, nome(c.gestorId), data(c.dataInicio), data(c.dataTermino),
            badge(c.status), c.recomendacao ? badge(c.recomendacao) : '-', acoesContrato(c)]),
        'Nenhum contrato registrado');
};

function acoesContrato(c) {
    let botoes = `<button class="btn btn-outline-secondary btn-sm" onclick="verPlano(${c.id})">Plano</button>`;
    const ativo = c.status === 'ATIVO' || c.status === 'PRORROGADO';
    if (ativo && usuario.perfil === 'RH') {
        botoes += `
            <button class="btn btn-primary btn-sm" onclick="prorrogar(${c.id})">Prorrogar</button>
            <button class="btn btn-success btn-sm" onclick="efetivar(${c.id})">Efetivar</button>
            <button class="btn btn-outline-danger btn-sm" onclick="encerrar(${c.id})">Encerrar</button>`;
    }
    if (ativo && usuario.perfil === 'GESTOR') {
        botoes += `
            <button class="btn btn-primary btn-sm" onclick="editarPlano(${c.id})">Editar plano</button>
            <button class="btn btn-outline-primary btn-sm" onclick="recomendar(${c.id})">Recomendação</button>`;
    }
    return `<div class="acoes">${botoes}</div>`;
}

function prorrogar(id) {
    formulario('Prorrogar contrato ' + id, [
        {nome: 'novaDataTermino', rotulo: 'Nova data de término', tipo: 'date'},
        {nome: 'motivo', rotulo: 'Motivo', tipo: 'textarea'}
    ], v => api('POST', `/contratos/${id}/prorrogacao`, v), 'Prorrogar');
}

function efetivar(id) {
    formulario('Efetivar contrato ' + id, [{nome: 'motivo', rotulo: 'Motivo', tipo: 'textarea'}],
        v => api('POST', `/contratos/${id}/efetivacao`, v), 'Efetivar');
}

function encerrar(id) {
    formulario('Encerrar contrato ' + id, [
        {nome: 'data', rotulo: 'Data do encerramento', tipo: 'date'},
        {nome: 'motivo', rotulo: 'Motivo (obrigatório se for antes do término)', tipo: 'textarea', obrigatorio: false}
    ], v => api('POST', `/contratos/${id}/encerramento`, v), 'Encerrar');
}

// UC10 - avisos de prazo
TELAS.avisos = async function () {
    const avisos = (await api('GET', '/notificacoes')).reverse();
    const botao = usuario.perfil === 'RH'
        ? `<button class="btn btn-primary btn-sm" onclick="verificarPrazos()"><i class="bi bi-arrow-repeat"></i> Verificar prazos</button>`
        : '';
    return `<div class="card"><div class="card-header bg-white d-flex justify-content-between align-items-center">
        <span class="card-titulo">Minhas notificações</span>${botao}</div>
        <div class="card-body">${listaAvisos(avisos)}</div></div>`;
};

async function verificarPrazos() {
    try {
        const resposta = await api('POST', '/notificacoes/verificar-prazos', {});
        avisar(resposta.mensagem, 'success');
        await recarregar();
    } catch (erro) {
        avisar(erro.message, 'danger');
    }
}

// UC13 - relatorios
TELAS.relatorios = async function () {
    const r = await api('GET', '/relatorios/consolidado');
    return `
        <div class="row g-3 mb-4">
            ${cartaoNumero('briefcase', r.vagasAbertas, 'Vagas abertas')}
            ${cartaoNumero('hourglass-split', r.candidaturasEmAndamento, 'Candidaturas em andamento')}
            ${cartaoNumero('person-badge', r.estagiariosAtivos, 'Estagiários ativos')}
            ${cartaoNumero('exclamation-triangle', r.avaliacoesVencidas, 'Avaliações vencidas')}
            ${cartaoNumero('calendar-x', r.contratosAVencer, 'Contratos a vencer')}
        </div>
        <div class="card"><div class="card-header bg-white"><span class="card-titulo">Relatório para a instituição de ensino</span></div>
        <div class="card-body">
            <form class="d-flex gap-2 mb-3" onsubmit="event.preventDefault(); relatorioInstituicao(this.nome.value)">
                <input class="form-control" name="nome" placeholder="Nome da instituição" value="Universidade Federal Exemplo" required>
                <button class="btn btn-primary text-nowrap">Gerar relatório</button>
            </form>
            <div id="resultado-relatorio"></div>
        </div></div>`;
};

async function relatorioInstituicao(nomeInstituicao) {
    const destino = document.getElementById('resultado-relatorio');
    try {
        const linhas = await api('GET', '/relatorios/instituicao?nome=' + encodeURIComponent(nomeInstituicao));
        destino.innerHTML = tabela(['Estudante', 'Contrato', 'Status', 'Início', 'Término', 'Atividades',
                'Avaliações feitas', 'Pendentes', 'Média'],
            linhas.map(l => [esc(l.estudante), l.contratoId, badge(l.status), data(l.dataInicio), data(l.dataTermino),
                l.atividadesNoPlano, l.avaliacoesConcluidas, l.avaliacoesPendentes,
                l.mediaNotas == null ? '-' : l.mediaNotas.toFixed(1)]), '');
    } catch (erro) {
        destino.innerHTML = `<div class="alert alert-warning mb-0">${esc(erro.message)}</div>`;
    }
}

// UC14 - usuarios e perfis
TELAS.usuarios = async function () {
    const usuarios = await api('GET', '/usuarios');
    return `
        <div class="d-flex justify-content-between align-items-center mb-3">
            <input class="form-control w-auto" placeholder="Pesquisar por nome" oninput="filtrarLinhas(this.value)">
            <button class="btn btn-primary" onclick="novoUsuario()"><i class="bi bi-plus-lg"></i> Novo usuário</button>
        </div>
        ${tabela(['Id', 'Nome', 'Email', 'Perfil', 'Instituição / curso / área', 'Ações'],
            usuarios.map(u => [u.id, esc(u.nome), esc(u.email), badge(u.perfil),
                esc([u.instituicao, u.curso, u.area].filter(x => x).join(' · ')),
                u.id === usuario.id ? '<span class="texto-pequeno">você</span>'
                    : `<button class="btn btn-outline-danger btn-sm" onclick="removerUsuario(${u.id})">Remover</button>`]),
            'Nenhum usuário')}`;
};

function novoUsuario() {
    formulario('Novo usuário', [
        {nome: 'perfil', rotulo: 'Perfil', tipo: 'select', opcoes: ['GESTOR', 'COORDENADOR', 'RH']},
        {nome: 'nome', rotulo: 'Nome'},
        {nome: 'email', rotulo: 'Email', tipo: 'email'},
        {nome: 'senha', rotulo: 'Senha inicial', tipo: 'password'},
        {nome: 'area', rotulo: 'Área (gestor e RH)', obrigatorio: false},
        {nome: 'instituicao', rotulo: 'Instituição (coordenador)', obrigatorio: false}
    ], async function (v) {
        const novo = await api('POST', '/usuarios', v);
        nomes[novo.id] = novo.nome;
    }, 'Cadastrar');
}

function removerUsuario(id) {
    if (confirm('Remover o acesso do usuário ' + nome(id) + '?')) {
        executar(() => api('DELETE', '/usuarios/' + id), 'Usuário removido');
    }
}

// UC20 - parametros do programa
TELAS.parametros = async function () {
    const p = await api('GET', '/parametros');
    return `<div class="card" style="max-width: 560px"><div class="card-body">
        <p class="text-secondary small">Valores usados nas regras do programa (RN02, avaliações, avisos e carga horária).</p>
        <button class="btn btn-primary" onclick='editarParametros(${esc(JSON.stringify(p))})'><i class="bi bi-pencil"></i> Alterar</button>
        <table class="table mt-3">
            <tr><td>Duração máxima do estágio</td><td class="fw-semibold">${p.duracaoMaximaMeses} meses</td></tr>
            <tr><td>Periodicidade das avaliações</td><td class="fw-semibold">${p.periodicidadeAvaliacaoDias} dias</td></tr>
            <tr><td>Antecedência dos avisos</td><td class="fw-semibold">${p.antecedenciaAvisoDias} dias</td></tr>
            <tr><td>Carga horária semanal máxima</td><td class="fw-semibold">${p.cargaHorariaMaxima} horas</td></tr>
        </table></div></div>`;
};

function editarParametros(p) {
    formulario('Parâmetros do programa', [
        {nome: 'duracaoMaximaMeses', rotulo: 'Duração máxima (meses)', tipo: 'number', valor: p.duracaoMaximaMeses},
        {nome: 'periodicidadeAvaliacaoDias', rotulo: 'Periodicidade das avaliações (dias)', tipo: 'number', valor: p.periodicidadeAvaliacaoDias},
        {nome: 'antecedenciaAvisoDias', rotulo: 'Antecedência dos avisos (dias)', tipo: 'number', valor: p.antecedenciaAvisoDias},
        {nome: 'cargaHorariaMaxima', rotulo: 'Carga horária semanal máxima', tipo: 'number', valor: p.cargaHorariaMaxima}
    ], v => api('PUT', '/parametros', v));
}

// ===================== TELAS DO GESTOR =====================

TELAS.painelGestor = async function () {
    const vagas = (await api('GET', '/vagas')).filter(v => v.gestorId === usuario.id);
    const contratos = (await api('GET', '/contratos')).filter(c => c.status === 'ATIVO' || c.status === 'PRORROGADO');
    const pendentes = await api('GET', '/avaliacoes/pendentes');
    const avisos = (await api('GET', '/notificacoes')).slice(-6).reverse();
    return `
        <div class="row g-3 mb-4">
            ${cartaoNumero('briefcase', vagas.length, 'Vagas solicitadas por mim')}
            ${cartaoNumero('person-badge', contratos.length, 'Estagiários sob supervisão')}
            ${cartaoNumero('clipboard-check', pendentes.length, 'Avaliações a fazer')}
        </div>
        <div class="card"><div class="card-header bg-white"><span class="card-titulo">Atividades recentes</span></div>
        <div class="card-body">${listaAvisos(avisos)}</div></div>`;
};

// UC01 - solicitar vaga e reenviar vaga devolvida
TELAS.minhasVagas = async function () {
    const vagas = (await api('GET', '/vagas')).filter(v => v.gestorId === usuario.id);
    return `
        <div class="d-flex justify-content-end mb-3">
            <button class="btn btn-primary" onclick="solicitarVaga()"><i class="bi bi-plus-lg"></i> Solicitar vaga</button>
        </div>
        ${tabela(['Id', 'Área', 'Atividades', 'Carga', 'Qtd.', 'Status', 'Inscrições até', 'Observação do RH', 'Ações'],
            vagas.map(v => [v.id, esc(v.area), esc(v.atividades), v.cargaHoraria + 'h', v.quantidade, badge(v.status),
                data(v.fimInscricoes), esc(v.observacaoRh || ''),
                `<div class="acoes"><button class="btn btn-outline-primary btn-sm" onclick="verCandidatos(${v.id})">Candidatos</button>
                ${v.status === 'DEVOLVIDA' ? `<button class="btn btn-primary btn-sm" onclick='solicitarVaga(${esc(JSON.stringify(v))})'>Corrigir e reenviar</button>` : ''}</div>`]),
            'Você ainda não solicitou vagas')}`;
};

function solicitarVaga(vaga) {
    const v = vaga || {};
    formulario(vaga ? 'Corrigir e reenviar vaga ' + vaga.id : 'Solicitar abertura de vaga', [
        {nome: 'area', rotulo: 'Área', valor: v.area},
        {nome: 'atividades', rotulo: 'Atividades previstas', tipo: 'textarea', valor: v.atividades},
        {nome: 'cargaHoraria', rotulo: 'Carga horária semanal', tipo: 'number', valor: v.cargaHoraria},
        {nome: 'quantidade', rotulo: 'Quantidade de vagas', tipo: 'number', valor: v.quantidade || 1},
        {nome: 'requisitos', rotulo: 'Requisitos de formação (cursos)', valor: v.requisitos}
    ], dados => vaga ? api('PUT', '/vagas/' + vaga.id, dados) : api('POST', '/vagas', dados),
        vaga ? 'Reenviar' : 'Solicitar');
}

// UC08 e UC11 - estagiarios supervisionados
TELAS.estagiarios = async function () {
    const contratos = await api('GET', '/contratos');
    return tabela(['Contrato', 'Estagiário', 'Vaga', 'Início', 'Término', 'Status', 'Recomendação', 'Ações'],
        contratos.map(c => [c.id, 'Estudante ' + c.estudanteId, c.vagaId, data(c.dataInicio), data(c.dataTermino),
            badge(c.status), c.recomendacao ? badge(c.recomendacao) : '-', acoesContrato(c)]),
        'Nenhum estagiário sob sua supervisão');
};

function recomendar(id) {
    formulario('Recomendação para o fim do contrato ' + id,
        [{nome: 'recomendacao', rotulo: 'Recomendação', tipo: 'select', opcoes: ['PRORROGAR', 'EFETIVAR', 'DESLIGAR']}],
        v => api('POST', `/contratos/${id}/recomendacao`, v), 'Enviar');
}

async function verPlano(contratoId) {
    try {
        const atividades = await api('GET', `/contratos/${contratoId}/plano`);
        abrirModal('Plano de atividades - contrato ' + contratoId, tabelaPlano(atividades), null);
    } catch (erro) {
        avisar(erro.message, 'danger');
    }
}

// UC08 - o gestor monta a nova versao do plano (linhas de atividade)
async function editarPlano(contratoId) {
    const atuais = await api('GET', `/contratos/${contratoId}/plano`);
    const linhas = atuais.length > 0 ? atuais : [{}];
    const corpo = `<p class="texto-pequeno">Ao salvar, o plano ganha uma nova versão e a anterior fica no histórico.</p>
        <div id="linhas-plano">${linhas.map(linhaPlano).join('')}</div>
        <button type="button" class="btn btn-outline-primary btn-sm" onclick="document.getElementById('linhas-plano')
            .insertAdjacentHTML('beforeend', linhaPlano({}))"><i class="bi bi-plus-lg"></i> Adicionar atividade</button>`;
    abrirModal('Plano de atividades - contrato ' + contratoId, corpo, async function () {
        const atividades = [...document.querySelectorAll('.linha-plano')].map(l => ({
            descricao: l.querySelector('[name=descricao]').value,
            objetivo: l.querySelector('[name=objetivo]').value,
            inicio: l.querySelector('[name=inicio]').value,
            fim: l.querySelector('[name=fim]').value
        }));
        await api('PUT', `/contratos/${contratoId}/plano`, {atividades: atividades});
    }, 'Salvar plano', true);
}

function linhaPlano(a) {
    return `<div class="linha-plano border rounded-3 p-2 mb-2">
        <div class="row g-2">
            <div class="col-md-6"><input class="form-control form-control-sm" name="descricao" placeholder="Atividade" value="${esc(a.descricao || '')}" required></div>
            <div class="col-md-6"><input class="form-control form-control-sm" name="objetivo" placeholder="Objetivo" value="${esc(a.objetivo || '')}"></div>
            <div class="col-5"><input class="form-control form-control-sm" name="inicio" type="date" value="${a.inicio || ''}" required></div>
            <div class="col-5"><input class="form-control form-control-sm" name="fim" type="date" value="${a.fim || ''}" required></div>
            <div class="col-2 text-end"><button type="button" class="btn btn-outline-danger btn-sm" onclick="this.closest('.linha-plano').remove()"><i class="bi bi-trash"></i></button></div>
        </div></div>`;
}

// UC09 - avaliacoes periodicas
TELAS.avaliacoes = async function () {
    const pendentes = await api('GET', '/avaliacoes/pendentes');
    const hoje = new Date().toISOString().slice(0, 10);
    return tabela(['Avaliação', 'Contrato', 'Data prevista', 'Situação', 'Ação'],
        pendentes.map(a => [a.id, a.contratoId, data(a.dataPrevista),
            a.dataPrevista <= hoje ? '<span class="badge text-bg-danger">Vencida</span>' : '<span class="badge text-bg-secondary">No prazo</span>',
            `<button class="btn btn-primary btn-sm" onclick="concluirAvaliacao(${a.id})">Avaliar</button>`]),
        'Nenhuma avaliação pendente');
};

function concluirAvaliacao(id) {
    formulario('Avaliação ' + id, [
        {nome: 'nota', rotulo: 'Nota (0 a 10)', tipo: 'number', passo: '0.1'},
        {nome: 'comentarios', rotulo: 'Comentários', tipo: 'textarea', obrigatorio: false}
    ], v => api('POST', `/avaliacoes/${id}/conclusao`, {nota: Number(v.nota), comentarios: v.comentarios}), 'Concluir');
}

// ===================== TELAS DO ESTUDANTE =====================

// UC03 - vagas abertas e candidatura
TELAS.vagasAbertas = async function () {
    const vagas = await api('GET', '/vagas/abertas');
    if (vagas.length === 0) {
        return vazio('briefcase', 'Nenhuma vaga com inscrições abertas no momento');
    }
    return `<input class="form-control mb-3" style="max-width: 360px" placeholder="Filtrar por área ou curso" oninput="filtrarCartoes(this.value)">
        <div class="row g-3">${vagas.map(v => `
        <div class="col-md-6 col-xl-4 cartao-filtravel">
            <div class="card cartao-vaga"><div class="card-body d-flex flex-column">
                <div class="d-flex justify-content-between"><span class="badge text-bg-primary">${esc(v.area)}</span>
                    <span class="texto-pequeno">Vaga ${v.id}</span></div>
                <h3 class="h6 mt-3">${esc(v.atividades)}</h3>
                <div class="texto-pequeno mb-1"><i class="bi bi-clock"></i> ${v.cargaHoraria}h semanais · ${v.quantidade} vaga(s)</div>
                <div class="texto-pequeno mb-1"><i class="bi bi-mortarboard"></i> ${esc(v.requisitos)}</div>
                <div class="texto-pequeno mb-3"><i class="bi bi-calendar"></i> Inscrições até ${data(v.fimInscricoes)}</div>
                <button class="btn btn-primary mt-auto" onclick="candidatar(${v.id})">Candidatar-me</button>
            </div></div>
        </div>`).join('')}</div>`;
};

function candidatar(vagaId) {
    executar(() => api('POST', '/candidaturas', {vagaId: vagaId}), 'Candidatura enviada!');
}

// UC19 - minhas candidaturas e desistencia
TELAS.minhasCandidaturas = async function () {
    const candidaturas = await api('GET', '/candidaturas/minhas');
    const linhas = [];
    for (const c of candidaturas) {
        let entrevista = '';
        if (c.status === 'EM_ENTREVISTA') {
            const entrevistas = await api('GET', '/entrevistas?candidaturaId=' + c.id);
            entrevista = entrevistas.map(e => `<div class="texto-pequeno"><i class="bi bi-calendar-event"></i>
                ${dataHora(e.dataHora)} · ${e.formato} · ${esc(e.local)}</div>`).join('');
        }
        const emAndamento = ['INSCRITO', 'EM_TRIAGEM', 'EM_ENTREVISTA'].includes(c.status);
        linhas.push([c.id, 'Vaga ' + c.vagaId, data(c.data), badge(c.status) + entrevista,
            emAndamento ? `<button class="btn btn-outline-danger btn-sm" onclick="desistir(${c.id})">Desistir</button>` : '']);
    }
    return tabela(['Id', 'Vaga', 'Data', 'Situação', 'Ação'], linhas, 'Você ainda não se candidatou');
};

function desistir(id) {
    if (confirm('Confirma a desistência da candidatura ' + id + '?')) {
        executar(() => api('POST', `/candidaturas/${id}/desistir`, {}), 'Desistência registrada');
    }
}

// UC12 - meu estagio
TELAS.meuEstagio = async function () {
    const s = await api('GET', '/meu-estagio');
    if (!s.contrato) {
        return vazio('mortarboard', 'Você ainda não tem contrato de estágio. Acompanhe suas candidaturas no menu ao lado.');
    }
    const c = s.contrato;
    return `
        <div class="row g-3 mb-4">
            ${cartaoNumero('file-earmark-text', badge(c.status), 'Contrato ' + c.id)}
            ${cartaoNumero('calendar-check', data(c.dataInicio), 'Início')}
            ${cartaoNumero('calendar-x', data(c.dataTermino), 'Término previsto')}
        </div>
        <div class="card mb-4"><div class="card-header bg-white"><span class="card-titulo">Plano de atividades</span></div>
            <div class="card-body">${tabelaPlano(s.plano)}</div></div>
        <div class="card"><div class="card-header bg-white"><span class="card-titulo">Avaliações</span></div>
            <div class="card-body p-0">${tabela(['Data prevista', 'Realizada em', 'Nota', 'Comentários'],
                s.avaliacoes.map(a => [data(a.dataPrevista), a.dataRealizacao ? data(a.dataRealizacao) : '<span class="badge text-bg-secondary">Pendente</span>',
                    a.nota == null ? '-' : a.nota, esc(a.comentarios || '')]), 'Nenhuma avaliação')}</div></div>`;
};

// ===================== TELA DO COORDENADOR =====================

// UC06 - confirmar ou recusar o vinculo
TELAS.vinculos = async function () {
    const pendentes = await api('GET', '/candidaturas/vinculos-pendentes');
    return tabela(['Candidatura', 'Estudante', 'Vaga', 'Ações'],
        pendentes.map(c => [c.id, 'Estudante ' + c.estudanteId, c.vagaId, `<div class="acoes">
            <button class="btn btn-success btn-sm" onclick="responderVinculo(${c.id}, true)">Confirmar matrícula</button>
            <button class="btn btn-outline-danger btn-sm" onclick="responderVinculo(${c.id}, false)">Recusar</button></div>`]),
        'Nenhum pedido de confirmação pendente');
};

function responderVinculo(id, confirmado) {
    if (confirmado) {
        executar(() => api('POST', `/candidaturas/${id}/vinculo/resposta`, {confirmado: true}), 'Vínculo confirmado');
    } else {
        formulario('Recusar vínculo', [{nome: 'motivo', rotulo: 'Motivo da recusa', tipo: 'textarea'}],
            v => api('POST', `/candidaturas/${id}/vinculo/resposta`, {confirmado: false, motivo: v.motivo}), 'Recusar');
    }
}

// ===================== COMPONENTES =====================

// Janela de formulario: monta os campos, envia para a API e mostra o erro da regra se houver
function formulario(titulo, campos, aoEnviar, textoBotao) {
    const corpo = campos.map(c => {
        const obrigatorio = c.obrigatorio === false ? '' : 'required';
        const valor = c.valor == null ? '' : esc(String(c.valor));
        const id = 'campo-' + c.nome;
        let entrada;
        if (c.tipo === 'textarea') {
            entrada = `<textarea class="form-control" id="${id}" name="${c.nome}" rows="3" ${obrigatorio}>${valor}</textarea>`;
        } else if (c.tipo === 'select') {
            entrada = `<select class="form-select" id="${id}" name="${c.nome}">${c.opcoes.map(o => `<option>${o}</option>`).join('')}</select>`;
        } else {
            entrada = `<input class="form-control" id="${id}" name="${c.nome}" type="${c.tipo || 'text'}" value="${valor}"
                ${c.passo ? `step="${c.passo}"` : ''} ${obrigatorio}>`;
        }
        return `<div class="mb-3"><label class="form-label" for="${id}">${c.rotulo}</label>${entrada}
            ${c.ajuda ? `<div class="form-text">${c.ajuda}</div>` : ''}</div>`;
    }).join('');
    abrirModal(titulo, corpo, async function () {
        const valores = {};
        for (const c of campos) {
            valores[c.nome] = document.querySelector(`#modal-form [name=${c.nome}]`).value;
        }
        await aoEnviar(valores);
    }, textoBotao);
}

let acaoDoModal = null;
const modal = new bootstrap.Modal(document.getElementById('modal'));

function abrirModal(titulo, corpoHtml, aoConfirmar, textoBotao, largo) {
    document.getElementById('modal-titulo').textContent = titulo;
    document.getElementById('modal-corpo').innerHTML = corpoHtml;
    document.getElementById('modal-erro').classList.add('d-none');
    document.getElementById('modal-dialogo').classList.toggle('modal-lg', !!largo || !aoConfirmar);
    const botao = document.getElementById('modal-confirmar');
    botao.textContent = textoBotao || 'Salvar';
    botao.classList.toggle('d-none', !aoConfirmar);
    acaoDoModal = aoConfirmar;
    modal.show();
}

document.getElementById('modal-form').addEventListener('submit', async function (evento) {
    evento.preventDefault();
    if (!acaoDoModal) {
        return;
    }
    const erro = document.getElementById('modal-erro');
    try {
        await acaoDoModal();
        modal.hide();
        avisar('Operação realizada com sucesso', 'success');
        await recarregar();
    } catch (e) {
        // a regra de negocio recusou: a janela continua aberta com a mensagem da API
        erro.textContent = e.message;
        erro.classList.remove('d-none');
    }
});

function avisar(mensagem, tipo) {
    const id = 'aviso' + Date.now();
    document.getElementById('avisos-tela').insertAdjacentHTML('beforeend', `
        <div id="${id}" class="toast align-items-center text-bg-${tipo} border-0" role="alert">
            <div class="d-flex"><div class="toast-body">${esc(mensagem)}</div>
            <button type="button" class="btn-close btn-close-white me-2 m-auto" data-bs-dismiss="toast"></button></div>
        </div>`);
    new bootstrap.Toast(document.getElementById(id), {delay: 6000}).show();
}

function tabela(cabecalho, linhas, textoVazio) {
    if (linhas.length === 0) {
        return textoVazio ? vazio('inbox', textoVazio) : '';
    }
    return `<div class="card"><div class="table-responsive"><table class="table table-hover">
        <thead><tr>${cabecalho.map(c => `<th>${c}</th>`).join('')}</tr></thead>
        <tbody>${linhas.map(l => `<tr class="linha-filtravel">${l.map(c => `<td>${c}</td>`).join('')}</tr>`).join('')}</tbody>
        </table></div></div>`;
}

function tabelaPlano(atividades) {
    if (atividades.length === 0) {
        return '<p class="texto-pequeno mb-0">O plano de atividades ainda não foi cadastrado.</p>';
    }
    return `<div class="texto-pequeno mb-2">Versão ${atividades[0].versao}</div>` +
        tabela(['Atividade', 'Objetivo', 'Início', 'Fim'],
            atividades.map(a => [esc(a.descricao), esc(a.objetivo || ''), data(a.inicio), data(a.fim)]), '');
}

function cartaoNumero(icone, valor, rotulo) {
    return `<div class="col-sm-6 col-xl-4"><div class="card cartao-numero"><div class="card-body d-flex align-items-center gap-3">
        <div class="icone"><i class="bi bi-${icone}"></i></div>
        <div><div class="valor">${valor}</div><div class="rotulo">${rotulo}</div></div>
        </div></div></div>`;
}

function listaAvisos(avisos) {
    if (avisos.length === 0) {
        return '<p class="texto-pequeno mb-0">Nenhum aviso por enquanto.</p>';
    }
    return `<div class="lista-avisos">${avisos.map(a => `<div class="item"><i class="bi bi-bell"></i>
        <div><div>${esc(a.mensagem)}</div><div class="texto-pequeno">${data(a.data)}</div></div></div>`).join('')}</div>`;
}

function vazio(icone, texto) {
    return `<div class="card"><div class="vazio"><i class="bi bi-${icone}"></i>${texto}</div></div>`;
}

const CORES = {
    DIVULGADA: 'success', AGUARDANDO_REVISAO: 'warning', DEVOLVIDA: 'secondary', CANCELADA: 'danger', PREENCHIDA: 'primary',
    INSCRITO: 'info', EM_TRIAGEM: 'info', EM_ENTREVISTA: 'primary', SELECIONADO: 'success', NAO_SELECIONADO: 'danger',
    DESISTENTE: 'secondary', NAO_SOLICITADO: 'light', PENDENTE: 'warning', CONFIRMADO: 'success', RECUSADO: 'danger',
    ATIVO: 'success', PRORROGADO: 'primary', ENCERRADO: 'secondary', EFETIVADO: 'success',
    RH: 'primary', GESTOR: 'info', ESTUDANTE: 'success', COORDENADOR: 'warning'
};

function badge(texto) {
    if (!texto) {
        return '-';
    }
    return `<span class="badge text-bg-${CORES[texto] || 'secondary'}">${texto.replaceAll('_', ' ')}</span>`;
}

function nome(id) {
    if (id === usuario.id) {
        return 'Você';
    }
    return esc(nomes[id] || ('Usuário ' + id));
}

function data(texto) {
    if (!texto) {
        return '-';
    }
    const [ano, mes, dia] = texto.split('-');
    return `${dia}/${mes}/${ano}`;
}

function dataHora(texto) {
    return data(texto.slice(0, 10)) + ' ' + texto.slice(11, 16);
}

function filtrarLinhas(texto) {
    document.querySelectorAll('.linha-filtravel').forEach(l =>
        l.classList.toggle('d-none', !l.textContent.toLowerCase().includes(texto.toLowerCase())));
}

function filtrarCartoes(texto) {
    document.querySelectorAll('.cartao-filtravel').forEach(c =>
        c.classList.toggle('d-none', !c.textContent.toLowerCase().includes(texto.toLowerCase())));
}

// Evita que um texto digitado vire HTML na tela
function esc(texto) {
    return String(texto ?? '').replace(/[&<>"']/g, c => ({'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'}[c]));
}

// Se a pagina foi recarregada com alguem logado, volta direto para o sistema
if (usuario) {
    iniciarSistema().catch(sair);
}
