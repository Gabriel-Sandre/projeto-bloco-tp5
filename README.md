# Gestão de Programas de Estágio

[![CI](https://github.com/Gabriel-Sandre/projeto-bloco-tp5/actions/workflows/ci.yml/badge.svg)](https://github.com/Gabriel-Sandre/projeto-bloco-tp5/actions/workflows/ci.yml)

API em **Java 25 e Spring Boot** que acompanha um estágio do começo ao fim: vaga, candidatura,
entrevista, contrato, avaliações e encerramento. São quatro perfis (RH, gestor, coordenador e
estudante), e cada um só faz o que lhe cabe.

Projeto de Bloco do curso de Análise e Desenvolvimento de Sistemas do Instituto Infnet, feito por
Gabriel Sandre.

## As regras que a API protege

| Regra | O que impede |
|---|---|
| RN01 | Estudante com contrato em vigor não se candidata nem é selecionado para outra vaga |
| RN02 | Contratação ou prorrogação não passa da duração máxima do programa |
| RN03 | Sem o vínculo confirmado pela instituição de ensino, não há contrato |
| RN04 | Avaliação vencida e não feita bloqueia prorrogar e efetivar |

As regras ficam nos `services`, com 23 testes em JUnit 5. A coleção `estagio-bruno` tem mais 35
requisições, incluindo os caminhos de erro (400, 401 e 403).

## Como o código está dividido

* `estagio-api`: o back-end (API REST). Tem as regras de negócio e grava tudo em CSV.
* `estagio-cli`: o programa de console. Só lê o teclado, chama a API e mostra a resposta.

Documentos: a pasta `docs` tem os PDFs dos TP1 a TP4, corrigidos e atualizados para o sistema
implementado (também estão anexados ao PDF da entrega do TP5).

Extras: `estagio-bruno` (testes da API no Bruno) e uma tela web simples que abre em
`http://localhost:8080` quando a API está rodando.

## Como rodar

Precisa do JDK 25 ou mais novo.

1. Abrir a pasta `estagio-api` no IntelliJ e rodar `EstagioApiApplication` (porta 8080), ou usar
   `./mvnw spring-boot:run` no terminal.
2. Abrir a pasta `estagio-cli` em outra janela e rodar `Main`.
3. Entrar com um usuário de exemplo:

| Perfil | Email | Senha |
|---|---|---|
| RH | marina@empresa.com | rh123 |
| Gestor | carlos@empresa.com | gestor123 |
| Coordenador | ricardo@ufexemplo.edu.br | coord123 |
| Estudante com contrato | ana@email.com | aluno123 |
| Estudante sem contrato | carla@email.com | aluno123 |

Os testes rodam com `mvnw test` dentro de `estagio-api` (23 testes). Para voltar aos dados
de exemplo, é só apagar a pasta `estagio-api/dados`.

## Roteiro da apresentação (uns 5 minutos)

1. **Arquitetura (30 s):** CLI -> API REST -> serviços -> arquivos CSV.
2. **RH (marina):** opção 15 (verificar prazos) e 23 (notificações): a avaliação da Ana está atrasada.
3. **Regra RN04:** ainda como RH, opção 13 (efetivar contrato 1). A API bloqueia, porque a avaliação está vencida.
4. **Gestor (carlos):** opção 11 (avaliações pendentes) e 12 (concluir a avaliação 1, nota 8,5).
5. **RH de novo:** opção 12 (prorrogar o contrato 1) funciona agora.
6. **Estudante (ana):** opção 2 (candidatar-se) é bloqueada pela RN01, porque ela já tem contrato.
7. **Testes (1 min):** mostrar o `mvnw test` verde e, se der tempo, a coleção do Bruno.

## Limitações

* Os dados ficam em CSV, como o trabalho pedia. O arquivo inteiro é regravado a cada mudança, então
  não serve para muitos usuários ao mesmo tempo. O próximo passo seria trocar por PostgreSQL.
* As senhas são gravadas em texto puro no CSV. Num sistema real, o mínimo seria hash com salt, como no
  [helpdesk-aspnet-mvc](https://github.com/Gabriel-Sandre/helpdesk-aspnet-mvc).
