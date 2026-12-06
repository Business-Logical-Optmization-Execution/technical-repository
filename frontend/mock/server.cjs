/*
 * Servidor de mock do Portal Óttimos (json-server 0.17.4).
 *
 * Imita o CONTRATO do backend Spring (mesmas rotas, mesmos nomes de campo,
 * mesmo formato de erro). As rotas que têm regra de negócio (login,
 * movimentação, inativação...) são escritas à mão abaixo; o resto é a
 * leitura automática do json-server sobre o mock/db.json.
 *
 * NÃO é exercício: é infraestrutura. Não precisa entender cada linha.
 * Rodar: npm run mock   (porta 3001)
 */
const fs = require('node:fs');
const path = require('node:path');
const jsonServer = require('json-server');

// db.json é a cópia de trabalho (muda a cada requisição de escrita).
// db.seed.json é o original. "npm run mock:reset" restaura.
const DB = path.join(__dirname, 'db.json');
const SEED = path.join(__dirname, 'db.seed.json');
if (!fs.existsSync(DB)) fs.copyFileSync(SEED, DB);

const server = jsonServer.create();
const router = jsonServer.router(DB);
const db = () => router.db; // lowdb (lodash chain)

server.use(jsonServer.defaults({ logger: true }));
server.use(jsonServer.bodyParser);

// Atraso artificial: deixa você ver os estados de "carregando".
server.use((req, res, next) => setTimeout(next, 400));

// ---------- falha simulada do Bling ----------
const FALHA_BLING = ['429', '503'].includes(process.env.MOCK_FALHA_BLING)
  ? Number(process.env.MOCK_FALHA_BLING)
  : null;

const MENSAGENS_FALHA_BLING = {
  429: 'O Bling atingiu o limite de requisições. Tente de novo em alguns segundos.',
  503: 'Não foi possível falar com o Bling. Tente de novo.',
};

const ROTAS_DO_BLING = [
  ['GET', /^\/produtos(\/\d+)?$/],
  ['POST', /^\/produtos(\/\d+\/inativar)?$/],
  ['PATCH', /^\/produtos\/\d+$/],
  ['GET', /^\/analise-estoque$/],
  ['POST', /^\/movimentacoes$/],
  ['POST', /^\/avisos-falta$/],
  ['GET', /^\/dashboard\/resumo$/],
  ['GET', /^\/configuracoes$/],
  ['GET', /^\/bling\/status$/],
];

server.use((req, res, next) => {
  const falaComBling = ROTAS_DO_BLING.some(([metodo, rota]) => req.method === metodo && rota.test(req.path));
  if (!FALHA_BLING || !falaComBling) return next();
  const corpo = { status: FALHA_BLING, mensagem: MENSAGENS_FALHA_BLING[FALHA_BLING], erros: [] };
  if (req.method !== 'GET') corpo.resultado = 'NAO_APLICADO';
  res.status(FALHA_BLING).json(corpo);
});

// ---------- utilitários ----------
const erro = (res, status, mensagem, erros = []) =>
  res.status(status).json({ status, mensagem, erros });

const CONFIRA_CAMPOS = 'Confira os campos destacados.';
const CONFIRA_FILTROS = 'Confira os filtros informados.';

const agora = () => {
  const d = new Date();
  const p = (n) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}T${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`;
};

const proximoId = (colecao) => (db().get(colecao).maxBy('id').value()?.id ?? 0) + 1;

const semSenha = ({ senha, ...resto }) => resto;

const comMinimoEfetivo = (produto) => ({
  ...produto,
  estoqueMinimoEfetivo:
    produto.estoqueMinimo ?? db().get('configuracoes.estoqueMinimoGlobal').value(),
});

const resumo = (p) => ({ id: p.id, sku: p.sku, nome: p.nome });

const resumoUsuario = (u) => ({ id: u.id, nome: u.nome });

const normalizar = (texto) =>
  String(texto ?? '').normalize('NFD').replace(/\p{Diacritic}/gu, '').toLowerCase();

const compararPorNome = (a, b) => normalizar(a.nome).localeCompare(normalizar(b.nome)) || a.id - b.id;

const lerInteiro = (valor, padrao) => (valor === undefined || valor === '' ? padrao : Number(valor));

const ehIdPositivo = (valor) => /^[1-9]\d*$/.test(String(valor ?? ''));

const ehData = (valor) => /^\d{4}-\d{2}-\d{2}$/.test(valor) && !Number.isNaN(Date.parse(valor));

const ehTextoPreenchido = (valor) => typeof valor === 'string' && valor.trim() !== '';

const lerAutor = (req) => {
  const cabecalho = req.get('X-Usuario-Id');
  if (!ehIdPositivo(cabecalho)) return { status: 400, mensagem: 'Informe o usuário que fez a ação.' };
  const usuario = db().get('usuarios').find({ id: Number(cabecalho) }).value();
  if (!usuario) return { status: 400, mensagem: 'O usuário que fez a ação não existe.' };
  if (!usuario.ativo) return { status: 422, mensagem: 'O usuário que fez a ação está inativo.' };
  return { usuario };
};

const cabecalhoDiverge = (req, usuarioId) => {
  const cabecalho = req.get('X-Usuario-Id');
  return cabecalho !== undefined && Number(cabecalho) !== Number(usuarioId);
};

const registrarAuditoria = (acao, usuario, alvo, detalhe = null) => {
  db().get('auditoria').push({
    id: proximoId('auditoria'),
    acao,
    dataHora: agora(),
    usuario: resumoUsuario(usuario),
    alvo,
    detalhe,
  }).write();
};

const alvoProduto = (p) => ({ tipo: 'PRODUTO', id: p.id, descricao: `${p.sku} – ${p.nome}` });

const proximoLancamentoBling = () =>
  (db().get('movimentacoes').map('blingLancamentoId').filter(Number.isInteger).max().value() ?? 9000) + 1;

const registrarMovimentacao = (produto, usuario, tipo, antes, depois, extras = {}) => {
  const movimentacao = {
    id: proximoId('movimentacoes'),
    tipo,
    quantidade: depois - antes,
    quantidadeAntes: antes,
    quantidadeDepois: depois,
    motivo: null,
    observacao: null,
    documento: null,
    blingLancamentoId: proximoLancamentoBling(),
    dataMov: agora(),
    produto: resumo(produto),
    usuario: resumoUsuario(usuario),
    ...extras,
  };
  db().get('movimentacoes').push(movimentacao).write();
  return movimentacao;
};

// ---------- autenticação ----------
server.post('/auth/login', (req, res) => {
  const { email, senha } = req.body;
  const usuario = db().get('usuarios').find({ email, senha, ativo: true }).value();
  if (!usuario) return erro(res, 401, 'Usuário ou senha incorretos.');
  res.json(semSenha(usuario));
});

// ---------- estado do Bling ----------
server.get('/bling/status', (req, res) =>
  res.json({ conectado: true, depositoPadrao: { id: 1, descricao: 'Depósito Geral' } }));

// ---------- produtos ----------
const SITUACOES = ['ATIVOS', 'INATIVOS', 'TODOS'];

server.get('/produtos', (req, res) => {
  const { termo = '', situacao = 'ATIVOS' } = req.query;
  const pagina = lerInteiro(req.query.pagina, 1);
  const limite = lerInteiro(req.query.limite, 25);

  const erros = [];
  if (!SITUACOES.includes(situacao)) erros.push({ campo: 'situacao', mensagem: 'Use ATIVOS, INATIVOS ou TODOS.' });
  if (!Number.isInteger(pagina) || pagina < 1) erros.push({ campo: 'pagina', mensagem: 'Use um número inteiro maior que zero.' });
  if (!Number.isInteger(limite) || limite < 1 || limite > 100) erros.push({ campo: 'limite', mensagem: 'Use um número inteiro de 1 a 100.' });
  if (erros.length) return erro(res, 400, CONFIRA_CAMPOS, erros);

  const palavras = normalizar(termo).split(/\s+/).filter(Boolean);

  const lista = db().get('produtos').value()
    .filter((p) => situacao === 'TODOS' || p.ativo === (situacao === 'ATIVOS'))
    .filter((p) => {
      const texto = normalizar([p.nome, p.sku, p.localizacao].join(' '));
      return palavras.every((palavra) => texto.includes(palavra));
    })
    .sort(compararPorNome)
    .slice((pagina - 1) * limite, pagina * limite)
    .map(comMinimoEfetivo);

  res.json(lista);
});

server.get('/produtos/:id', (req, res) => {
  const produto = db().get('produtos').find({ id: Number(req.params.id) }).value();
  if (!produto) return erro(res, 404, 'Produto não encontrado.');
  res.json(comMinimoEfetivo(produto));
});

const CAMPOS_PRODUTO = {
  sku: 'SKU',
  nome: 'Nome',
  preco: 'Preço',
  descricao: 'Descrição',
  marca: 'Marca',
  unidade: 'Unidade',
  fotoUrl: 'Foto',
  localizacao: 'Localização',
  estoqueMinimo: 'Estoque mínimo',
};

const CAMPOS_TEXTO_OPCIONAIS = ['descricao', 'marca', 'unidade', 'fotoUrl', 'localizacao'];

const validarProduto = (corpo, cadastro) => {
  const erros = [];
  const veio = (campo) => cadastro || corpo[campo] !== undefined;
  if (veio('sku') && !ehTextoPreenchido(corpo.sku)) erros.push({ campo: 'sku', mensagem: 'Informe o código.' });
  if (veio('nome') && !ehTextoPreenchido(corpo.nome)) erros.push({ campo: 'nome', mensagem: 'Informe o nome.' });
  if (corpo.preco != null && (typeof corpo.preco !== 'number' || corpo.preco < 0)) {
    erros.push({ campo: 'preco', mensagem: 'Use um número igual ou maior que zero.' });
  }
  if (corpo.estoqueMinimo != null && (!Number.isInteger(corpo.estoqueMinimo) || corpo.estoqueMinimo < 0)) {
    erros.push({ campo: 'estoqueMinimo', mensagem: 'Use um número inteiro igual ou maior que zero.' });
  }
  for (const campo of CAMPOS_TEXTO_OPCIONAIS) {
    if (corpo[campo] != null && typeof corpo[campo] !== 'string') erros.push({ campo, mensagem: 'Use um texto.' });
  }
  if (cadastro && corpo.quantidadeInicial != null && (!Number.isInteger(corpo.quantidadeInicial) || corpo.quantidadeInicial < 0)) {
    erros.push({ campo: 'quantidadeInicial', mensagem: 'Use um número inteiro igual ou maior que zero.' });
  }
  return erros;
};

const lerCamposProduto = (corpo) => Object.fromEntries(
  Object.keys(CAMPOS_PRODUTO)
    .filter((campo) => corpo[campo] !== undefined)
    .map((campo) => {
      let valor = corpo[campo];
      if (typeof valor === 'string') valor = valor.trim() || null;
      if (campo === 'estoqueMinimo' && valor === 0) valor = null;
      return [campo, valor];
    }),
);

const skuEmUso = (sku, idAtual = null) =>
  db().get('produtos').find((p) => p.sku === sku && p.id !== idAtual).value();

const PRODUTO_VAZIO = {
  sku: null, nome: null, preco: null, descricao: null, marca: null,
  unidade: null, fotoUrl: null, localizacao: null, estoqueMinimo: null,
};

server.post('/produtos', (req, res) => {
  const erros = validarProduto(req.body, true);
  if (erros.length) return erro(res, 400, CONFIRA_CAMPOS, erros);

  const { usuario, status, mensagem } = lerAutor(req);
  if (!usuario) return erro(res, status, mensagem);

  const campos = lerCamposProduto(req.body);
  if (skuEmUso(campos.sku)) return erro(res, 409, `Já existe um produto com o código ${campos.sku}.`);

  const quantidadeInicial = req.body.quantidadeInicial ?? 0;
  const produto = {
    id: proximoId('produtos'),
    ...PRODUTO_VAZIO,
    ...campos,
    unidade: campos.unidade ?? 'UN',
    quantidade: quantidadeInicial,
    ativo: true,
  };
  db().get('produtos').push(produto).write();
  if (quantidadeInicial > 0) {
    registrarMovimentacao(produto, usuario, 'SALDO_INICIAL', 0, quantidadeInicial, {
      observacao: 'Saldo inicial no cadastro do produto.',
    });
  }
  registrarAuditoria('PRODUTO_CRIADO', usuario, alvoProduto(produto));
  res.status(201).json(comMinimoEfetivo(produto));
});

server.patch('/produtos/:id', (req, res) => {
  const id = Number(req.params.id);
  const ref = db().get('produtos').find({ id });
  if (!ref.value()) return erro(res, 404, 'Produto não encontrado.');

  const erros = validarProduto(req.body, false);
  if (erros.length) return erro(res, 400, CONFIRA_CAMPOS, erros);

  const { usuario, status, mensagem } = lerAutor(req);
  if (!usuario) return erro(res, status, mensagem);

  if (!ref.value().ativo) return erro(res, 422, 'Este produto está inativo.');

  const campos = lerCamposProduto(req.body);
  if (campos.sku && skuEmUso(campos.sku, id)) return erro(res, 409, `Já existe um produto com o código ${campos.sku}.`);

  const antes = ref.value();
  const detalhe = Object.keys(campos)
    .filter((campo) => campos[campo] !== antes[campo])
    .map((campo) => `${CAMPOS_PRODUTO[campo]}: ${antes[campo]} → ${campos[campo]}`)
    .join('; ') || null;

  ref.assign(campos).write();
  registrarAuditoria('PRODUTO_EDITADO', usuario, alvoProduto(ref.value()), detalhe);
  res.json(comMinimoEfetivo(ref.value()));
});

server.post('/produtos/:id/inativar', (req, res) => {
  const ref = db().get('produtos').find({ id: Number(req.params.id) });
  if (!ref.value()) return erro(res, 404, 'Produto não encontrado.');

  const { usuario, status, mensagem } = lerAutor(req);
  if (!usuario) return erro(res, status, mensagem);

  if (!ref.value().ativo) return erro(res, 422, 'Produto já está inativo.');

  ref.assign({ ativo: false }).write();
  registrarAuditoria('PRODUTO_INATIVADO', usuario, alvoProduto(ref.value()));
  res.status(204).end();
});

// ---------- análise de estoque ----------
const SITUACOES_ANALISE = ['NEGATIVO', 'ZERADO', 'BAIXO'];

const classificarEstoque = (p) => {
  if (p.quantidade < 0) return 'NEGATIVO';
  if (p.quantidade === 0) return 'ZERADO';
  if (p.quantidade <= p.estoqueMinimoEfetivo) return 'BAIXO';
  return null;
};

const analisarEstoque = () => db().get('produtos').value()
  .filter((p) => p.ativo)
  .map(comMinimoEfetivo)
  .map((p) => ({ ...p, situacao: classificarEstoque(p) }))
  .filter((p) => p.situacao);

const proporcao = (p) => (p.situacao === 'BAIXO' ? p.quantidade / p.estoqueMinimoEfetivo : 0);

server.get('/analise-estoque', (req, res) => {
  const pedidas = req.query.situacao === undefined
    ? SITUACOES_ANALISE
    : String(req.query.situacao).split(',').map((s) => s.trim().toUpperCase());
  if (pedidas.some((s) => !SITUACOES_ANALISE.includes(s))) {
    return erro(res, 400, CONFIRA_FILTROS, [{ campo: 'situacao', mensagem: 'Use NEGATIVO, ZERADO ou BAIXO.' }]);
  }

  const lista = analisarEstoque()
    .filter((p) => pedidas.includes(p.situacao))
    .sort((a, b) =>
      SITUACOES_ANALISE.indexOf(a.situacao) - SITUACOES_ANALISE.indexOf(b.situacao)
      || proporcao(a) - proporcao(b)
      || compararPorNome(a, b));
  res.json(lista);
});

// ---------- movimentações ----------
const TIPOS_FILTRO = ['SALDO_INICIAL', 'ENTRADA', 'SAIDA', 'AJUSTE'];
const TIPOS_LANCAMENTO = ['ENTRADA', 'SAIDA', 'AJUSTE'];
const MOTIVOS_SAIDA = ['AVARIA', 'OUTRO'];

const validarFiltrosComuns = (query, erros) => {
  const { usuarioId, de, ate } = query;
  if (usuarioId !== undefined && !ehIdPositivo(usuarioId)) erros.push({ campo: 'usuarioId', mensagem: 'Use um identificador numérico.' });
  if (de !== undefined && !ehData(de)) erros.push({ campo: 'de', mensagem: 'Use uma data no formato AAAA-MM-DD.' });
  if (ate !== undefined && !ehData(ate)) erros.push({ campo: 'ate', mensagem: 'Use uma data no formato AAAA-MM-DD.' });
};

server.get('/movimentacoes', (req, res) => {
  const { produtoId, usuarioId, tipo, de, ate, limite } = req.query;
  const erros = [];
  if (produtoId !== undefined && !ehIdPositivo(produtoId)) erros.push({ campo: 'produtoId', mensagem: 'Use um identificador numérico.' });
  validarFiltrosComuns(req.query, erros);
  if (tipo !== undefined && !TIPOS_FILTRO.includes(tipo)) erros.push({ campo: 'tipo', mensagem: 'Use SALDO_INICIAL, ENTRADA, SAIDA ou AJUSTE.' });
  if (limite !== undefined && !ehIdPositivo(limite)) erros.push({ campo: 'limite', mensagem: 'Use um inteiro maior que zero.' });
  if (erros.length) return erro(res, 400, CONFIRA_FILTROS, erros);

  let lista = db().get('movimentacoes').value().slice();
  if (produtoId) lista = lista.filter((m) => m.produto.id === Number(produtoId));
  if (usuarioId) lista = lista.filter((m) => m.usuario.id === Number(usuarioId));
  if (tipo) lista = lista.filter((m) => m.tipo === tipo);
  if (de) lista = lista.filter((m) => m.dataMov.slice(0, 10) >= de);
  if (ate) lista = lista.filter((m) => m.dataMov.slice(0, 10) <= ate);
  lista.sort((a, b) => b.dataMov.localeCompare(a.dataMov) || b.id - a.id);
  if (limite) lista = lista.slice(0, Number(limite));
  res.json(lista);
});

server.get('/movimentacoes/produtos', (req, res) => {
  const porId = new Map();
  db().get('movimentacoes').value()
    .slice()
    .sort((a, b) => a.dataMov.localeCompare(b.dataMov) || a.id - b.id)
    .forEach((m) => porId.set(m.produto.id, m.produto));
  res.json([...porId.values()].sort(compararPorNome));
});

const validarMovimentacao = (corpo) => {
  const { produtoId, usuarioId, tipo, motivo } = corpo;
  const quantidade = Number(corpo.quantidade);
  const observacao = corpo.observacao ?? null;
  const documento = corpo.documento ?? null;
  const erros = [];

  if (!ehIdPositivo(produtoId)) erros.push({ campo: 'produtoId', mensagem: 'Informe o produto.' });
  if (!ehIdPositivo(usuarioId)) erros.push({ campo: 'usuarioId', mensagem: 'Informe o usuário.' });

  if (!tipo) erros.push({ campo: 'tipo', mensagem: 'Informe o tipo da movimentação.' });
  else if (!TIPOS_LANCAMENTO.includes(tipo)) erros.push({ campo: 'tipo', mensagem: 'Use ENTRADA, SAIDA ou AJUSTE.' });

  if (corpo.quantidade === undefined || corpo.quantidade === null || corpo.quantidade === '') {
    erros.push({ campo: 'quantidade', mensagem: 'Informe a quantidade.' });
  } else if (tipo === 'AJUSTE' && (!Number.isInteger(quantidade) || quantidade < 0)) {
    erros.push({ campo: 'quantidade', mensagem: 'Use um inteiro igual ou maior que zero.' });
  } else if (tipo !== 'AJUSTE' && (!Number.isInteger(quantidade) || quantidade < 1)) {
    erros.push({ campo: 'quantidade', mensagem: 'Use um inteiro maior que zero.' });
  }

  if (tipo === 'SAIDA' && !motivo) erros.push({ campo: 'motivo', mensagem: 'Escolha o motivo da saída.' });
  else if (tipo === 'SAIDA' && !MOTIVOS_SAIDA.includes(motivo)) erros.push({ campo: 'motivo', mensagem: 'Escolha um motivo válido.' });

  if (observacao !== null && (typeof observacao !== 'string' || observacao.length > 255)) {
    erros.push({ campo: 'observacao', mensagem: 'A observação deve ter no máximo 255 caracteres.' });
  } else if (tipo === 'SAIDA' && motivo === 'OUTRO' && !ehTextoPreenchido(observacao)) {
    erros.push({ campo: 'observacao', mensagem: 'Descreva o motivo na observação.' });
  } else if (tipo === 'AJUSTE' && (observacao ?? '').trim().length < 10) {
    erros.push({ campo: 'observacao', mensagem: 'Escreva uma justificativa com pelo menos 10 caracteres.' });
  }

  if (documento !== null && (typeof documento !== 'string' || documento.length > 120)) {
    erros.push({ campo: 'documento', mensagem: 'O documento deve ter no máximo 120 caracteres.' });
  }
  return erros;
};

server.post('/movimentacoes', (req, res) => {
  const erros = validarMovimentacao(req.body);
  if (cabecalhoDiverge(req, req.body.usuarioId)) {
    erros.push({ campo: 'usuarioId', mensagem: 'Informe o mesmo usuário do cabeçalho X-Usuario-Id.' });
  }
  if (erros.length) return erro(res, 400, CONFIRA_CAMPOS, erros);

  const { tipo } = req.body;
  const q = Number(req.body.quantidade);

  const usuario = db().get('usuarios').find({ id: Number(req.body.usuarioId) }).value();
  if (!usuario) return erro(res, 404, 'Usuário não encontrado.');
  if (!usuario.ativo) return erro(res, 422, 'Usuário inativo não pode ser autor de movimentação de estoque.');

  const refProduto = db().get('produtos').find({ id: Number(req.body.produtoId) });
  const produto = refProduto.value();
  if (!produto) return erro(res, 404, 'Produto não encontrado.');
  if (!produto.ativo) return erro(res, 422, 'Produto inativo não aceita movimentação de estoque.');

  const antes = produto.quantidade;
  if (tipo === 'SAIDA' && q > antes) {
    return erro(res, 422, `Não dá para tirar ${q} un.: a quantidade atual é ${antes} un.`);
  }
  const depois = { ENTRADA: antes + q, SAIDA: antes - q, AJUSTE: q }[tipo];

  refProduto.assign({ quantidade: depois }).write();
  const movimentacao = registrarMovimentacao(produto, usuario, tipo, antes, depois, {
    motivo: tipo === 'SAIDA' ? req.body.motivo : null,
    observacao: req.body.observacao ?? null,
    documento: req.body.documento ?? null,
  });
  res.status(201).json(movimentacao);
});

// ---------- avisos de falta ----------
server.get('/avisos-falta', (req, res) => {
  const { status } = req.query;
  const lista = db().get('avisosFalta').value()
    .filter((a) => !status || a.status === status)
    .sort((a, b) => b.criadoEm.localeCompare(a.criadoEm));
  res.json(lista);
});

server.post('/avisos-falta', (req, res) => {
  const { produtoId, usuarioId, observacao = null } = req.body;
  if (cabecalhoDiverge(req, usuarioId)) {
    return erro(res, 400, CONFIRA_CAMPOS, [
      { campo: 'usuarioId', mensagem: 'Informe o mesmo usuário do cabeçalho X-Usuario-Id.' },
    ]);
  }
  const usuario = db().get('usuarios').find({ id: Number(usuarioId) }).value();
  if (!usuario) return erro(res, 404, 'Usuário não encontrado.');
  const produto = db().get('produtos').find({ id: Number(produtoId) }).value();
  if (!produto) return erro(res, 404, 'Produto não encontrado.');
  if (!produto.ativo) return erro(res, 422, 'Este produto está inativo.');

  const refAberto = db().get('avisosFalta').find((a) => a.produto.id === produto.id && a.status === 'ABERTO');
  if (refAberto.value()) {
    refAberto.assign({ quantidadeAvisos: refAberto.value().quantidadeAvisos + 1 }).write();
    return res.status(200).json({ ...refAberto.value(), somado: true });
  }
  const aviso = {
    id: proximoId('avisosFalta'),
    status: 'ABERTO',
    observacao,
    quantidadeAvisos: 1,
    criadoEm: agora(),
    produto: resumo(produto),
    usuario: resumoUsuario(usuario),
  };
  db().get('avisosFalta').push(aviso).write();
  res.status(201).json({ ...aviso, somado: false });
});

server.patch('/avisos-falta/:id/resolver', (req, res) => {
  const ref = db().get('avisosFalta').find({ id: Number(req.params.id) });
  if (!ref.value()) return erro(res, 404, 'Aviso de falta não encontrado.');
  ref.assign({ status: 'RESOLVIDO' }).write();
  res.json(ref.value());
});

// ---------- auditoria ----------
const ACOES_AUDITORIA = [
  'PRODUTO_CRIADO', 'PRODUTO_EDITADO', 'PRODUTO_INATIVADO',
  'USUARIO_CRIADO', 'USUARIO_EDITADO', 'USUARIO_DESATIVADO',
  'SENHA_ALTERADA', 'CONFIGURACAO_ALTERADA',
];

server.get('/auditoria', (req, res) => {
  const { usuarioId, de, ate } = req.query;
  const acao = req.query.acao === undefined ? undefined : String(req.query.acao).trim().toUpperCase();
  const limite = lerInteiro(req.query.limite, 25);

  const erros = [];
  validarFiltrosComuns(req.query, erros);
  if (acao !== undefined && !ACOES_AUDITORIA.includes(acao)) erros.push({ campo: 'acao', mensagem: `Use ${ACOES_AUDITORIA.join(', ')}.` });
  if (!Number.isInteger(limite) || limite < 1 || limite > 100) erros.push({ campo: 'limite', mensagem: 'Use um inteiro de 1 a 100.' });
  if (erros.length) return erro(res, 400, CONFIRA_FILTROS, erros);

  const lista = db().get('auditoria').value()
    .filter((a) => !usuarioId || a.usuario.id === Number(usuarioId))
    .filter((a) => !acao || a.acao === acao)
    .filter((a) => !de || a.dataHora.slice(0, 10) >= de)
    .filter((a) => !ate || a.dataHora.slice(0, 10) <= ate)
    .sort((a, b) => b.dataHora.localeCompare(a.dataHora) || b.id - a.id)
    .slice(0, limite);
  res.json(lista);
});

// ---------- configurações ----------
const contarMinimoProprio = () => db().get('produtos').filter((p) => p.ativo && p.estoqueMinimo !== null).size().value();

const simOuNao = (valor) => (valor ? 'sim' : 'não');

const detalheAlteracao = (campos) => campos
  .filter(([, antes, depois]) => antes !== depois)
  .map(([nome, antes, depois]) => `${nome}: ${antes} → ${depois}`)
  .join('; ') || null;

const ALVO_CONFIGURACAO = { tipo: 'CONFIGURACAO', id: null, descricao: 'Configurações' };

server.get('/configuracoes', (req, res) => {
  const config = db().get('configuracoes').value();
  res.json({ ...config, produtosComMinimoProprio: contarMinimoProprio() });
});

server.put('/configuracoes', (req, res) => {
  const { estoqueMinimoGlobal, exibirFotos } = req.body;
  if (!Number.isInteger(estoqueMinimoGlobal) || estoqueMinimoGlobal < 0) {
    return erro(res, 400, CONFIRA_CAMPOS, [
      { campo: 'estoqueMinimoGlobal', mensagem: 'Use um número inteiro igual ou maior que zero.' },
    ]);
  }

  const { usuario: autor, status, mensagem } = lerAutor(req);
  if (!autor) return erro(res, status, mensagem);

  const antes = { ...db().get('configuracoes').value() };
  db().get('configuracoes').assign({ estoqueMinimoGlobal, exibirFotos: Boolean(exibirFotos) }).write();
  const depois = db().get('configuracoes').value();
  registrarAuditoria('CONFIGURACAO_ALTERADA', autor, ALVO_CONFIGURACAO, detalheAlteracao([
    ['Estoque mínimo global', antes.estoqueMinimoGlobal, depois.estoqueMinimoGlobal],
    ['Exibir fotos', simOuNao(antes.exibirFotos), simOuNao(depois.exibirFotos)],
  ]));
  res.json({ ...depois, produtosComMinimoProprio: contarMinimoProprio() });
});

// ---------- usuários ----------
server.get('/perfis-acesso', (req, res) => res.json(db().get('perfisAcesso').value()));

const perfil = (id) => db().get('perfisAcesso').find({ id: Number(id) }).value();

const alvoUsuario = (u) => ({ tipo: 'USUARIO', id: u.id, descricao: u.nome });

server.get('/usuarios', (req, res) => {
  const incluirInativos = req.query.incluirInativos === 'true';
  res.json(db().get('usuarios').value().filter((u) => incluirInativos || u.ativo).map(semSenha));
});

server.get('/usuarios/:id', (req, res) => {
  const usuario = db().get('usuarios').find({ id: Number(req.params.id) }).value();
  if (!usuario) return erro(res, 404, 'Usuário não encontrado.');
  res.json(semSenha(usuario));
});

server.post('/usuarios', (req, res) => {
  const { nome, email, senha, perfilAcessoId } = req.body;
  if (!nome || !email || !senha) return erro(res, 400, 'Preencha nome, e-mail e senha.');
  if (!perfil(perfilAcessoId)) return erro(res, 404, 'Perfil de acesso não encontrado.');

  const { usuario: autor, status, mensagem } = lerAutor(req);
  if (!autor) return erro(res, status, mensagem);

  if (db().get('usuarios').find({ email }).value()) return erro(res, 409, 'Já existe um usuário com este e-mail.');
  const usuario = { id: proximoId('usuarios'), nome, email, senha, perfilAcesso: perfil(perfilAcessoId), ativo: true };
  db().get('usuarios').push(usuario).write();
  registrarAuditoria('USUARIO_CRIADO', autor, alvoUsuario(usuario));
  res.status(201).json(semSenha(usuario));
});

server.put('/usuarios/:id', (req, res) => {
  const ref = db().get('usuarios').find({ id: Number(req.params.id) });
  if (!ref.value()) return erro(res, 404, 'Usuário não encontrado.');
  const { nome, email, perfilAcessoId } = req.body;
  if (!perfil(perfilAcessoId)) return erro(res, 404, 'Perfil de acesso não encontrado.');

  const { usuario: autor, status, mensagem } = lerAutor(req);
  if (!autor) return erro(res, status, mensagem);

  const outro = db().get('usuarios').find((u) => u.email === email && u.id !== ref.value().id).value();
  if (outro) return erro(res, 409, 'Já existe um usuário com este e-mail.');

  const antes = ref.value();
  const detalhe = detalheAlteracao([
    ['Nome', antes.nome, nome],
    ['E-mail', antes.email, email],
    ['Perfil', antes.perfilAcesso.nome, perfil(perfilAcessoId).nome],
  ]);
  ref.assign({ nome, email, perfilAcesso: perfil(perfilAcessoId) }).write();
  registrarAuditoria('USUARIO_EDITADO', autor, alvoUsuario(ref.value()), detalhe);
  res.json(semSenha(ref.value()));
});

server.patch('/usuarios/:id/senha', (req, res) => {
  const ref = db().get('usuarios').find({ id: Number(req.params.id) });
  if (!ref.value()) return erro(res, 404, 'Usuário não encontrado.');
  const { senhaAtual, novaSenha } = req.body;
  if (senhaAtual !== undefined && senhaAtual !== ref.value().senha) {
    return erro(res, 400, CONFIRA_CAMPOS, [
      { campo: 'senhaAtual', mensagem: 'A senha atual está incorreta.' },
    ]);
  }
  if (!novaSenha || novaSenha.length < 8) {
    return erro(res, 400, CONFIRA_CAMPOS, [
      { campo: 'novaSenha', mensagem: 'Use pelo menos 8 caracteres.' },
    ]);
  }

  const { usuario: autor, status, mensagem } = lerAutor(req);
  if (!autor) return erro(res, status, mensagem);

  ref.assign({ senha: novaSenha }).write();
  registrarAuditoria('SENHA_ALTERADA', autor, alvoUsuario(ref.value()),
    senhaAtual === undefined ? 'Senha redefinida sem a senha atual' : null);
  res.status(204).end();
});

server.delete('/usuarios/:id', (req, res) => {
  const ref = db().get('usuarios').find({ id: Number(req.params.id) });
  if (!ref.value()) return erro(res, 404, 'Usuário não encontrado.');

  const { usuario: autor, status, mensagem } = lerAutor(req);
  if (!autor) return erro(res, status, mensagem);

  if (!ref.value().ativo) return erro(res, 422, 'Este usuário já está desativado.');
  const admins = db().get('usuarios').filter((u) => u.ativo && u.perfilAcesso.nome === 'Administrador').size().value();
  if (ref.value().perfilAcesso.nome === 'Administrador' && admins <= 1) {
    return erro(res, 422, 'Não é possível desativar o último administrador ativo.');
  }
  ref.assign({ ativo: false }).write();
  registrarAuditoria('USUARIO_DESATIVADO', autor, alvoUsuario(ref.value()));
  res.status(204).end();
});

// ---------- dashboard ----------
server.get('/dashboard/resumo', (req, res) => {
  const ativos = db().get('produtos').value().filter((p) => p.ativo);
  const analise = analisarEstoque();
  const contar = (situacao) => analise.filter((p) => p.situacao === situacao).length;
  const movs = db().get('movimentacoes').value();
  const hoje = agora().slice(0, 10);

  const dias = [];
  for (let i = 6; i >= 0; i--) {
    const d = new Date();
    d.setDate(d.getDate() - i);
    const p = (n) => String(n).padStart(2, '0');
    dias.push(`${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`);
  }
  const entradasSaidas7Dias = dias.map((data) => {
    const doDia = movs.filter((m) => m.dataMov.slice(0, 10) === data);
    return {
      data,
      entradas: doDia.filter((m) => m.quantidade > 0).reduce((s, m) => s + m.quantidade, 0),
      saidas: doDia.filter((m) => m.quantidade < 0).reduce((s, m) => s - m.quantidade, 0),
    };
  });

  const totais = {};
  for (const m of movs) {
    totais[m.produto.id] ??= { produto: m.produto, totalMovimentado: 0 };
    totais[m.produto.id].totalMovimentado += Math.abs(m.quantidade);
  }

  res.json({
    totalProdutosAtivos: ativos.length,
    produtosBaixoEstoque: contar('BAIXO'),
    produtosZerados: contar('ZERADO'),
    produtosNegativos: contar('NEGATIVO'),
    movimentacoesHoje: movs.filter((m) => m.dataMov.slice(0, 10) === hoje).length,
    entradasSaidas7Dias,
    maisMovimentados: Object.values(totais).sort((a, b) => b.totalMovimentado - a.totalMovimentado).slice(0, 5),
  });
});

server.use((req, res, next) => (req.method === 'GET' ? next() : erro(res, 404, 'Rota não encontrada.')));

server.use(router);
server.listen(3001, () => {
  console.log('Mock do Portal Óttimos em http://localhost:3001');
  if (FALHA_BLING) console.log(`Falha simulada do Bling ligada: as rotas do Bling respondem ${FALHA_BLING}.`);
});
