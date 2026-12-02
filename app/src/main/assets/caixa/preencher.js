// O "Preenchimento rápido" do menu do app (desde a 0.45): põe o CPF e a senha guardados no celular nos campos da tela de
// entrar do site da Caixa. Só preenche: tocar em entrar continua com a pessoa. Devolve os campos preenchidos ("cpf,senha",
// "cpf", "senha" ou "").
function (cpf, senha) {
  function estilo(el) { try { return window.getComputedStyle(el); } catch (e) { return null; } }
  function visivel(el) {
    var cs = estilo(el);
    if (!cs || cs.display === 'none' || cs.visibility === 'hidden') return false;
    var r = el.getBoundingClientRect();
    return r.width > 0 && r.height > 0;
  }
  // Os campos da página, dos shadow roots e dos quadros do mesmo site.
  function campos(raiz, lista, fundo) {
    if (fundo > 4) return lista;
    var els;
    try { els = raiz.querySelectorAll('input, iframe, *'); } catch (e) { return lista; }
    for (var i = 0; i < els.length; i++) {
      var el = els[i], tag = String(el.tagName || '').toLowerCase();
      if (tag === 'input') lista.push(el);
      else if (tag === 'iframe') { try { if (el.contentDocument) campos(el.contentDocument, lista, fundo + 1); } catch (e) {} }
      if (el.shadowRoot) campos(el.shadowRoot, lista, fundo + 1);
    }
    return lista;
  }
  function rotulos(el) {
    var t = [el.id, el.name, el.getAttribute('placeholder'), el.getAttribute('aria-label'), el.getAttribute('autocomplete'),
      el.getAttribute('formcontrolname'), el.getAttribute('data-testid')];
    try { if (el.labels) for (var i = 0; i < el.labels.length; i++) t.push(el.labels[i].textContent); } catch (e) {}
    return t.join(' ');
  }
  // Escreve como se fosse digitado: o valor pelo setter nativo (para o Angular e o React verem) e os eventos.
  function escrever(el, valor) {
    try { el.focus(); } catch (e) {}
    var d = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value');
    try { if (d && d.set) d.set.call(el, valor); else el.value = valor; } catch (e) { el.value = valor; }
    ['input', 'change'].forEach(function (t) { try { el.dispatchEvent(new Event(t, { bubbles: true })); } catch (e) {} });
    try { el.dispatchEvent(new KeyboardEvent('keyup', { bubbles: true })); } catch (e) {}
    try { el.blur(); } catch (e) {}
  }
  var lista = campos(document, [], 0).filter(function (el) {
    var tipo = String(el.type || 'text').toLowerCase();
    return visivel(el) && !el.disabled && !el.readOnly && /^(text|tel|number|email|password|search)$/.test(tipo);
  });
  var feitos = [];
  var campoSenha = null;
  for (var i = 0; i < lista.length; i++) if (String(lista[i].type).toLowerCase() === 'password') { campoSenha = lista[i]; break; }
  var outros = lista.filter(function (el) { return String(el.type).toLowerCase() !== 'password'; });
  var campoCpf = null;
  for (var j = 0; j < outros.length && !campoCpf; j++) if (/cpf/i.test(rotulos(outros[j]))) campoCpf = outros[j];
  for (var k = 0; k < outros.length && !campoCpf; k++) if (/user|usu[aá]rio|login|documento/i.test(rotulos(outros[k]))) campoCpf = outros[k];
  for (var n = 0; n < outros.length && !campoCpf; n++) {
    var t = String(outros[n].type).toLowerCase(), max = outros[n].maxLength;
    if (t === 'tel' || t === 'number' || max === 11 || max === 14) campoCpf = outros[n];
  }
  // Na tela só da senha, um campo de texto qualquer não é o do CPF.
  if (!campoCpf && !campoSenha && outros.length === 1) campoCpf = outros[0];
  if (campoCpf && cpf) { escrever(campoCpf, cpf); feitos.push('cpf'); }
  if (campoSenha && senha) { escrever(campoSenha, senha); feitos.push('senha'); }
  return feitos.join(',');
}
