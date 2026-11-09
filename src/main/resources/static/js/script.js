'use strict';
const $ = s => document.querySelector(s);
const storage = 'kairos-visits';
let state = { visits: 7, extra: [] }, expanded = false, action = null;
try { const saved = JSON.parse(localStorage.getItem(storage)); if (saved && saved.visits >= 7 && saved.visits <= 10) state = saved; } catch (_) { }
const oldDates = ['2026-10-24', '2026-10-17', '2026-10-10', '2026-10-03', '2026-09-26', '2026-09-19', '2026-09-12'];
const date = value => new Intl.DateTimeFormat('pt-BR').format(new Date(`${value}T12:00:00`));
function render(fresh = false) {
  const left = 10 - state.visits;
  $('.stamps').replaceChildren(...Array.from({ length: 10 }, (_, i) => { const li = document.createElement('li'); li.textContent = '⚒'; li.className = i < state.visits ? 'filled' : ''; if (fresh && i === state.visits - 1) li.classList.add('new'); li.setAttribute('aria-label', `Visita ${i + 1}: ${i < state.visits ? 'carimbada' : 'pendente'}`); return li; }));
  $('#visits').textContent = state.visits; $('#progress').value = state.visits; $('#progress-text').textContent = `${state.visits}/10`;
  $('#remaining').innerHTML = left ? `Faltam <b>${left} ${left === 1 ? 'visita' : 'visitas'}</b> para ganhar um almoço grátis` : '<b>Seu almoço grátis está liberado!</b>';
  $('#reward-text').innerHTML = left ? `Faltam <b>${left} ${left === 1 ? 'visita' : 'visitas'}</b>` : '<b>Recompensa conquistada!</b>';
  $('#stamp').textContent = left ? '♙ Carimbar visita' : '♧ Ver recompensa';
  const all = [...state.extra].reverse().concat(oldDates); const shown = expanded ? all : all.slice(0, 3);
  $('#history-list').replaceChildren(...shown.map(day => { const li = document.createElement('li'); li.innerHTML = `<b>✓</b><p>Visita realizada<time datetime="${day}">${date(day)}</time></p><strong>+10 pontos</strong>`; return li; }));
  $('#more').textContent = expanded ? 'Mostrar menos ↑' : 'Ver todo histórico →';
}
function open(title, text, confirm) { $('#dialog-title').textContent = title; $('#dialog-content').textContent = text; action = confirm || null; $('#confirm').textContent = action ? 'Confirmar visita de demonstração' : 'Entendi'; $('#dialog').showModal(); }
let timer; function toast(text) { $('.toast').textContent = text; $('.toast').classList.add('show'); clearTimeout(timer); timer = setTimeout(() => $('.toast').classList.remove('show'), 3500); }
$('#stamp').addEventListener('click', () => { if (state.visits === 10) return open('Um almoço por nossa conta!', 'Você completou as 10 visitas nesta demonstração. A equipe do caixa pode validar e resgatar sua recompensa.'); open('Mais um momento no Kairós', 'Confirme para adicionar um carimbo demonstrativo ao cartão neste navegador.', () => { state.visits++; const now = new Date(); state.extra.push(`${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`); try { localStorage.setItem(storage, JSON.stringify(state)); } catch (_) { } render(true); toast(state.visits === 10 ? '🎉 Você conquistou seu almoço grátis!' : '✓ Visita carimbada. Até o próximo sabor!'); }); });
$('#confirm').addEventListener('click', () => { const fn = action; $('#dialog').close(); action = null; if (fn) fn(); }); $('.close').addEventListener('click', () => $('#dialog').close());
$('#more').addEventListener('click', () => { expanded = !expanded; render(); });
$('#how').addEventListener('click', () => open('Cada visita tem um sabor especial', 'Acumule 10 visitas para conquistar um almoço grátis no buffet. Esta tela é uma demonstração interativa.'));
document.querySelectorAll('nav a').forEach(link => link.addEventListener('click', () => { document.querySelectorAll('nav a').forEach(a => a.classList.remove('active')); link.classList.add('active'); }));
const ns = 'http://www.w3.org/2000/svg', svg = $('#qr'); function rect(x, y, w, fill = '#131513') { const r = document.createElementNS(ns, 'rect'); Object.entries({ x, y, width: w, height: w, fill }).forEach(([k, v]) => r.setAttribute(k, v)); svg.append(r) } rect(0, 0, 29, '#fff'); for (let y = 2; y < 27; y++)for (let x = 2; x < 27; x++) { const r = (x < 10 && y < 10) || (x > 18 && y < 10) || (x < 10 && y > 18); if (!r && (x * 17 + y * 31 + x * y * 7) % 11 < 5) rect(x, y, 1) } [[2, 2], [20, 2], [2, 20]].forEach(([x, y]) => { rect(x, y, 7); rect(x + 1, y + 1, 5, '#fff'); rect(x + 2, y + 2, 3) });
$('#qr-button').addEventListener('click', () => { open('Seu cartão Kairós', 'Cliente KR-0007. Este código é ilustrativo e não realiza leitura ou validação no caixa.'); const copy = svg.cloneNode(true); copy.removeAttribute('id'); copy.classList.add('modal-qr'); $('#dialog-content').append(copy); });
$('#date').textContent = new Intl.DateTimeFormat('pt-BR', { weekday: 'long', day: 'numeric', month: 'long' }).format(new Date()); render();
