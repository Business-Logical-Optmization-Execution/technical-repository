# B0 — Configuração e base dos testes

**Cards:** #92, #96, #88 · **Responsável:** Lesly  
**Contrato:** [B0 e Apêndice E](../../PLANO-V1-BLING.md#exercício-b0--configuração-)  
**Entrega para:** todos do backend e Mauro (I1)

## Posso começar quando

A base comum for anunciada. B0 não depende de B1 nem B3.

## Posso concluir quando

A aplicação aceita configuração padrão e por ambiente; o backend depende do healthcheck do mock; `mvnw verify` executa **pelo menos um teste** e gera relatório JaCoCo. Zero testes executados é falha, não sucesso.

## Caminhos

- `backend/backend/blox/pom.xml`
- `backend/backend/blox/src/main/resources/application.properties`
- `docker-compose.yml` e `.env.example`
- `backend/backend/blox/src/test/java`

## Faça e confira

1. **Faça:** mapeie URL, token e timeouts conforme E.2.
   **Confira:** fora do Docker usa `localhost:3002`; no compose usa `bling-mock:3002`.
2. **Faça:** acrescente as variáveis ao backend e a dependência saudável do mock.
   **Confira:** valores secretos não entram no Git.
3. **Faça:** configure JUnit/Surefire para falhar se nenhum teste for descoberto e JaCoCo para preparar agente e gerar relatório.
   **Confira:** `mvnw.cmd verify` mostra quantidade de testes maior que zero e cria `target/site/jacoco/`.
4. **Faça:** teste defaults e sobrescrita por ambiente.
   **Confira:** o teste prova valores, não apenas que o contexto sobe.

## Dependências

JUnit, Mockito e JaCoCo são ferramentas obrigatórias do projeto ([seção 0.1 do plano](../../PLANO-V1-BLING.md#01-o-que-muda-em-relação-ao-plano-frontendmd)): configure-as sem pedir autorização. JUnit, Mockito e `spring-test` já vêm pelos starters de teste do `pom.xml` (`spring-boot-starter-*-test`); não duplique o que o BOM do Spring Boot gerencia. Qualquer outra biblioteca ou plugin exige mostrar a necessidade e a alternativa e ter aprovação da pessoa responsável pela tarefa.

## Alternativa simples

Use propriedades tipadas e os plugins Maven existentes. Não crie carregador de `.env` em Java.
