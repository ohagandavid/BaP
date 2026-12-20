'use strict';
// Build a Programmer's page: the API key set-up, the sign-up, and the player's office.
// The server says which to show (GET /api/state); every text from a player goes in by
// textContent, never innerHTML.
const $ = (id) => document.getElementById(id);
const FIRST_NAME = /^\p{L}+(?:['-]\p{L}+)*$/u;
let language = 'PYTHON';

async function ask(method, path, form) {
  const options = { method, headers: {} };
  if (form) {
    options.headers['Content-Type'] = 'application/x-www-form-urlencoded';
    options.body = new URLSearchParams(form).toString();
  }
  const response = await fetch(path, options);
  return { ok: response.ok, body: await response.json() };
}

function show(screen) {
  for (const id of ['setup', 'signup', 'office']) $(id).hidden = id !== screen;
  document.body.dataset.screen = screen; // says the page is drawn, for whoever is waiting on it
}

function render(state) {
  if (!state.hasKey) { show('setup'); $('key').focus(); return; }
  if (!state.player) { renderSignup(state.languages); return; }
  renderOffice(state.player, state.office);
}

function renderSignup(languages) {
  const box = $('languages');
  if (!box.querySelector('input')) {
    for (const l of languages) {
      const label = document.createElement('label');
      label.className = 'choice';
      const radio = document.createElement('input');
      radio.type = 'radio';
      radio.name = 'language';
      radio.value = l.value;
      radio.checked = l.value === 'PYTHON';
      label.append(radio, ' ' + l.label);
      box.append(label);
    }
  }
  show('signup');
  $('first-name').focus();
}

function say(text) {
  const li = document.createElement('li');
  li.className = 'boss';
  const who = document.createElement('strong');
  who.textContent = 'Boss: ';
  li.append(who, text);
  $('chat').append(li);
  li.scrollIntoView({ block: 'end' });
}

function renderOffice(player, office) {
  language = player.language;
  document.title = `${player.company} · Build a Programmer`;
  $('company-name').textContent = player.company;
  $('badge').textContent = `${player.firstName} · ${player.languageLabel}`;
  $('task-text').textContent = office.task;
  $('task-hint').textContent = office.hint || '';
  $('task-hint').hidden = !office.hint;
  markDone(office.done);
  const sheet = $('cheat-sheet');
  sheet.replaceChildren();
  for (const entry of office.cheatSheet) {
    const card = document.createElement('article');
    card.className = 'sheet-card';
    const title = document.createElement('h3');
    title.textContent = entry.title;
    const how = document.createElement('p');
    how.textContent = entry.how;
    const example = document.createElement('pre');
    Colours.paint(example, entry.example, language);
    card.append(title, how, example);
    sheet.append(card);
  }
  $('chat').replaceChildren();
  say(office.greeting);
  $('help').onclick = () => say(office.helpLine);
  Colours.paint($('code-colours'), $('code').value, language);
  show('office');
}

function markDone(done) {
  $('task-done').hidden = !done;
  document.querySelector('.task').classList.toggle('finished', done);
}

async function run() {
  $('run').disabled = true;
  $('running').hidden = false;
  try {
    const answer = await ask('POST', 'api/run', { code: $('code').value });
    if (!answer.ok) { say(answer.body.error); return; }
    const r = answer.body;
    $('output').textContent = r.output;
    $('problem').textContent = r.problem || '';
    $('problem').hidden = !r.problem;
    markDone(r.done);
    say(r.boss);
  } finally {
    $('run').disabled = false;
    $('running').hidden = true;
  }
}

function nameProblem(name) {
  const n = name.trim();
  if (!n || FIRST_NAME.test(n)) return '';
  return 'Just your first name, please: one word, like Sam.';
}

$('first-name').addEventListener('input', (e) => { $('name-error').textContent = nameProblem(e.target.value); });

$('key-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const answer = await ask('POST', 'api/key', { key: $('key').value });
  $('key').value = ''; // the key leaves the page once sent, whatever the answer
  if (!answer.ok) { $('key-error').textContent = answer.body.error; return; }
  $('key-error').textContent = '';
  render((await ask('GET', 'api/state')).body);
});

$('signup-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const problem = nameProblem($('first-name').value);
  $('name-error').textContent = problem;
  if (problem) return;
  const form = new FormData(e.target);
  const answer = await ask('POST', 'api/player', form);
  if (!answer.ok) { $('signup-error').textContent = answer.body.error; return; }
  render(answer.body);
});

$('run').addEventListener('click', run);
$('code').addEventListener('input', (e) => Colours.paint($('code-colours'), e.target.value, language));
// The coloured copy scrolls with the box the child types in.
$('code').addEventListener('scroll', (e) => {
  $('code-colours').scrollTop = e.target.scrollTop;
  $('code-colours').scrollLeft = e.target.scrollLeft;
});
// Tab types two spaces instead of leaving the code box.
$('code').addEventListener('keydown', (e) => {
  if (e.key !== 'Tab' || e.shiftKey) return;
  e.preventDefault();
  e.target.setRangeText('  ', e.target.selectionStart, e.target.selectionEnd, 'end');
  e.target.dispatchEvent(new Event('input'));
});

ask('GET', 'api/state').then((answer) => render(answer.body));
