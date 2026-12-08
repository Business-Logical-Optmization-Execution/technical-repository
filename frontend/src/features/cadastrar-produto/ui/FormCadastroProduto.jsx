import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { obterErrosDeCampo, obterMensagemErro } from '@/shared/api'
import { ROTAS } from '@/shared/config'
import { useFocoNoPrimeiroErro } from '@/shared/lib'
import { Botao, CampoAreaTexto, CampoTexto, Faixa, useToast } from '@/shared/ui'
import { FotoProduto } from '@/entities/produto'
import { useCadastrarProduto } from '../model/useCadastrarProduto'
import estilos from './FormCadastroProduto.module.css'

const CAMPOS_INICIAIS = {
    sku: '',
    nome: '',
    preco: '',
    descricao: '',
    marca: '',
    unidade: 'UN',
    localizacao: '',
    estoqueMinimo: '',
    fotoUrl: '',
    quantidadeInicial: '0',
};

const INTEIRO = /^\d+$/;
const DECIMAL = /^\d+([.,]\d+)?$/;

const CAMPOS_OPCIONAIS = ['descricao', 'marca', 'localizacao', 'fotoUrl'];

function validar(campos) {

    const erros = {};

    if (!campos.sku.trim()) {
        erros.sku = 'Informe o código.';
    }

    if (!campos.nome.trim()) {
        erros.nome = 'Informe o nome.';
    }

    if (campos.preco.trim() && !DECIMAL.test(campos.preco.trim())) {
        erros.preco = 'Use um número igual ou maior que zero.';
    }

    if (campos.estoqueMinimo.trim() && !INTEIRO.test(campos.estoqueMinimo.trim())) {
        erros.estoqueMinimo = 'Use um número inteiro igual ou maior que zero.';
    }

    if (campos.quantidadeInicial.trim() && !INTEIRO.test(campos.quantidadeInicial.trim())) {
        erros.quantidadeInicial = 'Use um número inteiro igual ou maior que zero.';
    }

    return erros;
}

function montarPayload(campos) {

    const payload = {
        sku: campos.sku.trim(),
        nome: campos.nome.trim(),
        unidade: campos.unidade.trim() || 'UN',
        quantidadeInicial: campos.quantidadeInicial.trim() ? Number(campos.quantidadeInicial) : 0,
    };

    if (campos.preco.trim()) {
        payload.preco = Number(campos.preco.replace(',', '.'));
    }

    if (campos.estoqueMinimo.trim()) {
        payload.estoqueMinimo = Number(campos.estoqueMinimo);
    }

    for (const campo of CAMPOS_OPCIONAIS) {
        const valor = campos[campo].trim();

        if (valor) {
            payload[campo] = valor;
        }
    }

    return payload;
}

export function FormCadastroProduto() {

    const [campos, setCampos] = useState(CAMPOS_INICIAIS);
    const [erros, setErros] = useState({});
    const [incerteza, setIncerteza] = useState(null);
    const [erroGeral, setErroGeral] = useState(null);

    const { cadastrar, enviando } = useCadastrarProduto();
    const toast = useToast();
    const navegar = useNavigate();
    // Recusou o envio? O foco vai ao primeiro campo com erro e o leitor de tela lê a mensagem.
    const { refFormulario, focarPrimeiroErro } = useFocoNoPrimeiroErro();

    function alterar(campo) {

        return (evento) => {
            setCampos({ ...campos, [campo]: evento.target.value });
            setErros({ ...erros, [campo]: undefined });
        };
    }

    async function aoEnviar(evento) {

        evento.preventDefault();

        setIncerteza(null);
        setErroGeral(null);

        const encontrados = validar(campos);
        setErros(encontrados);

        if (Object.keys(encontrados).length > 0) {
            focarPrimeiroErro();
            return;
        }

        try {
            const produto = await cadastrar(montarPayload(campos));

            // O 201 com aviso (PARCIAL) foi confirmado: abre o Detalhe e não
            // repete o cadastro. O F5 define a mesma regra para a movimentação.
            toast.sucesso(produto.aviso?.mensagem ?? 'Produto cadastrado.');
            navegar(ROTAS.produto(produto.id), { state: { de: ROTAS.inicio } });
        } catch (e) {
            const dados = e.response?.data;
            const errosDoBack = obterErrosDeCampo(e);

            if (Object.keys(errosDoBack).length > 0) {
                setErros(errosDoBack);
                focarPrimeiroErro();
                return;
            }

            if (e.response?.status === 409) {
                setErros({ sku: obterMensagemErro(e) });
                focarPrimeiroErro();
                return;
            }

            // Sem resposta ou 503 INCERTO: não se sabe se o Bling aplicou.
            if (!e.response || dados?.resultado === 'INCERTO') {
                setIncerteza({
                    mensagem: dados?.mensagem ?? 'Não foi possível confirmar se o produto foi cadastrado.',
                    sku: dados?.sku ?? campos.sku.trim(),
                });
                return;
            }

            setErroGeral(obterMensagemErro(e));
        }
    }

    return (
        <form ref={refFormulario} className={estilos.formulario} noValidate onSubmit={aoEnviar}>
            <div className={estilos.corpo}>
                <FotoProduto
                    produto={{ fotoUrl: campos.fotoUrl.trim(), nome: campos.nome.trim() }}
                    className={estilos.foto}
                />
                <div className={estilos.campos}>
                    <div className={estilos.inteiro}>
                        <CampoTexto
                            rotulo="Nome"
                            obrigatorio
                            caixaAlta={false}
                            value={campos.nome}
                            onChange={alterar('nome')}
                            erro={erros.nome}
                        />
                    </div>
                    <div className={estilos.terco}>
                        <CampoTexto
                            rotulo="Código"
                            obrigatorio
                            caixaAlta={false}
                            value={campos.sku}
                            onChange={alterar('sku')}
                            erro={erros.sku}
                        />
                    </div>
                    <div className={estilos.terco}>
                        <CampoTexto
                            rotulo="Preço"
                            caixaAlta={false}
                            inputMode="decimal"
                            value={campos.preco}
                            onChange={alterar('preco')}
                            erro={erros.preco}
                        />
                    </div>
                    <div className={estilos.terco}>
                        <CampoTexto
                            rotulo="Unidade"
                            caixaAlta={false}
                            value={campos.unidade}
                            onChange={alterar('unidade')}
                        />
                    </div>
                    <div className={estilos.inteiro}>
                        <CampoAreaTexto
                            rotulo="Descrição"
                            caixaAlta={false}
                            value={campos.descricao}
                            onChange={alterar('descricao')}
                        />
                    </div>
                    <div className={estilos.metade}>
                        <CampoTexto
                            rotulo="Marca"
                            caixaAlta={false}
                            value={campos.marca}
                            onChange={alterar('marca')}
                        />
                    </div>
                    <div className={estilos.metade}>
                        <CampoTexto
                            rotulo="Localização"
                            caixaAlta={false}
                            placeholder="Ex.: C3-P2"
                            value={campos.localizacao}
                            onChange={alterar('localizacao')}
                        />
                    </div>
                    <div className={estilos.metade}>
                        <CampoTexto
                            rotulo="Estoque mínimo"
                            caixaAlta={false}
                            inputMode="numeric"
                            ajuda="Deixe vazio para usar o padrão de Configurações."
                            value={campos.estoqueMinimo}
                            onChange={alterar('estoqueMinimo')}
                            erro={erros.estoqueMinimo}
                        />
                    </div>
                    <div className={estilos.metade}>
                        <CampoTexto
                            rotulo="Quantidade inicial"
                            caixaAlta={false}
                            inputMode="numeric"
                            ajuda="Se maior que zero, entra como saldo inicial no histórico."
                            value={campos.quantidadeInicial}
                            onChange={alterar('quantidadeInicial')}
                            erro={erros.quantidadeInicial}
                        />
                    </div>
                    <div className={estilos.inteiro}>
                        <CampoTexto
                            rotulo="URL da foto"
                            caixaAlta={false}
                            placeholder="https://..."
                            value={campos.fotoUrl}
                            onChange={alterar('fotoUrl')}
                        />
                    </div>
                </div>
            </div>

            {incerteza && (
                <Faixa variante="alerta" role="alert">
                    <p>
                        {incerteza.mensagem} Busque o código <strong>{incerteza.sku}</strong> na busca antes de cadastrar de novo.
                    </p>
                </Faixa>
            )}

            {erroGeral && (
                <Faixa variante="alerta" role="alert">
                    <p>{erroGeral}</p>
                </Faixa>
            )}

            <div className={estilos.acoes}>
                <Botao variante="secundario" como={Link} to={ROTAS.inicio}>Cancelar</Botao>
                <Botao type="submit" carregando={enviando} textoCarregando="Cadastrando...">Cadastrar produto</Botao>
            </div>
        </form>
    )
}
