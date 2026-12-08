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

-- Movimentacoes da ultima semana, para o grafico "Entradas e saidas -
-- ultimos 7 dias" do Dashboard. As datas sao relativas ao dia em que o
-- volume e criado (de 6 dias atras ate ontem); hoje fica sem movimentacao,
-- entao "Movimentacoes hoje" comeca em 0. Recrie o volume perto da
-- apresentacao, ou reaplique este arquivo para trazer as datas para perto.
-- Cada produto entra e sai na mesma quantidade: o saldo final e o do seed
-- do mock do Bling e os saldos antes/depois encadeiam. As Brocas 4, 5 e
-- 6 mm nao sao tocadas (painel "Sem saldo" segue igual).
INSERT INTO `movimentacoes_estoque`
  (`id`, `produto_id`, `produto_sku`, `produto_nome`, `usuario_id`, `tipo`,
   `quantidade`, `variacao`, `quantidade_antes`, `quantidade_depois`,
   `motivo`, `observacao`, `documento`, `bling_lancamento_id`, `criado_em`) VALUES
  (1001, 6423817755, '000201', 'Parafuso Sextavado 1/4 x 2', 3, 'ENTRADA', 40, 40, 100, 140, NULL, NULL, 'NF 12871', NULL, TIMESTAMP(CURDATE() - INTERVAL 6 DAY, '09:20:00')),
  (1002, 6423817751, '000101', 'Broca Aço Rápido 3 mm', 4, 'ENTRADA', 10, 10, 5, 15, NULL, NULL, 'NF 12872', NULL, TIMESTAMP(CURDATE() - INTERVAL 6 DAY, '14:05:00')),
  (1003, 6423817756, '000202', 'Porca Sextavada 1/4', 3, 'ENTRADA', 30, 30, 50, 80, NULL, NULL, 'NF 12880', NULL, TIMESTAMP(CURDATE() - INTERVAL 5 DAY, '10:10:00')),
  (1004, 6423817763, '000105', 'Broca Aço Rápido 8 mm', 4, 'ENTRADA', 8, 8, 1, 9, NULL, NULL, 'NF 12881', NULL, TIMESTAMP(CURDATE() - INTERVAL 5 DAY, '15:30:00')),
  (1005, 6423817762, '000402', 'Nível de Alumínio 60 cm', 3, 'ENTRADA', 6, 6, 2, 8, NULL, NULL, 'NF 12890', NULL, TIMESTAMP(CURDATE() - INTERVAL 4 DAY, '09:45:00')),
  (1006, 6423817755, '000201', 'Parafuso Sextavado 1/4 x 2', 4, 'SAIDA', 25, -25, 140, 115, 'OUTRO', 'Retirada para montagem', NULL, NULL, TIMESTAMP(CURDATE() - INTERVAL 4 DAY, '16:20:00')),
  (1007, 6423817756, '000202', 'Porca Sextavada 1/4', 3, 'SAIDA', 18, -18, 80, 62, 'OUTRO', 'Retirada para montagem', NULL, NULL, TIMESTAMP(CURDATE() - INTERVAL 3 DAY, '11:00:00')),
  (1008, 6423817751, '000101', 'Broca Aço Rápido 3 mm', 4, 'SAIDA', 6, -6, 15, 9, 'OUTRO', 'Uso na oficina', NULL, NULL, TIMESTAMP(CURDATE() - INTERVAL 3 DAY, '13:40:00')),
  (1009, 6423817761, '000401', 'Fita Métrica 5 m', 3, 'ENTRADA', 12, 12, 15, 27, NULL, NULL, 'NF 12895', NULL, TIMESTAMP(CURDATE() - INTERVAL 3 DAY, '15:10:00')),
  (1010, 6423817756, '000202', 'Porca Sextavada 1/4', 4, 'SAIDA', 12, -12, 62, 50, 'OUTRO', 'Separado para obra', NULL, NULL, TIMESTAMP(CURDATE() - INTERVAL 2 DAY, '10:30:00')),
  (1011, 6423817763, '000105', 'Broca Aço Rápido 8 mm', 3, 'SAIDA', 8, -8, 9, 1, 'OUTRO', 'Uso na oficina', NULL, NULL, TIMESTAMP(CURDATE() - INTERVAL 2 DAY, '14:15:00')),
  (1012, 6423817762, '000402', 'Nível de Alumínio 60 cm', 4, 'SAIDA', 6, -6, 8, 2, 'OUTRO', 'Separado para obra', NULL, NULL, TIMESTAMP(CURDATE() - INTERVAL 2 DAY, '16:45:00')),
  (1013, 6423817755, '000201', 'Parafuso Sextavado 1/4 x 2', 3, 'SAIDA', 15, -15, 115, 100, 'OUTRO', 'Retirada para montagem', NULL, NULL, TIMESTAMP(CURDATE() - INTERVAL 1 DAY, '09:30:00')),
  (1014, 6423817751, '000101', 'Broca Aço Rápido 3 mm', 4, 'SAIDA', 4, -4, 9, 5, 'AVARIA', 'Brocas quebradas no uso', NULL, NULL, TIMESTAMP(CURDATE() - INTERVAL 1 DAY, '11:50:00')),
  (1015, 6423817761, '000401', 'Fita Métrica 5 m', 3, 'SAIDA', 12, -12, 27, 15, 'OUTRO', 'Separado para obra', NULL, NULL, TIMESTAMP(CURDATE() - INTERVAL 1 DAY, '15:20:00'))
ON DUPLICATE KEY UPDATE
  `quantidade_antes` = VALUES(`quantidade_antes`),
  `quantidade_depois` = VALUES(`quantidade_depois`),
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
