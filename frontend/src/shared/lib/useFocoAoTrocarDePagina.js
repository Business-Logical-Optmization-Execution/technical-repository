import { useEffect, useRef } from 'react';
import { useLocation } from 'react-router-dom';

// Leva o foco ao título (h1) da página nova sempre que a rota muda.
//
// Por que existe: numa SPA a página não recarrega. O link clicado some, o foco
// cai no <body> e o leitor de tela fica mudo: a pessoa não sabe que a tela
// mudou nem onde está. Com o foco no h1, o leitor anuncia "Registrar entrada,
// título nível 1" e a navegação continua a partir do lugar certo.
// WCAG 2.4.3 (ordem do foco) e 4.1.3 (mensagens de status).
//
// refConteudo: ref do <main> que envolve as páginas (no LayoutAutenticado).
export function useFocoAoTrocarDePagina(refConteudo) {

    const { pathname } = useLocation();

    // Guarda o caminho anterior. Comparar caminhos (em vez de "é a primeira vez?")
    // funciona também no StrictMode, que roda os efeitos duas vezes em dev.
    const caminhoAnterior = useRef(pathname);

    useEffect(() => {
        // Primeira tela depois do login, ou só a query mudou (?q=, filtros): não mexe no foco.
        if (caminhoAnterior.current === pathname) {
            return;
        }

        caminhoAnterior.current = pathname;

        const conteudo = refConteudo.current;

        if (!conteudo) {
            return;
        }

        // A própria página já colocou o foco em algo dela (ex.: busca com foco
        // automático)? Então respeita a escolha da página.
        const focoAtual = document.activeElement;
        if (focoAtual !== conteudo && conteudo.contains(focoAtual)) {
            return;
        }

        // Todas as páginas têm um h1 (TituloPagina). Se faltar, usa o próprio <main>.
        const alvo = conteudo.querySelector('h1') ?? conteudo;

        // h1 e main não recebem foco por padrão. tabindex="-1" deixa o código focar,
        // mas não coloca o elemento na ordem do Tab.
        alvo.setAttribute('tabindex', '-1');
        alvo.focus();
    }, [pathname, refConteudo]);
}
