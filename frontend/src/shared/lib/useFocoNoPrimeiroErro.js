import { useCallback, useEffect, useRef, useState } from 'react';

// Leva o foco ao primeiro campo com erro depois que o formulário é recusado.
//
// Por que existe: quem usa leitor de tela não vê a mensagem vermelha aparecer.
// Ao receber o foco, o leitor lê o rótulo, "inválido" (aria-invalid) e a
// mensagem de erro ligada ao campo (aria-describedby, feito pelo CampoTexto).
// WCAG 3.3.1 (identificação do erro) e 4.1.3 (mensagens de status).
//
// Uso:
//   const { refFormulario, focarPrimeiroErro } = useFocoNoPrimeiroErro();
//   <form ref={refFormulario} ...>
//   setErros(encontrados); focarPrimeiroErro();
//
// Por que não chamar .focus() direto no aoEnviar: no momento do setErros o
// React ainda não desenhou os erros na tela, então ainda não existe nenhum
// aria-invalid para achar. Aqui o pedido vira um estado; o useEffect só roda
// depois que o React desenhou esse render, quando os campos já estão marcados.
// Funciona igual nos erros do back, que chegam depois de um await.
export function useFocoNoPrimeiroErro() {

    const refFormulario = useRef(null);
    const [pedido, setPedido] = useState(0);

    useEffect(() => {
        if (pedido === 0) {
            return;
        }

        const campo = refFormulario.current?.querySelector('[aria-invalid="true"]');

        if (!campo) {
            return;
        }

        // Se o foco já está nesse campo (ex.: Enter dentro do próprio campo vazio),
        // o leitor de tela não fala nada de novo. Tirar e devolver o foco faz o
        // leitor ler de novo o campo, agora com a mensagem de erro.
        if (campo === document.activeElement) {
            campo.blur();
        }

        campo.focus();
    }, [pedido]);

    // useCallback: a função fica a mesma entre renders e pode ser passada para outros hooks.
    const focarPrimeiroErro = useCallback(() => setPedido((atual) => atual + 1), []);

    return { refFormulario, focarPrimeiroErro };
}
