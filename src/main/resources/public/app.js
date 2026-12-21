'use strict';
// Build a Programmer's page: the API key set-up, the sign-up, and the player's office.
// The server says which to show (GET /api/state); every text from a player goes in by
// textContent, never innerHTML.
const $ = (id) => document.getElementById(id);
const FIRST_NAME = /^\p{L}+(?:['-]\p{L}+)*$/u;
let language = 'PYTHON';
let lastRan = ''; // what the last run printed and what went wrong, for Help to show the boss
let shown = 0; // the task on the page, counted from 0: a run and a talk say which one they are about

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

function say(text, fromPlayer = false) {
  const li = document.createElement('li');
  li.className = fromPlayer ? 'player' : 'boss';
  const who = document.createElement('strong');
  who.textContent = fromPlayer ? 'You: ' : 'Boss: ';
  li.append(who, text);
  $('chat').append(li);
  li.scrollIntoView({ block: 'end' });
}

// Sends the boss a message (chat or Help): the player's words show at once, then, while
// Claude thinks, any quick line of the boss's, and last the boss's answer.
async function talk(path, form, mine, quick) {
  $('send').disabled = true;
  $('help').disabled = true;
  say(mine, true);
  if (quick) say(quick);
  try {
    const answer = await ask('POST', path, form);
    say(answer.ok ? answer.body.boss : answer.body.error);
  } finally {
    $('send').disabled = false;
    $('help').disabled = false;
  }
}

function renderOffice(player, office) {
  language = player.language;
  document.title = `${player.company} · Build a Programmer`;
  $('company-name').textContent = player.company;
  $('badge').textContent = `${player.firstName} · ${player.languageLabel}`;
  // The code they last ran is back in the box, unless they have typed something since the page opened.
  if (!$('code').value) $('code').value = player.code;
  Colours.paint($('code-colours'), $('code').value, language);
  renderTask(office);
  $('chat').replaceChildren();
  say(office.greeting);
  show('office');
}

// The words the boss asks with: a name in `backticks` is shown as code.
function writeAsk(element, text) {
  element.replaceChildren(...text.split('`').map((part, i) => {
    if (i % 2 === 0) return document.createTextNode(part);
    const code = document.createElement('code');
    code.textContent = part;
    return code;
  }));
}

function renderTask(office) {
  shown = office.index;
  $('task-where').textContent = office.where;
  $('task-title').textContent = office.title;
  writeAsk($('task-text'), office.ask);
  $('task-hint').textContent = office.hint || '';
  $('task-hint').hidden = !office.hint;
  $('goal').textContent = office.goal.join('\n');
  $('goal-box').hidden = office.finished;
  markDone(false);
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
    example.dataset.testid = 'card-code';
    Colours.paint(example, entry.example, language);
    card.append(title, how, example);
    sheet.append(card);
  }
  $('help').onclick = () => talk('api/help', { code: $('code').value, ran: lastRan, task: shown }, 'Help!', office.helpLine);
}

// A finished task shows its tick and offers the next one.
function markDone(done) {
  $('task-done').hidden = !done;
  $('next').hidden = !done;
  document.querySelector('.task').classList.toggle('finished', done);
}

// Next task: the task card, goal and cheat sheet change; the chat and the player's code stay.
async function next() {
  const state = (await ask('GET', 'api/state')).body;
  renderTask(state.office);
  $('output').textContent = '';
  $('problem').hidden = true;
  lastRan = '';
  if (state.office.news) say(state.office.news);
}

async function run() {
  $('run').disabled = true;
  $('running').hidden = false;
  try {
    const answer = await ask('POST', 'api/run', { code: $('code').value, task: shown });
    if (!answer.ok) { say(answer.body.error); return; }
    const r = answer.body;
    $('output').textContent = r.output;
    lastRan = [r.output, r.problem || ''].join('\n').trim();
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
$('next').addEventListener('click', next);
$('ask-form').addEventListener('submit', (e) => {
  e.preventDefault();
  const message = $('ask').value.trim();
  if (!message) return;
  $('ask').value = '';
  talk('api/chat', { message, task: shown }, message);
});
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
