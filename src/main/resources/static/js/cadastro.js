'use strict';

const $ = s => document.querySelector(s);

const form = $('#cadastro-form');
const aviso = $('#cadastro-notice');
const botao = form.querySelector('button[type="submit"]');

// ================= MÁSCARA DO CPF (000.000.000-00) =================

$('#cpf').addEventListener('input', evento => {
  const d = evento.target.value.replace(/\D/g, '').slice(0, 11); // só dígitos
  let formatado = d;
  if (d.length > 9) formatado = `${d.slice(0, 3)}.${d.slice(3, 6)}.${d.slice(6, 9)}-${d.slice(9)}`;
  else if (d.length > 6) formatado = `${d.slice(0, 3)}.${d.slice(3, 6)}.${d.slice(6)}`;
  else if (d.length > 3) formatado = `${d.slice(0, 3)}.${d.slice(3)}`;
  evento.target.value = formatado;
});

// ================= MOSTRAR / OCULTAR SENHA =================

$('#toggle-password').addEventListener('click', () => {
  const campo = $('#senha');
  const mostrando = campo.type === 'text';
  campo.type = mostrando ? 'password' : 'text';
  $('#toggle-password').textContent = mostrando ? 'Mostrar' : 'Ocultar';
});

// ================= VALIDAÇÃO NO NAVEGADOR =================
function validar(dados, confirmar) {
  if (!dados.nome) return 'Informe seu nome.';
  if (dados.cpf.length !== 11) return 'O CPF precisa ter 11 dígitos.';
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(dados.email)) return 'Informe um e-mail válido.';
  if (dados.senha.length < 6) return 'A senha precisa ter pelo menos 6 caracteres.';
  if (dados.senha !== confirmar) return 'As senhas não conferem.';
  return null;
}

// ================= ENVIO =================

form.addEventListener('submit', async evento => {
  evento.preventDefault();
  aviso.textContent = '';

  const dados = {
    nome: $('#nome').value.trim(),
    cpf: $('#cpf').value.replace(/\D/g, ''),
    email: $('#email').value.trim(),
    senha: $('#senha').value
  };

  const erro = validar(dados, $('#confirmar').value);
  if (erro) {
    aviso.textContent = erro;
    return;
  }

  botao.disabled = true;

  try {
    const resposta = await fetch('/api/auth/cadastro', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(dados)
    });

    if (!resposta.ok) {
      aviso.textContent = await mensagemDeErro(resposta);
      return;
    }

    const login = await fetch('/api/auth/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email: dados.email, senha: dados.senha })
    });

    window.location.href = login.ok ? 'dashboardCliente.html' : 'login.html';

  } catch (_) {
    aviso.textContent = 'Sem conexão com o servidor.';
  } finally {
    botao.disabled = false;
  }
});

async function mensagemDeErro(resposta) {
  try {
    const corpo = await resposta.json();
    if (Array.isArray(corpo.errors) && corpo.errors.length > 0) {
      return corpo.errors.map(e => e.defaultMessage).join(' ');
    }
    if (corpo.message) return corpo.message;
  } catch (_) { }
  return 'Não foi possível criar a conta. Tente novamente.';
}