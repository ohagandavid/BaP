'use strict';
// Rainbow code colouring: each kind of word gets its own colour, and brackets take a new
// colour at each depth, so a child can see which bracket closes which.
const Colours = (() => {
  const KEYWORDS = {
    PYTHON: ['print', 'input', 'if', 'elif', 'else', 'for', 'while', 'in', 'def', 'return', 'and', 'or', 'not', 'True', 'False', 'None'],
    BASIC: ['PRINT', 'INPUT', 'LET', 'IF', 'THEN', 'ELSE', 'FOR', 'TO', 'NEXT', 'GOTO', 'GOSUB', 'RETURN', 'END', 'AND', 'OR', 'NOT'],
    JAVA: ['System', 'out', 'println', 'print', 'public', 'class', 'static', 'void', 'int', 'String', 'if', 'else', 'for', 'while', 'return', 'new', 'true', 'false'],
    LISP: ['princ', 'print', 'defun', 'let', 'if', 'cond', 'loop', 'setq', 'list', 'car', 'cdr', 't', 'nil'],
  };
  const OPEN = '([{', CLOSE = ')]}';
  const DEPTHS = 4;
  // One token at a time: a string, a number, a word, a bracket, spaces, or anything else.
  const TOKEN = /("(?:[^"\\\n]|\\.)*"?|'(?:[^'\\\n]|\\.)*'?)|(\d+(?:\.\d+)?)|([A-Za-z_][A-Za-z0-9_]*)|([()[\]{}])|(\s+)|(.)/g;

  const span = (cls, text) => {
    const s = document.createElement('span');
    s.className = cls;
    s.textContent = text; // never innerHTML: this is what the child typed
    return s;
  };

  /** Fills the element with the code, coloured for the language. */
  function paint(element, code, language) {
    const words = new Set(KEYWORDS[language] || []);
    const out = document.createDocumentFragment();
    let depth = 0;
    for (const m of code.matchAll(TOKEN)) {
      const [text, str, num, word, bracket, space] = m;
      if (str) out.append(span('tok-string', text));
      else if (num) out.append(span('tok-number', text));
      else if (word) out.append(span(words.has(word) ? 'tok-keyword' : 'tok-name', text));
      else if (bracket && OPEN.includes(bracket)) out.append(span(`tok-bracket depth-${depth++ % DEPTHS}`, text));
      else if (bracket && CLOSE.includes(bracket)) { depth = Math.max(0, depth - 1); out.append(span(`tok-bracket depth-${depth % DEPTHS}`, text)); }
      else if (space) out.append(document.createTextNode(text));
      else out.append(span('tok-symbol', text));
    }
    // A last newline needs something after it, or the coloured copy is a line short of the box.
    out.append(document.createTextNode('\n'));
    element.replaceChildren(out);
  }

  return { paint };
})();
