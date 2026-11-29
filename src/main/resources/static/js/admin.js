'use strict';

const $ = s => document.querySelector(s);

const CARIMBOS_POR_CARTAO = 10;
const PAUSA_APOS_LEITURA_MS = 3000;     
const INTERVALO_RESUMO_MS = 30000;      

const video = $('#camera');
const canvas = document.createElement('canvas'); 
const ctx = canvas.getContext('2d', { willReadFrequently: true });

let stream = null;        
let lendo = false;        
let processando = false;  
let ultimoToken = null;   
let pausaAte = 0;         

// ================= CÂMERA =================

async function ligarCamera() {
  if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
    status('Câmera indisponível aqui (precisa de https ou localhost). Use o campo abaixo.');
    return;
  }

  try {
    stream = await navigator.mediaDevices.getUserMedia({
      video: { facingMode: 'environment' }, 
      audio: false
    });
    video.srcObject = stream;
    await video.play();

    lendo = true;
    $('#btn-camera').textContent = 'Desligar câmera';
    status('Aponte para o QR do cliente');
    requestAnimationFrame(lerQuadro);
  } catch (erro) {
    status(erro.name === 'NotAllowedError'
      ? 'Permissão da câmera negada pelo navegador.'
      : 'Não foi possível abrir a câmera.');
  }
}

function desligarCamera() {
  lendo = false;
  if (stream) stream.getTracks().forEach(trilha => trilha.stop());
  stream = null;
  video.srcObject = null;
  $('#btn-camera').textContent = 'Ligar câmera';
  status('Câmera desligada');
}

function lerQuadro() {
  if (!lendo) return;

  const podeLer = video.readyState === video.HAVE_ENOUGH_DATA
    && !processando
    && Date.now() > pausaAte;

  if (podeLer) {
    canvas.width = video.videoWidth;
    canvas.height = video.videoHeight;
    ctx.drawImage(video, 0, 0, canvas.width, canvas.height);

    const imagem = ctx.getImageData(0, 0, canvas.width, canvas.height);
    const codigo = jsQR(imagem.data, imagem.width, imagem.height, {
      inversionAttempts: 'dontInvert'
    });

    if (codigo && codigo.data && codigo.data !== ultimoToken) {
      ultimoToken = codigo.data;
      carimbar(codigo.data);
    }
  }

  requestAnimationFrame(lerQuadro);
}

// ================= API: CARIMBO =================

async function carimbar(token) {
  processando = true;
  status('Validando...');

  try {
    const resposta = await fetch('/api/admin/carimbos', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ token: token.trim() })
    });

    if (resposta.status === 401 || resposta.status === 403) {
      window.location.href = 'login.html';
      return;
    }

    const dados = await resposta.json().catch(() => ({}));

    if (resposta.ok) {
      mostrarSucesso(dados);
      carregarResumo().catch(() => { }); 
    } else {
      mostrarErro(dados.message || `Erro ${resposta.status}`);
    }
  } catch (_) {
    mostrarErro('Sem conexão com o servidor.');
  } finally {
    processando = false;
    pausaAte = Date.now() + PAUSA_APOS_LEITURA_MS;
    if (lendo) status('Aponte para o próximo QR');
  }
}

// ================= API: RESUMO GERENCIAL =================

async function carregarResumo() {
  const resposta = await fetch('/api/admin/resumo');

  if (resposta.status === 401 || resposta.status === 403) {
    window.location.href = 'login.html';
    return;
  }
  if (!resposta.ok) throw new Error(`Erro ${resposta.status}`);

  const resumo = await resposta.json();

  $('#r-clientes').textContent = resumo.totalClientes;
  $('#r-hoje').textContent = resumo.visitasHoje;
  $('#r-total').textContent = resumo.totalVisitas;
  $('#r-cartoes').textContent = resumo.cartoesCompletos;

  renderAtendimentos(resumo.ultimasVisitas);
}

function renderAtendimentos(visitas) {
  const lista = $('#lista-atendimentos');

  if (visitas.length === 0) {
    const li = document.createElement('li');
    li.innerHTML = '<b>☆</b><p>Nenhum atendimento ainda<time>Os carimbos aparecem aqui</time></p><strong></strong>';
    lista.replaceChildren(li);
    return;
  }

  const formatar = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' });

  lista.replaceChildren(...visitas.map(v => {
    const li = document.createElement('li');

    const icone = document.createElement('b');
    icone.textContent = '✓';

    const texto = document.createElement('p');
    texto.textContent = `${v.nomeCliente} · ${v.codCliente}`;
    const quando = document.createElement('time');
    quando.dateTime = v.data;
    quando.textContent = `${formatar.format(new Date(v.data))} · por ${v.adminEmail}`;
    texto.append(quando);

    const selo = document.createElement('strong');
    selo.textContent = '+1 carimbo';

    li.append(icone, texto, selo);
    return li;
  }));
}

// ================= RESULTADO NA TELA =================

function mostrarSucesso(dados) {
  const cheios = dados.completouCartao ? CARIMBOS_POR_CARTAO : dados.carimbos;

  $('#resultado').classList.remove('erro');
  $('#res-carimbos').textContent = cheios;
  $('#res-nome').textContent = `${dados.nomeCliente} · ${dados.codCliente}`;
  $('#res-mensagem').textContent = dados.completouCartao
    ? `${dados.mensagem} Entregue o almoço grátis.`
    : dados.mensagem;

  renderCarimbos(cheios);
  piscarResultado();
  toast(dados.completouCartao ? `🎉 ${dados.mensagem}` : `✓ ${dados.mensagem}`);
}

function mostrarErro(mensagem) {
  $('#resultado').classList.add('erro');
  $('#res-carimbos').textContent = '–';
  $('#res-nome').textContent = 'Leitura recusada';
  $('#res-mensagem').textContent = mensagem;

  renderCarimbos(0);
  piscarResultado();
  toast(mensagem, true);
}

function renderCarimbos(quantidade) {
  $('.stamps').replaceChildren(...Array.from({ length: CARIMBOS_POR_CARTAO }, (_, i) => {
    const li = document.createElement('li');
    li.textContent = '⚒';
    li.className = i < quantidade ? 'filled' : '';
    if (i === quantidade - 1) li.classList.add('new');
    return li;
  }));
}

function piscarResultado() {
  const cartao = $('#resultado');
  cartao.classList.remove('novo');
  void cartao.offsetWidth;
  cartao.classList.add('novo');
}

// ================= INTERFACE =================

function status(texto) {
  $('#camera-status').textContent = texto;
}

let timerToast;
function toast(texto, erro = false) {
  const t = $('.toast');
  t.textContent = texto;
  t.classList.toggle('erro', erro);
  t.classList.add('show');
  clearTimeout(timerToast);
  timerToast = setTimeout(() => t.classList.remove('show'), 3500);
}

$('#btn-camera').addEventListener('click', () => (lendo ? desligarCamera() : ligarCamera()));

$('#form-manual').addEventListener('submit', evento => {
  evento.preventDefault();
  const campo = $('#token-manual');
  const token = campo.value.trim();
  if (!token || processando) return;
  ultimoToken = token;
  carimbar(token);
  campo.value = '';
});

$('#atualizar').addEventListener('click', () => {
  carregarResumo()
    .then(() => toast('Resumo atualizado'))
    .catch(() => toast('Não foi possível atualizar o resumo', true));
});

$('#sair').addEventListener('click', async evento => {
  evento.preventDefault();
  desligarCamera();
  try { await fetch('/api/auth/logout', { method: 'POST' }); } catch (_) { }
  window.location.href = 'login.html';
});

document.querySelectorAll('nav a:not(#sair)').forEach(link => link.addEventListener('click', () => {
  document.querySelectorAll('nav a').forEach(a => a.classList.remove('active'));
  link.classList.add('active');
}));

window.addEventListener('pagehide', desligarCamera);

// ================= INÍCIO =================

$('#date').textContent = new Intl.DateTimeFormat('pt-BR',
  { weekday: 'long', day: 'numeric', month: 'long' }).format(new Date());

renderCarimbos(0);

carregarResumo().catch(() => toast('Não foi possível carregar o resumo', true));
setInterval(() => carregarResumo().catch(() => { }), INTERVALO_RESUMO_MS);