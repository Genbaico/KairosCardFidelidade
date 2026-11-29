'use strict';

const $ = s => document.querySelector(s);

const CARIMBOS_POR_CARTAO = 10;
const NIVEIS = ['Sabor', 'Tempero', 'Banquete', 'Lenda']; 
const INTERVALO_ATUALIZACAO_MS = 5000;

let cliente = null;     
let historico = [];     
let expandido = false; 
let segundosRestantes = 0;
let timerRenovarQr = null;

// ================= COMUNICAÇAO COM A API =================
async function api(url, opcoes = {}) {
  const resposta = await fetch(url, opcoes);

  if (resposta.status === 401 || resposta.status === 403) {
    window.location.href = 'login.html';
    throw new Error('Sessão expirada');
  }
  if (!resposta.ok) {
    let mensagem = `Erro ${resposta.status}`;
    try { mensagem = (await resposta.json()).message || mensagem; } catch (_) { }
    throw new Error(mensagem);
  }
  return resposta.json();
}

// ================= DADOS DO CLIENTE =================

async function carregarCliente() {
  const novo = await api('/api/clientes/me');

  const recebeuCarimbo = cliente !== null &&
    (novo.carimbos !== cliente.carimbos || novo.cartoesCompletos !== cliente.cartoesCompletos);
  const completouCartao = cliente !== null && novo.cartoesCompletos > cliente.cartoesCompletos;

  cliente = novo;
  renderCliente(recebeuCarimbo);

  if (recebeuCarimbo) {
    if (completouCartao) {
      abrirDialogo('Um almoço por nossa conta!',
        'Você completou as 10 visitas. Seu almoço grátis está liberado: é só avisar no caixa.');
    } else {
      toast('✓ Visita carimbada. Até o próximo sabor!');
    }
    await carregarHistorico();
    await gerarQr(); 
  }
}

function renderCliente(animarUltimo) {
  const carimbos = cliente.carimbos;
  const faltam = CARIMBOS_POR_CARTAO - carimbos;

  $('#nome-cliente').textContent = cliente.nome.split(' ')[0];
  $('#nivel-nome').textContent = NIVEIS[Math.min(cliente.nivel, NIVEIS.length) - 1];
  $('#cod-cliente').textContent = cliente.codCliente;

  $('.stamps').replaceChildren(...Array.from({ length: CARIMBOS_POR_CARTAO }, (_, i) => {
    const li = document.createElement('li');
    li.textContent = '⚒';
    li.className = i < carimbos ? 'filled' : '';
    if (animarUltimo && i === carimbos - 1) li.classList.add('new');
    li.setAttribute('aria-label', `Visita ${i + 1}: ${i < carimbos ? 'carimbada' : 'pendente'}`);
    return li;
  }));

  $('#visits').textContent = carimbos;
  $('#progress').value = carimbos;
  $('#progress-text').textContent = `${carimbos}/${CARIMBOS_POR_CARTAO}`;

  const palavra = faltam === 1 ? 'visita' : 'visitas';
  $('#remaining').innerHTML = `Faltam <b>${faltam} ${palavra}</b> para ganhar um almoço grátis`;

  const conquistas = cliente.cartoesCompletos > 0
    ? ` · ${cliente.cartoesCompletos} almoço(s) já conquistado(s)`
    : '';
  $('#reward-text').innerHTML = `Faltam <b>${faltam} ${palavra}</b>${conquistas}`;
}

// ================= HISTORICO =================

async function carregarHistorico() {
  historico = await api('/api/clientes/me/historico');
  renderHistorico();
}

function renderHistorico() {
  const lista = $('#history-list');

  if (historico.length === 0) {
    const li = document.createElement('li');
    li.innerHTML = '<b>☆</b><p>Nenhuma visita ainda<time>Seu primeiro carimbo aparece aqui</time></p><strong></strong>';
    lista.replaceChildren(li);
    $('#more').hidden = true;
    return;
  }

  const visiveis = expandido ? historico : historico.slice(0, 3);
  const formatar = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' });

  lista.replaceChildren(...visiveis.map(visita => {
    const li = document.createElement('li');
    li.innerHTML = `<b>✓</b><p>Visita realizada<time datetime="${visita.data}">${formatar.format(new Date(visita.data))}</time></p><strong>+10 pontos</strong>`;
    return li;
  }));

  $('#more').hidden = historico.length <= 3;
  $('#more').textContent = expandido ? 'Mostrar menos ↑' : 'Ver todo histórico →';
}

// ================= QRCODE =================

async function gerarQr() {
  const dados = await api('/api/clientes/me/qr', { method: 'POST' });
  desenharQr(dados.token);

  segundosRestantes = dados.validadeSegundos;
  clearTimeout(timerRenovarQr);
  timerRenovarQr = setTimeout(gerarQrSemQuebrar, (dados.validadeSegundos - 5) * 1000);
}

function gerarQrSemQuebrar() {
  gerarQr().catch(erro => toast(erro.message));
}

function desenharQr(texto) {
  const qr = qrcode(0, 'M');
  qr.addData(texto);
  qr.make();

  const n = qr.getModuleCount();
  const margem = 2;
  const tamanho = n + margem * 2;

  let caminho = '';
  for (let linha = 0; linha < n; linha++) {
    for (let coluna = 0; coluna < n; coluna++) {
      if (qr.isDark(linha, coluna)) {
        caminho += `M${coluna + margem} ${linha + margem}h1v1h-1z`;
      }
    }
  }

  const svg = $('#qr');
  svg.setAttribute('viewBox', `0 0 ${tamanho} ${tamanho}`);
  svg.innerHTML = `<rect width="${tamanho}" height="${tamanho}" fill="#fff"/><path d="${caminho}"/>`;
}

setInterval(() => {
  if (segundosRestantes > 0) segundosRestantes--;
  $('#qr-timer').textContent = `${segundosRestantes}s`;
}, 1000);

function ampliarQr() {
  abrirDialogo('Seu cartão Kairós',
    'Mostre este código no caixa. Ele muda a cada minuto e só vale uma vez.');
  const copia = $('#qr').cloneNode(true);
  copia.removeAttribute('id');
  copia.classList.add('modal-qr');
  $('#dialog-content').append(copia);
}

// ================= INTERFACE (diálogo, toast, botoes) =================

function abrirDialogo(titulo, texto) {
  $('#dialog-title').textContent = titulo;
  $('#dialog-content').textContent = texto;
  $('#dialog').showModal();
}

let timerToast;
function toast(texto) {
  $('.toast').textContent = texto;
  $('.toast').classList.add('show');
  clearTimeout(timerToast);
  timerToast = setTimeout(() => $('.toast').classList.remove('show'), 3500);
}

$('#confirm').addEventListener('click', () => $('#dialog').close());
$('.close').addEventListener('click', () => $('#dialog').close());
$('#qr-button').addEventListener('click', ampliarQr);
$('#stamp').addEventListener('click', ampliarQr);
$('#more').addEventListener('click', () => { expandido = !expandido; renderHistorico(); });
$('#how').addEventListener('click', () => abrirDialogo('Cada visita tem um sabor especial',
  'Mostre seu QR no caixa a cada visita. Com 10 carimbos você ganha um almoço grátis no buffet. Vale um carimbo por dia.'));

$('#sair').addEventListener('click', async evento => {
  evento.preventDefault();
  try { await fetch('/api/auth/logout', { method: 'POST' }); } catch (_) { }
  window.location.href = 'login.html';
});

document.querySelectorAll('nav a:not(#sair)').forEach(link => link.addEventListener('click', () => {
  document.querySelectorAll('nav a').forEach(a => a.classList.remove('active'));
  link.classList.add('active');
}));

// ================= INICIO =================

$('#date').textContent = new Intl.DateTimeFormat('pt-BR',
  { weekday: 'long', day: 'numeric', month: 'long' }).format(new Date());

(async () => {
  try {
    await carregarCliente();
    await carregarHistorico();
    await gerarQr();
  } catch (erro) {
    toast(erro.message);
  }

  setInterval(() => carregarCliente().catch(() => { }), INTERVALO_ATUALIZACAO_MS);
})();