const form = document.getElementById('login-form');
const emailInput = document.getElementById('email');
const senhaInput = document.getElementById('password');
const botaoMostrar = document.getElementById('toggle-password');
const aviso = document.getElementById('login-notice');
const botaoEntrar = form.querySelector('button[type="submit"]');

botaoMostrar.addEventListener('click', () => {
  const estaMostrando = senhaInput.type === 'text';
  senhaInput.type = estaMostrando ? 'password' : 'text';
  botaoMostrar.textContent = estaMostrando ? 'Mostrar' : 'Ocultar';
  botaoMostrar.setAttribute('aria-label', estaMostrando ? 'Mostrar senha' : 'Ocultar senha');
});

form.addEventListener('submit', async (evento) => {
  evento.preventDefault(); 

  aviso.textContent = '';
  botaoEntrar.disabled = true; 

  try {
    const resposta = await fetch('/api/auth/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        email: emailInput.value,
        senha: senhaInput.value
      })
    });

    if (resposta.ok) {
      const dados = await resposta.json();
      window.location.href = dados.perfil === 'ADMIN'
        ? 'dashboardAdmin.html'
        : 'dashboardCliente.html';
      return;
    }

    aviso.textContent = resposta.status === 401
      ? 'E-mail ou senha inválidos.'
      : 'Não foi possível entrar. Tente novamente.';

  } catch (erro) {
    aviso.textContent = 'Sem conexão com o servidor.';
  } finally {
    botaoEntrar.disabled = false;
  }
});