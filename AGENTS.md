# Bella — instruções para agentes

Este repositório é hexagonal. Qualquer mudança Java deve preservar a regra de dependência. O teste `HexagonalArchitectureTest` falha se a regra for quebrada. Não enfraqueça esse teste para o build passar.

## Pacotes

| Pacote | Papel |
| --- | --- |
| `dev.orion.bella.domain` | Modelo, portas de entrada (`port.in`) e de saída (`port.out`). Java puro. |
| `dev.orion.bella.application` | Casos de uso. Java puro. Implementa as portas de entrada. |
| `dev.orion.bella.adapter.in` | Adaptadores de entrada: REST, WhatsApp, tools de agenda. |
| `dev.orion.bella.adapter.out` | Adaptadores de saída: IA, banco, calendário, WhatsApp, RAG, auth. |
| `dev.orion.bella.adapter.config` | Composition root. Único lugar de produção que instancia serviços de `application`. |

Classes compartilhadas de adaptador (`ConversationContext`, `MutinyReplyStreams`, `ConversationCurrentStudent`) ficam em `dev.orion.bella.adapter`.

## Setas permitidas

```
adapter.in  →  domain.port.in  →  application  →  domain.port.out  ←  adapter.out
                                                      ↑
                                              adapter.config
```

- `domain` depende só de `domain` e da biblioteca padrão Java.
- `application` depende só de `domain`, `application` e da biblioteca padrão Java.
- `adapter.in` chama apenas portas de entrada. Não importa `application`, `adapter.out` nem `domain.port.out`.
- `adapter.out` implementa portas de saída. Não importa `application` nem `domain.port.in`.
- `adapter.config` pode conhecer `application` e as duas famílias de portas, porque monta o grafo.

## Proibido em `domain` e `application`

Não introduza nestes pacotes:

- Quarkus, CDI, Jakarta (`@ApplicationScoped`, `@Inject`, `@Path`, `@Transactional`)
- Mutiny (`Multi`, `Uni`)
- Jackson
- LangChain4j
- Hibernate / Panache / JPA
- `io.quarkus.logging.Log` (use `java.util.logging`)

O stream interno de resposta é `ReplyStream` / `ReplySubscriber`. A conversão para Mutiny fica em `MutinyReplyStreams`, só nos adaptadores.

## Como adicionar comportamento

1. Crie ou estenda uma porta em `domain.port.in` (entrada) ou `domain.port.out` (saída). Portas são interfaces. Exceções de porta podem ser classes.
2. Implemente o caso de uso em `application`, sem anotações de framework.
3. Ligue o serviço em `ApplicationBeans`.
4. O adaptador de entrada chama a porta de entrada. O adaptador de saída implementa a porta de saída.
5. REST devolve DTOs em `adapter.in.rest.dto`. Não devolva `Chat`, `Message`, `UserMessage` nem `AgentMessage`.

## Contrato HTTP que não pode mudar sem pedido explícito

JSON de conversas e memória, lido pela web e pelo VS Code:

- `id`, `title`, `startedAt`
- `messages[].type` com valores `USER` e `AGENT`
- `message`, `copied`, `liked`

SSE de `/bella/chatbot` e `/bella/chat` permanece texto em chunks. Não altere frontend nem a extensão VS Code só para acomodar uma mudança interna.

## Persistência e IA

- Panache e entidades JPA ficam em `adapter.out.persistence`.
- `ChatRepository` implementa só `Repository`. O acesso Panache fica em `ChatPanacheRepository`.
- LangChain4j fica nos adaptadores (`adapter.out.ai`, `adapter.out.rag`, `adapter.out.calendar`, `adapter.in.ai`).
- Agentes LangChain4j (`TeacherAgent`, `AdministrativeAgent`) não vazam para a aplicação. A aplicação usa `TeacherAssistant` e `AdministrativeAssistant`.

## Exceção conhecida

`TeacherSkillsConfigurator` (`adapter.out.ai`) ainda registra `TeacherSchedulingTools` (`adapter.in.ai`). Não espalhe essa dependência. Não crie outras ligações `adapter.out` → `adapter.in`.

## Verificação obrigatória

Antes de encerrar uma mudança Java:

```bash
./mvnw test -DskipFrontend=true -Dtest=dev.orion.bella.architecture.HexagonalArchitectureTest
```

Se o ArchUnit falhar, corrija o código. Não apague regras, não troque `resideInAPackage` por um padrão mais frouxo e não anote `domain`/`application` com frameworks para “fazer funcionar”.
