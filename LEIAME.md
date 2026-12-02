# TP5 - Sistema de Gestão de Programas de Estágio

Gabriel Sandre - Projeto de Bloco (entrega final)

São dois projetos Java:

* `estagio-api`: o back-end (API REST com Spring Boot). Tem as regras de negócio e grava tudo em CSV.
* `estagio-cli`: o programa de console. Só lê o teclado, chama a API e mostra a resposta.

Documentos: a pasta `docs` tem os PDFs dos TP1 a TP4, corrigidos e atualizados para o sistema
implementado (também estão anexados ao PDF da entrega do TP5).

Extras: `estagio-bruno` (testes da API no Bruno) e uma tela web simples que abre em
`http://localhost:8080` quando a API está rodando.

## Como rodar

1. Abrir a pasta `estagio-api` no IntelliJ e rodar `EstagioApiApplication` (porta 8080).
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
