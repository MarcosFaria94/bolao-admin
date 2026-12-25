// O "Preenchimento automático" (desde a 0.46; na 0.45, o "Preenchimento rápido", por um toque no menu): na tela de entrar da
// Caixa ("Informe seu CPF...", depois "Informe sua senha:"), o app põe o CPF e a senha guardados no celular. Só preenche:
// tocar em "Próximo" e em "Entrar" continua com a pessoa.
//
// O app chama duas vezes: primeiro sem nada (cpf e senha null), só para saber o que falta, e depois com o que falta. Assim o
// CPF e a senha só chegam à página quando ela é mesmo a tela de entrar da Caixa e tem o campo vazio. Devolve:
// - 'fora': não é a tela de entrar da Caixa;
// - 'recusado': a tela diz que o CPF ou a senha não valem (o app não insiste: errar várias vezes bloqueia a conta);
// - 'cpf', 'senha', 'cpf,senha': os campos vazios (na primeira chamada) ou os que preencheu (na segunda);
// - '': nada a fazer agora (já está preenchido, ou a pessoa apagou para digitar outro).
function (cpf, senha) {
  if (location.protocol !== 'https:' || !/(^|\.)caixa\.gov\.br$/i.test(location.hostname)) return 'fora';
  function estilo(el) { try { return window.getComputedStyle(el); } catch (e) { return null; } }
  function visivel(el) {
    var cs = estilo(el);
    if (!cs || cs.display === 'none' || cs.visibility === 'hidden') return false;
    var r = el.getBoundingClientRect();
    return r.width > 0 && r.height > 0;
  }
  // Os campos da página e dos shadow roots.
  function campos(raiz, lista) {
    var els;
    try { els = raiz.querySelectorAll('*'); } catch (e) { return lista; }
    for (var i = 0; i < els.length; i++) {
      if (String(els[i].tagName || '').toLowerCase() === 'input') lista.push(els[i]);
      if (els[i].shadowRoot) campos(els[i].shadowRoot, lista);
    }
    return lista;
  }
  function rotulos(el) {
    var t = [el.id, el.name, el.getAttribute('placeholder'), el.getAttribute('aria-label'), el.getAttribute('autocomplete'), el.getAttribute('formcontrolname')];
    try { if (el.labels) for (var i = 0; i < el.labels.length; i++) t.push(el.labels[i].textContent); } catch (e) {}
    return t.join(' ');
  }
  // Escreve como se fosse digitado: o valor pelo setter nativo (para o Angular e o React verem) e os eventos.
  function escrever(el, valor) {
    try { el.focus({ preventScroll: true }); } catch (e) {}
    var d = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value');
    try { if (d && d.set) d.set.call(el, valor); else el.value = valor; } catch (e) { el.value = valor; }
    ['input', 'change'].forEach(function (t) { try { el.dispatchEvent(new Event(t, { bubbles: true })); } catch (e) {} });
    try { el.dispatchEvent(new KeyboardEvent('keyup', { bubbles: true })); } catch (e) {}
    try { el.blur(); } catch (e) {}
  }
  var texto = String((document.body && document.body.innerText) || '').slice(0, 5000);
  // A tela de entrar: o que ela diz e, no máximo, os dois campos (o cadastro e o pagamento têm mais).
  var deEntrar = /login\s+caixa/i.test(texto) || /informe\s+(seu\s+cpf|sua\s+senha)/i.test(texto);
  var lista = campos(document, []).filter(function (el) {
    var tipo = String(el.type || 'text').toLowerCase();
    return visivel(el) && !el.disabled && !el.readOnly && /^(text|tel|number|password)$/.test(tipo);
  });
  if (!deEntrar || lista.length < 1 || lista.length > 2) return 'fora';
  if (/(senha|cpf|usu[aá]rio|credenciais|dados)[^.\n]{0,50}(inv[aá]lid|incorret|n[aã]o\s+confere|bloquead)/i.test(texto) ||
      /(inv[aá]lid|incorret)[^.\n]{0,20}(senha|cpf|usu[aá]rio)/i.test(texto)) return 'recusado';
  var campoSenha = lista.filter(function (el) { return String(el.type).toLowerCase() === 'password'; })[0] || null;
  var outros = lista.filter(function (el) { return String(el.type).toLowerCase() !== 'password'; });
  // A senha à mostra (o olho do site) vira um campo de texto: não é o do CPF.
  var ehSenha = function (el) { return /senha|password/i.test(rotulos(el)); };
  var campoCpf = outros.filter(function (el) { return !ehSenha(el) && /cpf|user|usu[aá]rio|login/i.test(rotulos(el)); })[0] ||
    (/informe\s+seu\s+cpf/i.test(texto) ? outros.filter(function (el) { return !ehSenha(el); })[0] : null) || null;
  // Cada campo só uma vez em cada página: quem apaga para digitar outro não briga com o app.
  var feitos = window.__bolaoPreenchidos || (window.__bolaoPreenchidos = {});
  var agora = [];
  function cuidar(nome, el, valor) {
    if (!el || el.value || feitos[nome]) return;
    if (cpf === null && senha === null) { agora.push(nome); return; }
    if (!valor) return;
    escrever(el, valor);
    feitos[nome] = true;
    agora.push(nome);
  }
  cuidar('cpf', campoCpf, cpf);
  cuidar('senha', campoSenha, senha);
  return agora.join(',');
}
