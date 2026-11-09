'use strict';
const form = document.querySelector('#login-form');
const password = document.querySelector('#password');
document.querySelector('#toggle-password').addEventListener('click', (event) => {
  const visible = password.type === 'text';
  password.type = visible ? 'password' : 'text';
  event.currentTarget.textContent = visible ? 'Mostrar' : 'Ocultar';
  event.currentTarget.setAttribute('aria-label', visible ? 'Mostrar senha' : 'Ocultar senha');
});
form.addEventListener('submit', (event) => {
  event.preventDefault();
  document.querySelector('#login-notice').textContent = 'Login demonstrativo: nenhuma credencial foi validada. Use o link abaixo para visualizar o dashboard.';
});
