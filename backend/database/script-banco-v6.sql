-- =====================================================================
-- Portal Blox - script de banco v6
-- Fonte canonica do schema `controle_estoque` (MySQL 8.4).
--
-- Diferencas em relacao ao v5 (mantido como historico):
--   * na V1 o Portal e uma interface do Bling: produto, categoria,
--     fornecedor e saldo vivem la. Saem produtos, produto_localizacoes,
--     categorias e fornecedores.
--   * movimentacoes_estoque e avisos_falta guardam o id do produto no
--     Bling (BIGINT, sem chave estrangeira) e uma copia do codigo (SKU) e
--     do nome do produto no momento da operacao.
--   * movimentacoes_estoque: saem origem, estorno_de_id e justificativa;
--     entra bling_lancamento_id; quantidade_antes e quantidade_depois
--     podem ser negativas (o saldo do Bling pode ficar negativo).
--   * avisos_falta: no maximo um aviso ABERTO por produto, garantido pelo
--     proprio banco (coluna gerada produto_aberto_id + indice unico).
--   * nova tabela auditoria.
--
-- O Hibernate roda com ddl-auto=validate: este script e a unica fonte
-- de verdade do schema. Ele so roda em volume vazio; nao ha migracao de
-- dados do v5.
-- =====================================================================

SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0;
SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0;
SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='ONLY_FULL_GROUP_BY,STRICT_TRANS_TABLES,NO_ZERO_IN_DATE,NO_ZERO_DATE,ERROR_FOR_DIVISION_BY_ZERO,NO_ENGINE_SUBSTITUTION';

-- -----------------------------------------------------
-- Schema controle_estoque
-- -----------------------------------------------------
CREATE DATABASE IF NOT EXISTS `controle_estoque` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci ;
CREATE SCHEMA IF NOT EXISTS `controle_estoque` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci ;
USE `controle_estoque` ;

-- -----------------------------------------------------
-- Table `controle_estoque`.`perfis_acesso`
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `controle_estoque`.`perfis_acesso` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `nome` VARCHAR(60) NOT NULL,
  `descricao` VARCHAR(255) NULL DEFAULT NULL,
  PRIMARY KEY (`id`))
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8mb4
COLLATE = utf8mb4_unicode_ci;


-- -----------------------------------------------------
-- Table `controle_estoque`.`usuarios`
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `controle_estoque`.`usuarios` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `nome` VARCHAR(120) NOT NULL,
  `email` VARCHAR(180) NOT NULL,
  `perfil_acesso_id` INT NOT NULL,
  `criado_em` DATETIME NOT NULL,
  `atualizado_em` DATETIME NOT NULL,
  `senha` VARCHAR(150) NULL DEFAULT NULL,
  `ativo` TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  INDEX `fk_usuarios_perfil_acesso` (`perfil_acesso_id` ASC) VISIBLE,
  UNIQUE INDEX `email_UNIQUE` (`email` ASC) VISIBLE,
  CONSTRAINT `fk_usuarios_perfil_acesso`
    FOREIGN KEY (`perfil_acesso_id`)
    REFERENCES `controle_estoque`.`perfis_acesso` (`id`))
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8mb4
COLLATE = utf8mb4_unicode_ci;


-- -----------------------------------------------------
-- Table `controle_estoque`.`configuracoes`
-- Linha unica (id = 1) com os parametros globais da loja.
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `controle_estoque`.`configuracoes` (
  `id` INT NOT NULL,
  `estoque_minimo_global` INT NOT NULL,
  `exibir_fotos` TINYINT(1) NOT NULL,
  PRIMARY KEY (`id`),
  CONSTRAINT `ck_configuracoes_id`
    CHECK (`id` = 1),
  CONSTRAINT `ck_configuracoes_estoque_minimo`
    CHECK (`estoque_minimo_global` >= 0))
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8mb4
COLLATE = utf8mb4_unicode_ci;


-- -----------------------------------------------------
-- Table `controle_estoque`.`movimentacoes_estoque`
-- Ledger imutavel: cada linha registra uma alteracao de saldo.
-- `produto_id` e o id do produto no Bling (sem chave estrangeira);
-- `produto_sku` e `produto_nome` sao a copia do momento da operacao.
-- Os saldos antes/depois podem ser negativos (saldo do Bling).
-- `bling_lancamento_id` e o id do lancamento no Bling, quando houver.
-- Nao e unico: os ids de lancamento do mock recomecam quando o volume
-- do mock e recriado.
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `controle_estoque`.`movimentacoes_estoque` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `produto_id` BIGINT NOT NULL,
  `produto_sku` VARCHAR(60) NOT NULL,
  `produto_nome` VARCHAR(150) NOT NULL,
  `usuario_id` INT NOT NULL,
  `tipo` VARCHAR(20) NOT NULL,
  `quantidade` INT NOT NULL,
  `variacao` INT NOT NULL,
  `quantidade_antes` INT NOT NULL,
  `quantidade_depois` INT NOT NULL,
  `motivo` VARCHAR(20) NULL DEFAULT NULL,
  `observacao` VARCHAR(255) NULL DEFAULT NULL,
  `documento` VARCHAR(120) NULL DEFAULT NULL,
  `bling_lancamento_id` BIGINT NULL DEFAULT NULL,
  `criado_em` DATETIME NOT NULL,
  PRIMARY KEY (`id`),
  INDEX `idx_mov_estoque_produto` (`produto_id` ASC) VISIBLE,
  INDEX `fk_mov_estoque_usuario` (`usuario_id` ASC) VISIBLE,
  CONSTRAINT `fk_mov_estoque_usuario`
    FOREIGN KEY (`usuario_id`)
    REFERENCES `controle_estoque`.`usuarios` (`id`),
  CONSTRAINT `ck_mov_estoque_tipo`
    CHECK (`tipo` IN ('SALDO_INICIAL', 'AJUSTE', 'ENTRADA', 'SAIDA')),
  CONSTRAINT `ck_mov_estoque_motivo`
    CHECK (`motivo` IS NULL OR `motivo` IN ('AVARIA', 'OUTRO')),
  CONSTRAINT `ck_mov_estoque_quantidade`
    CHECK (`quantidade` >= 0))
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8mb4
COLLATE = utf8mb4_unicode_ci;


-- -----------------------------------------------------
-- Table `controle_estoque`.`avisos_falta`
-- `produto_id`, `produto_sku` e `produto_nome` seguem a mesma regra de
-- movimentacoes_estoque (id do Bling sem FK e copia do momento do aviso).
--
-- `produto_aberto_id` e uma coluna GERADA: guarda o produto_id so quando
-- o aviso esta ABERTO e NULL nos RESOLVIDO. O indice unico sobre ela
-- impede um segundo aviso ABERTO do mesmo produto (o MySQL aceita varios
-- NULL num indice unico, entao varios RESOLVIDO convivem). O MySQL nao
-- tem indice parcial.
-- NAO mapear `produto_aberto_id` na entidade JPA: e uma coluna gerada,
-- e o Hibernate nao deve escreve-la.
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `controle_estoque`.`avisos_falta` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `produto_id` BIGINT NOT NULL,
  `produto_sku` VARCHAR(60) NOT NULL,
  `produto_nome` VARCHAR(150) NOT NULL,
  `usuario_id` INT NOT NULL,
  `status` VARCHAR(20) NOT NULL,
  `observacao` VARCHAR(255) NULL DEFAULT NULL,
  `quantidade_avisos` INT NOT NULL,
  `criado_em` DATETIME NOT NULL,
  `produto_aberto_id` BIGINT GENERATED ALWAYS AS (IF(`status` = 'ABERTO', `produto_id`, NULL)) STORED,
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_avisos_falta_produto_aberto` (`produto_aberto_id` ASC) VISIBLE,
  INDEX `idx_avisos_falta_produto_status` (`produto_id` ASC, `status` ASC) VISIBLE,
  INDEX `fk_avisos_falta_usuario` (`usuario_id` ASC) VISIBLE,
  CONSTRAINT `fk_avisos_falta_usuario`
    FOREIGN KEY (`usuario_id`)
    REFERENCES `controle_estoque`.`usuarios` (`id`),
  CONSTRAINT `ck_avisos_falta_status`
    CHECK (`status` IN ('ABERTO', 'RESOLVIDO')),
  CONSTRAINT `ck_avisos_falta_quantidade`
    CHECK (`quantidade_avisos` >= 1))
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8mb4
COLLATE = utf8mb4_unicode_ci;


-- -----------------------------------------------------
-- Table `controle_estoque`.`auditoria`
-- Registro das acoes que nao sao movimentacao de estoque: quem fez, o
-- que foi feito e sobre qual alvo. Os valores de `acao` e `alvo_tipo`
-- seguem o Apendice A.11 do PLANO-V1-BLING.md e ficam como texto livre
-- aqui; os enums ficam com o B9.
-- `alvo_descricao` tem 255 (e nao 160) porque "<sku> - <nome>" chega a
-- 213 caracteres (60 + 3 + 150).
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `controle_estoque`.`auditoria` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `usuario_id` INT NOT NULL,
  `acao` VARCHAR(40) NOT NULL,
  `alvo_tipo` VARCHAR(30) NOT NULL,
  `alvo_id` BIGINT NULL DEFAULT NULL,
  `alvo_descricao` VARCHAR(255) NULL DEFAULT NULL,
  `detalhe` VARCHAR(500) NULL DEFAULT NULL,
  `criado_em` DATETIME NOT NULL,
  PRIMARY KEY (`id`),
  INDEX `idx_auditoria_usuario` (`usuario_id` ASC) VISIBLE,
  INDEX `idx_auditoria_acao` (`acao` ASC) VISIBLE,
  INDEX `idx_auditoria_criado_em` (`criado_em` ASC) VISIBLE,
  CONSTRAINT `fk_auditoria_usuario`
    FOREIGN KEY (`usuario_id`)
    REFERENCES `controle_estoque`.`usuarios` (`id`))
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8mb4
COLLATE = utf8mb4_unicode_ci;


-- -----------------------------------------------------
-- Table `controle_estoque`.`campanhas`
-- Sem uso na V1; mantida como no v5.
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `controle_estoque`.`campanhas` (
  `id` INT NOT NULL,
  `titulo` VARCHAR(45) NULL,
  `mensagem` VARCHAR(255) NULL,
  `imgUrl` VARCHAR(150) NULL,
  `usuarios_id` INT NOT NULL,
  PRIMARY KEY (`id`),
  INDEX `fk_campanhas_usuarios1_idx` (`usuarios_id` ASC) VISIBLE,
  CONSTRAINT `fk_campanhas_usuarios1`
    FOREIGN KEY (`usuarios_id`)
    REFERENCES `controle_estoque`.`usuarios` (`id`)
    ON DELETE NO ACTION
    ON UPDATE NO ACTION)
ENGINE = InnoDB;


SET SQL_MODE=@OLD_SQL_MODE;
SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS;
SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS;

-- -----------------------------------------------------
-- Carga inicial: perfis de acesso.
-- Todo usuario precisa de um perfil existente. Ids fixos para casar com
-- o seed de demonstracao.
-- -----------------------------------------------------
INSERT INTO `controle_estoque`.`perfis_acesso` (`id`, `nome`, `descricao`) VALUES
  (1, 'Administrador', 'Acesso total ao sistema'),
  (2, 'Operador', 'Acesso as operacoes de estoque')
ON DUPLICATE KEY UPDATE `nome` = VALUES(`nome`), `descricao` = VALUES(`descricao`);
