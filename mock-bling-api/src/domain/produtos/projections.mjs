// Projeções de leitura. A lista usa ProdutosDadosBaseDTO e o detalhe usa
// ProdutosDadosDTO; metadados locais nunca são expostos.

const BASE_FIELDS = [
  'id',
  'idProdutoPai',
  'nome',
  'codigo',
  'preco',
  'precoCusto',
  'tipo',
  'situacao',
  'formato',
  'descricaoCurta',
  'imagemURL',
];

const DETALHE_FIELDS = [
  'dataValidade',
  'unidade',
  'pesoLiquido',
  'pesoBruto',
  'volumes',
  'itensPorCaixa',
  'gtin',
  'gtinEmbalagem',
  'tipoProducao',
  'condicao',
  'freteGratis',
  'marca',
  'descricaoComplementar',
  'linkExterno',
  'observacoes',
  'descricaoEmbalagemDiscreta',
  'categoria',
  'fornecedor',
  'actionEstoque',
  'dimensoes',
  'tributacao',
  'midia',
  'linhaProduto',
  'estrutura',
  'camposCustomizados',
  'artigoPerigoso',
];

const ESTOQUE_FIELDS = ['minimo', 'maximo', 'crossdocking', 'localizacao'];

function pick(source, fields) {
  const result = {};
  for (const field of fields) {
    if (source[field] !== undefined) result[field] = structuredClone(source[field]);
  }
  return result;
}

export function saldoTotal(produto) {
  const saldos = produto?._local?.saldos ?? {};
  return Object.values(saldos).reduce((total, value) => total + Number(value), 0);
}

export function saldoNoDeposito(produto, deposito) {
  if (deposito === null || deposito === undefined) return saldoTotal(produto);
  const value = produto?._local?.saldos?.[String(deposito)] ?? 0;
  return Number(value);
}

export function toResumo(produto) {
  const resumo = {
    ...pick(produto, BASE_FIELDS),
    estoque: { saldoVirtualTotal: saldoTotal(produto) },
  };
  aplicarImagemPrincipal(resumo, produto);
  return resumo;
}

export function toDetalhe(produto) {
  const estoque = {
    ...pick(produto.estoque ?? {}, ESTOQUE_FIELDS),
    saldoVirtualTotal: saldoTotal(produto),
  };
  const detalhe = {
    ...pick(produto, [...BASE_FIELDS, ...DETALHE_FIELDS]),
    estoque,
    duns: [],
    variacoes: [],
  };
  aplicarImagemPrincipal(detalhe, produto);
  return detalhe;
}

// A imagem gravada chega em midia.imagens.imagensURL (somente escrita). A
// releitura projeta a primeira imagem nesse formato em imagemURL.
function aplicarImagemPrincipal(destino, produto) {
  const imagem = primeiraImagem(produto);
  if (imagem !== undefined) {
    destino.imagemURL = imagem;
  } else {
    delete destino.imagemURL;
  }
}

function primeiraImagem(produto) {
  const imagens = produto?.midia?.imagens;
  for (const lista of [imagens?.imagensURL, imagens?.externas, imagens?.internas]) {
    if (!Array.isArray(lista)) continue;
    for (const imagem of lista) {
      const link = imagem?.link ?? imagem?.url;
      if (typeof link === 'string' && link.trim() !== '') return link;
    }
  }
  return produto?.imagemURL;
}
