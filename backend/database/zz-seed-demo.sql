-- =====================================================================
-- Portal Blox - dados de demonstracao para testar a API
--
-- Executado automaticamente pelo container do MySQL depois do
-- script-banco-v6.sql, quando o volume e inicializado (primeira subida
-- ou apos "docker compose down -v").
--
-- O script e idempotente: pode ser reaplicado em um banco ja populado
-- sem duplicar registros. Para reaplicar manualmente:
--   docker compose exec -T db sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" controle_estoque' < database/zz-seed-demo.sql
--
-- Na V1 o produto vive no Bling. As movimentacoes e o aviso abaixo
-- referenciam produtos do seed do mock do Bling
-- (mock-bling-api/db.seed.json) pelo id, pelo codigo (SKU) e pelo nome.
-- Dados puramente locais de desenvolvimento. Nao use em producao.
-- =====================================================================

-- Este arquivo e UTF-8; sem isto o cliente mysql do entrypoint le como latin1
-- e grava os acentos com codificacao dupla ("Marcia" acentuada vira "MÃ¡rcia").
SET NAMES utf8mb4;

USE `controle_estoque`;

-- -----------------------------------------------------
-- Perfis de acesso (ids fixos usados pelos usuarios do seed)
-- -----------------------------------------------------
INSERT INTO `perfis_acesso` (`id`, `nome`, `descricao`) VALUES
  (1, 'Administrador', 'Acesso total ao sistema'),
  (2, 'Operador', 'Acesso as operacoes de estoque')
ON DUPLICATE KEY UPDATE `nome` = VALUES(`nome`), `descricao` = VALUES(`descricao`);


-- -----------------------------------------------------
-- Usuarios (senha em texto puro no MVP)
-- -----------------------------------------------------
INSERT INTO `usuarios` (`id`, `nome`, `email`, `perfil_acesso_id`, `criado_em`, `atualizado_em`, `senha`, `ativo`) VALUES
  (1, 'Márcia', 'marcia@ottimos.com', 1, '2026-10-01 08:00:00', '2026-10-01 08:00:00', '123456', 1),
  (2, 'Carlos', 'carlos@ottimos.com', 1, '2026-10-01 08:00:00', '2026-10-01 08:00:00', '123456', 1),
  (3, 'Ronaldo', 'ronaldo@ottimos.com', 2, '2026-10-01 08:00:00', '2026-10-01 08:00:00', '123456', 1),
  (4, 'Valdir', 'valdir@ottimos.com', 2, '2026-10-01 08:00:00', '2026-10-01 08:00:00', '123456', 1)
ON DUPLICATE KEY UPDATE
  `nome` = VALUES(`nome`),
  `perfil_acesso_id` = VALUES(`perfil_acesso_id`),
  `senha` = VALUES(`senha`),
  `ativo` = VALUES(`ativo`);


-- -----------------------------------------------------
-- Configuracao global da loja (linha unica id = 1)
-- -----------------------------------------------------
INSERT INTO `configuracoes` (`id`, `estoque_minimo_global`, `exibir_fotos`) VALUES
  (1, 5, 1)
ON DUPLICATE KEY UPDATE
  `estoque_minimo_global` = VALUES(`estoque_minimo_global`),
  `exibir_fotos` = VALUES(`exibir_fotos`);


-- -----------------------------------------------------
-- Movimentacoes de demonstracao
-- `quantidade` guarda o valor absoluto e `variacao` o sinal.
-- Uma unica entrada do Nivel de Aluminio, que termina no saldo atual do
-- mock (2 unidades no deposito 1). O mock nao tem lancamentos, por isso
-- `bling_lancamento_id` e nulo. A data e fixa e no passado, para o
-- dashboard nao contar a movimentacao como "de hoje".
-- -----------------------------------------------------
INSERT INTO `movimentacoes_estoque`
  (`id`, `produto_id`, `produto_sku`, `produto_nome`, `usuario_id`, `tipo`,
   `quantidade`, `variacao`, `quantidade_antes`, `quantidade_depois`,
   `motivo`, `observacao`, `documento`, `bling_lancamento_id`, `criado_em`) VALUES
  (1, 6423817762, '000402', 'Nível de Alumínio 60 cm', 3, 'ENTRADA',
   2, 2, 0, 2,
   NULL, NULL, 'NF 12345', NULL, '2026-10-28 09:12:00')
ON DUPLICATE KEY UPDATE
  `produto_id` = VALUES(`produto_id`),
  `produto_sku` = VALUES(`produto_sku`),
  `produto_nome` = VALUES(`produto_nome`),
  `usuario_id` = VALUES(`usuario_id`),
  `tipo` = VALUES(`tipo`),
  `quantidade` = VALUES(`quantidade`),
  `variacao` = VALUES(`variacao`),
  `quantidade_antes` = VALUES(`quantidade_antes`),
  `quantidade_depois` = VALUES(`quantidade_depois`),
  `motivo` = VALUES(`motivo`),
  `observacao` = VALUES(`observacao`),
  `documento` = VALUES(`documento`),
  `bling_lancamento_id` = VALUES(`bling_lancamento_id`),
  `criado_em` = VALUES(`criado_em`);


-- -----------------------------------------------------
-- Avisos de falta de demonstracao
-- Aviso aberto da Broca 6 mm, igual ao seed do mock do front
-- (frontend/mock/db.seed.json), para que a suite E2E rode igual nos dois.
-- O banco garante um unico aviso ABERTO por produto: um novo aviso da
-- Broca 6 mm soma a este (200), a nao ser que ele seja resolvido antes.
-- -----------------------------------------------------
INSERT INTO `avisos_falta`
  (`id`, `produto_id`, `produto_sku`, `produto_nome`, `usuario_id`, `status`, `observacao`, `quantidade_avisos`, `criado_em`)
VALUES
  (1, 6423817754, '000104', 'Broca Aço Rápido 6 mm', 4, 'ABERTO', 'acabou na gaveta', 1, '2026-11-28 10:15:00')
ON DUPLICATE KEY UPDATE
  `produto_id` = VALUES(`produto_id`),
  `produto_sku` = VALUES(`produto_sku`),
  `produto_nome` = VALUES(`produto_nome`),
  `usuario_id` = VALUES(`usuario_id`),
  `status` = VALUES(`status`),
  `observacao` = VALUES(`observacao`),
  `quantidade_avisos` = VALUES(`quantidade_avisos`),
  `criado_em` = VALUES(`criado_em`);
