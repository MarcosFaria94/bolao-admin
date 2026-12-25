// O que o app põe na página da Loteria: só um aviso, a cada toque, se a página está no alto (window.BolaoPagina.toque(noTopo)).
// Só assim puxar para baixo abre o Painel de Jogos (no meio da página, puxar para baixo rola o site).
//
// Até a 0.45 este arquivo era o cookies.js, que também desenhava o cadeado dentro da página, copiando ao vivo o ícone dos
// cookies do site. Era a causa de o cadeado sumir e mudar de tamanho: o ícone animado, esmaecido ou trocado por outro
// elemento do site passava o tamanho e a transparência dele para o cadeado (de 15 a 79 px, até invisível). Desde a 0.46 o
// cadeado é só do app, por cima da página, com tamanho e lugar fixos (BotaoDoCadeado, na CaixaTela.kt).
(function () {
  if (window.__bolaoPagina) return 'ok';
  window.__bolaoPagina = true;
  function estilo(el) { try { return window.getComputedStyle(el); } catch (e) { return null; } }
  // A página (e as partes roláveis em volta do dedo) está no alto?
  function noTopo(alvo) {
    var y = window.scrollY || document.documentElement.scrollTop || (document.body && document.body.scrollTop) || 0;
    if (y > 2) return false;
    for (var x = alvo, i = 0; x && x.nodeType === 1 && i < 40; i++) {
      if (x.scrollTop > 2) {
        var cs = estilo(x);
        if (cs && /(auto|scroll|overlay)/.test(cs.overflowY)) return false;
      }
      x = x.parentElement || (x.getRootNode && x.getRootNode().host) || null;
    }
    return true;
  }
  document.addEventListener('touchstart', function (ev) {
    try { window.BolaoPagina.toque(noTopo(ev.target)); } catch (e) {}
  }, { capture: true, passive: true });
  return 'ok';
})()
