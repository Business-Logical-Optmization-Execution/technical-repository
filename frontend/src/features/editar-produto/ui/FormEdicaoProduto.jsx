import { useState } from 'react'
import { FotoProduto } from '@/entities/produto'
import { obterErrosDeCampo, obterMensagemErro } from '@/shared/api'
import { useFocoNoPrimeiroErro } from '@/shared/lib'
import { Botao, CampoAreaTexto, CampoTexto, useToast } from '@/shared/ui'
import { useEditarProduto } from '../model/useEditarProduto'
import estilos from './FormEdicaoProduto.module.css'

const CAMPOS = [
    ['nome', 'nome'],
    ['sku', 'sku'],
    ['preco', 'preco'],
    ['descricao', 'descricao'],
    ['marca', 'marca'],
    ['localizacao', 'localizacao'],
    ['estoqueMinimo', 'estoqueMinimo'],
    ['fotoUrl', 'fotoUrl'],
]

function valoresIniciais(produto) {
    return {
        nome: produto.nome ?? '',
        sku: produto.sku ?? '',
        preco: produto.preco == null ? '' : String(produto.preco),
        descricao: produto.descricao ?? '',
        marca: produto.marca ?? '',
        localizacao: produto.localizacao ?? '',
        estoqueMinimo: produto.estoqueMinimo == null ? '' : String(produto.estoqueMinimo),
        fotoUrl: produto.fotoUrl ?? '',
    }
}

function normalizarValor(campo, valor) {
    if (campo === 'preco') {
        return valor.trim() === '' ? null : Number(valor.replace(',', '.'))
    }

    if (campo === 'estoqueMinimo') {
        return valor.trim() === '' ? null : Number(valor)
    }

    const texto = valor.trim()
    return texto || (campo === 'nome' || campo === 'sku' ? '' : null)
}

function montarAlteracoes(campos, produto) {
    return Object.fromEntries(
        CAMPOS
            .map(([campo, propriedade]) => [propriedade, normalizarValor(campo, campos[campo])])
            .filter(([propriedade, valor]) => !Object.is(valor, produto[propriedade] ?? null)),
    )
}

function validar(campos) {
    const erros = {}
    const preco = campos.preco.trim()
    const estoqueMinimo = campos.estoqueMinimo.trim()

    if (!campos.nome.trim()) erros.nome = 'Informe o nome.'
    if (!campos.sku.trim()) erros.sku = 'Informe o código.'
    if (preco && !/^\d+([.,]\d+)?$/.test(preco)) {
        erros.preco = 'Use um número igual ou maior que zero.'
    }
    if (estoqueMinimo && !/^\d+$/.test(estoqueMinimo)) {
        erros.estoqueMinimo = 'Use um número inteiro igual ou maior que zero.'
    }

    return erros
}

export function FormEdicaoProduto({ produtoOriginal, ehAdmin, onSalvar, onCancelar }) {
    const [campos, setCampos] = useState(() => valoresIniciais(produtoOriginal))
    const [erros, setErros] = useState({})
    const [erroGeral, setErroGeral] = useState(null)
    const [salvando, setSalvando] = useState(false)
    const { editar } = useEditarProduto()
    const toast = useToast()
    // Recusou o envio? O foco vai ao primeiro campo com erro e o leitor de tela lê a mensagem.
    const { refFormulario, focarPrimeiroErro } = useFocoNoPrimeiroErro()

    const alteracoes = montarAlteracoes(campos, produtoOriginal)

    function alterar(campo) {
        return (evento) => {
            setCampos((atuais) => ({ ...atuais, [campo]: evento.target.value }))
            setErros((atuais) => ({ ...atuais, [campo]: undefined }))
            setErroGeral(null)
        }
    }

    async function aoEnviar(evento) {
        evento.preventDefault()

        const errosEncontrados = validar(campos)
        setErros(errosEncontrados)
        setErroGeral(null)

        if (Object.keys(errosEncontrados).length > 0) {
            focarPrimeiroErro()
            return
        }

        if (Object.keys(alteracoes).length === 0) {
            return
        }

        setSalvando(true)
        try {
            const produtoAtualizado = await editar(produtoOriginal.id, alteracoes)
            toast.sucesso('Alterações salvas.')
            onSalvar(produtoAtualizado)
        } catch (erro) {
            const errosDoServidor = obterErrosDeCampo(erro)
            if (erro.response?.status === 409 && !errosDoServidor.sku) {
                errosDoServidor.sku = obterMensagemErro(erro)
            }

            if (Object.keys(errosDoServidor).length > 0) {
                setErros(errosDoServidor)
                focarPrimeiroErro()
            } else {
                setErroGeral(obterMensagemErro(erro))
            }
        } finally {
            setSalvando(false)
        }
    }

    const estoqueMinimoAjuda = campos.estoqueMinimo === ''
        ? 'Em branco, usa o padrão das Configurações.'
        : undefined

    return (
        <form ref={refFormulario} className={estilos.formulario} noValidate onSubmit={aoEnviar}>
            <div className={estilos.conteudo}>
                <FotoProduto
                    produto={{ fotoUrl: campos.fotoUrl, nome: campos.nome }}
                    className={estilos.foto}
                />
                <div className={estilos.campos}>
                    <CampoTexto
                        rotulo="Nome"
                        obrigatorio
                        caixaAlta={false}
                        value={campos.nome}
                        onChange={alterar('nome')}
                        erro={erros.nome}
                    />
                    <CampoTexto
                        rotulo="Código"
                        obrigatorio
                        caixaAlta={false}
                        value={campos.sku}
                        onChange={alterar('sku')}
                        erro={erros.sku}
                    />
                    <CampoTexto
                        rotulo="Preço"
                        inputMode="decimal"
                        caixaAlta={false}
                        value={campos.preco}
                        onChange={alterar('preco')}
                        erro={erros.preco}
                    />
                    <CampoAreaTexto
                        rotulo="Descrição"
                        caixaAlta={false}
                        value={campos.descricao}
                        onChange={alterar('descricao')}
                        erro={erros.descricao}
                    />
                    <CampoTexto
                        rotulo="Marca"
                        caixaAlta={false}
                        value={campos.marca}
                        onChange={alterar('marca')}
                        erro={erros.marca}
                    />
                    <CampoTexto
                        rotulo="Localização"
                        placeholder="Ex.: C3-P2"
                        caixaAlta={false}
                        value={campos.localizacao}
                        onChange={alterar('localizacao')}
                        erro={erros.localizacao}
                    />
                    <CampoTexto
                        rotulo="Estoque mínimo"
                        inputMode="numeric"
                        caixaAlta={false}
                        value={campos.estoqueMinimo}
                        onChange={alterar('estoqueMinimo')}
                        ajuda={estoqueMinimoAjuda}
                        erro={erros.estoqueMinimo}
                    />
                    <CampoTexto
                        rotulo="URL da foto"
                        caixaAlta={false}
                        value={campos.fotoUrl}
                        onChange={alterar('fotoUrl')}
                        erro={erros.fotoUrl}
                    />
                </div>
            </div>

            {erroGeral && <p role="alert">{erroGeral}</p>}

            {ehAdmin && (
                <div className={estilos.acoes}>
                    <Botao variante="secundario" disabled={salvando} onClick={onCancelar}>
                        Cancelar
                    </Botao>
                    <Botao
                        type="submit"
                        carregando={salvando}
                        textoCarregando="Salvando..."
                        disabled={Object.keys(alteracoes).length === 0}
                    >
                        Salvar alterações
                    </Botao>
                </div>
            )}
        </form>
    )
}
