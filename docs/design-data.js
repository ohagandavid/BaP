'use strict';
// Values for docs/design.md that are read from the task files (src/main/resources/tasks/), so
// the design document always lists the projects and tasks the app really hands out:
//   {{projectsTable}}   the ten projects, one row each
//   {{taskTables}}      every project with its 20 tasks, for the appendix
//   {{tasks}}, {{tasksWithAnIdea}}, {{cards}}   counts
const fs = require('fs'), path = require('path');
const DIR = path.join(__dirname, '..', 'src/main/resources/tasks/beginner');
const read = file => fs.readFileSync(path.join(DIR, file), 'utf8');

// The same reading as bap.game.Blocks: blocks parted by blank lines, "key: value" lines, and a
// key with nothing after its colon takes the lines below it, as they are, up to the blank line.
function blocks(text) {
  const out = [];
  let block = null, open = null;
  for (const line of text.split('\n')) {
    if (!line.trim()) { block = null; open = null; continue; }
    if (!block) out.push(block = {});
    if (open) { block[open] = block[open] === undefined ? line : block[open] + '\n' + line; continue; }
    const colon = line.indexOf(':'), value = line.slice(colon + 1).trim();
    if (value) block[line.slice(0, colon).trim()] = value; else open = line.slice(0, colon).trim();
  }
  return out;
}

const projects = read('projects.txt').split('\n').map(l => l.trim()).filter(Boolean).map(file => {
  const all = blocks(read(file));
  return { ...all[0], tasks: all.slice(1) };
});
const NEEDS = { sum: 'a sum', variable: 'a variable', decision: 'an if', loop: 'a loop', while: 'a while loop',
  function: 'a function', list: 'a list', note: 'a note', remainder: 'a remainder' };
const capital = s => s[0].toUpperCase() + s.slice(1);
// In a task's words a star or a bar is just a character (names in `backticks` stay code).
const words = s => s.split('`').map((part, i) => i % 2 ? part.replace(/\|/g, '\\|') : part.replace(/\*/g, '\\*').replace(/\|/g, '\\|')).join('`');
const goal = lines => '`' + lines.split('\n').map(l => l.replace(/\|/g, '\\|')).join('<br>') + '`';
const tasks = projects.flatMap(p => p.tasks);

exports.tasks = tasks.length;
exports.tasksWithAnIdea = tasks.filter(t => t.needs).length;
exports.cards = blocks(read('cards/python.txt')).length;
exports.projectsTable = ['| # | Project | Who it is for | What it brings in |', '|---|---|---|---|',
  ...projects.map((p, i) => `| ${i + 1} | ${p.project} | ${capital(p.customer)} | ${capital(p.ideas)} |`)].join('\n');
exports.taskTables = projects.map((p, i) => [
  `### Project ${i + 1}: ${p.project}`,
  '',
  `For ${p.customer}. ${words(p.brief)}`,
  '',
  `Table: ${p.project}: the ${p.tasks.length} tasks {0.8,2.3,5.5,6.6,2.0}`,
  '| # | Task | What the boss asks | Goal | Must use |',
  '|---|---|---|---|---|',
  ...p.tasks.map((t, n) => `| ${n + 1} | ${words(t.task)} | ${words(t.ask)} | ${goal(t.goal)} | ${(t.needs || '').split(/\s+/).filter(Boolean).map(k => NEEDS[k]).join(', ')} |`),
].join('\n')).join('\n\n');
