# Bella

Bella is the virtual assistant of professor Rodrigo Prestes Machado, in the Sistemas para Internet program at IFRS, Porto Alegre campus. She currently covers Construção de Páginas Web II, Programação para Web II, and Validação e Verificação de Sistemas.

## Purpose

Bella is a study chatbot that helps students learn programming and find their way through the program. She helps them understand the material, not skip it, and she gives reliable answers about how the program works.

**Learning without shortcuts.** While studying, students can ask Bella to explain a concept, find the cause of an error, or suggest practice. For graded work, she guides the reasoning but never hands over a finished solution, so the learning stays with the student.

**Answers they can trust.** In the same conversation, students can ask about dates, workload, and rules. These answers come only from official program documents, so students don't have to guess or rely on word of mouth.

## How it works

Students talk to Bella on the website or in Visual Studio Code. WhatsApp is in the codebase and is not available to students at the moment. A classifier reads each message and routes it to the right assistant:

- **Tutor:** programming questions on the three courses she currently covers, including JavaScript, Vue, Quarkus, JWT, JUnit, and exercises. She explains the idea and helps the student reason through it, but does not complete assignments.
- **Document assistant:** questions about the pedagogical project, the curriculum, the academic calendar, the rules, and the professor. It answers only from official documents and the professor's public pages.

In the same chat, students can also book, look up, move, or cancel an online meeting with the professor.

```mermaid
flowchart LR
  student[Student]
  web[Website]
  vscode[VS Code]
  router[Classifier]
  teacher[Programming tutor]
  admin[Course assistant]
  student --> web
  student --> vscode
  web --> router
  vscode --> router
  router --> teacher
  router --> admin
```

The website is a Vue 3 app with Vuetify. The VS Code extension has its own chat in the editor sidebar. Students install it from the Visual Studio Marketplace or Open VSX; the sources and the store README live in [`vscode/`](vscode/README.md). Sign in uses [Orion Users](https://github.com/orion-services/users) 0.0.9, with email and password, and two-factor authentication. After registration, the student confirms the email before opening conversations. The server is Quarkus.

<p align="center">
  <img src="docs/screenshots/login.png" width="220" alt="Sign in" />
  <img src="docs/screenshots/conversations.png" width="220" alt="Conversations" />
  <img src="docs/screenshots/chat.png" width="220" alt="Chat" />
</p>

## Documentation

The documentation site lives in [`docs/`](docs/index.md) and is published at [bella.orion-services.dev/docs](https://bella.orion-services.dev/docs). It presents the project and its [features](docs/features/features.md):

- [Getting started](docs/features/getting-started.md)
- [Programming tutor](docs/features/programming-tutor.md)
- [Administrative assistant](docs/features/administrative-assistant.md)
- [Web chat](docs/features/web-chat.md)
- [VS Code](docs/features/vscode.md)
- [Authentication](docs/features/authentication.md)
- [Scheduling](docs/features/scheduling.md)
- [Privacy](docs/features/privacy.md)
- [FAQ](docs/features/faq.md)

The server, website, WhatsApp channel, and documentation share [`CHANGELOG.md`](CHANGELOG.md). The VS Code extension has [`vscode/CHANGELOG.md`](vscode/CHANGELOG.md). Both start at 0.1.0.

Production deploy is described in [docs/aws.md](docs/aws.md).

To read the site locally you need Ruby 3 or newer. The Ruby that ships with macOS is 2.6 and cannot install these gems. Homebrew Ruby is enough; `ruby -v` should not say 2.6.

```shell
cd docs && bundle install && bundle exec jekyll serve
```

Open <http://127.0.0.1:4000>.

## Documents

Bella accepts three kinds of documents: plain text (for example Markdown), PDF files, and URLs. Text files and PDFs are read from the folder in `rag.location`. Discipline URLs are listed in `rag.scrape.urls` and converted to Markdown. Professor URLs are listed in `rag.scrape.course.urls`. On startup, Bella indexes all of them and stores the chunks in two separate corpora. Each message is searched in one corpus only. Programming questions use the discipline pages. Questions about the program and the professor use the course corpus.

Both lists live in [application.properties](src/main/resources/application.properties).

### Program corpus

The program corpus holds two local files and four public pages of the professor. [ppc-sistemas-para-internet.md](src/main/resources/rag/ppc-sistemas-para-internet.md) is the pedagogical project of the Sistemas para Internet technology program at IFRS, Porto Alegre campus, dated December 2025. [calendario.md](src/main/resources/rag/calendario.md) is the 2027 academic calendar for subsequent and higher-education courses at the same campus, approved by CONCAMP on 8 December 2026.

Professor pages:

- [About](https://rpmhub.dev/)
- [Courses](https://rpmhub.dev/disciplinas.html)
- [Projects](https://rpmhub.dev/projetos.html)
- [Publications](https://rpmhub.dev/publicacoes.html)

### Discipline corpus

The discipline corpus is scraped from the course sites and stored as Markdown.

#### Construção de Páginas Web II

- [Home](https://cpw2.rpmhub.dev/)
- [Introdução](https://cpw2.rpmhub.dev/introducao/introducao.html)
- [Variáveis](https://cpw2.rpmhub.dev/variaveis/variaveis.html)
- [Tipos](https://cpw2.rpmhub.dev/tipos/tipos.html)
- [Operadores](https://cpw2.rpmhub.dev/operadores/operadores.html)
- [Estruturas de controle](https://cpw2.rpmhub.dev/controle/controle.html)
- [Funções](https://cpw2.rpmhub.dev/funcoes/funcoes.html)
- [DOM](https://cpw2.rpmhub.dev/dom/dom.html)
- [AJAX](https://cpw2.rpmhub.dev/ajax/ajax.html)
- [Promise](https://cpw2.rpmhub.dev/promise/promise.html)
- [Vue](https://cpw2.rpmhub.dev/vuejs/vuejs.html)
- [Componentes](https://cpw2.rpmhub.dev/vuejs/components.html)
- [Slots](https://cpw2.rpmhub.dev/vuejs/slots.html)
- [Nuxt](https://cpw2.rpmhub.dev/vuejs/nuxt.html)
- [Exercícios de Vue](https://cpw2.rpmhub.dev/exercicios/vue.html)
- [Orientação a objetos](https://cpw2.rpmhub.dev/objetos/objeto.html)
- [Web Storage](https://cpw2.rpmhub.dev/web-storage/web-storage.html)
- [Node e npm](https://cpw2.rpmhub.dev/node/node.html)
- [HTTP](https://cpw2.rpmhub.dev/http/http.html)
- [Simulador de HTTP](https://cpw2.rpmhub.dev/http/)
- [Simulado da 1ª parte](https://cpw2.rpmhub.dev/exercicios/simulados.html)
- [Exercícios da 1ª avaliação](https://cpw2.rpmhub.dev/exercicios/indice-1a-avaliacao.html)
- [Simulado da 2ª parte](https://cpw2.rpmhub.dev/exercicios/simulados2.html)
- [Exercícios da 2ª avaliação](https://cpw2.rpmhub.dev/exercicios/indice-2a-avaliacao.html)
- [Enunciado do projeto](https://cpw2.rpmhub.dev/projeto/enunciado.html)
- [Rubrica de avaliação](https://cpw2.rpmhub.dev/projeto/rubrica.html)

#### Programação para Web II

- [Home](https://pw2.rpmhub.dev/)
- [Ambiente](https://pw2.rpmhub.dev/topicos/ambiente/ambiente.html)
- [Conteúdos de terceiros](https://pw2.rpmhub.dev/topicos/terceiros/terceiros.html)
- [CRUD com Web Services](https://pw2.rpmhub.dev/tutorials/crudws.html)
- [Instalação do Quarkus](https://pw2.rpmhub.dev/topicos/quarkus-install/install.html)
- [Questões: instalação do Quarkus](https://pw2.rpmhub.dev/topicos/quarkus-install/questions.html)
- [Microsserviços](https://pw2.rpmhub.dev/topicos/microservices/introduction.html)
- [Questões: microsserviços](https://pw2.rpmhub.dev/topicos/microservices/questions.html)
- [Web Services](https://pw2.rpmhub.dev/topicos/webservices/webservices.html)
- [Questões: Web Services](https://pw2.rpmhub.dev/topicos/webservices/questions.html)
- [Rest Client](https://pw2.rpmhub.dev/topicos/rest-client/rest-client.html)
- [Questões: Rest Client](https://pw2.rpmhub.dev/topicos/rest-client/questions.html)
- [JSON Web Token](https://pw2.rpmhub.dev/topicos/jwt/jwt.html)
- [Questões: JWT](https://pw2.rpmhub.dev/topicos/jwt/questions.html)
- [Configuration](https://pw2.rpmhub.dev/topicos/configuration/configuration.html)
- [Questões: configuration](https://pw2.rpmhub.dev/topicos/configuration/questions.html)
- [Health](https://pw2.rpmhub.dev/topicos/health/health.html)
- [Questões: health](https://pw2.rpmhub.dev/topicos/health/questions.html)
- [Metrics](https://pw2.rpmhub.dev/topicos/metrics/metrics.html)
- [Questões: metrics](https://pw2.rpmhub.dev/topicos/metrics/questions.html)
- [Fault Tolerance](https://pw2.rpmhub.dev/topicos/fault/fault.html)
- [Questões: Fault Tolerance](https://pw2.rpmhub.dev/topicos/fault/questions.html)
- [Simulador: Bulkhead](https://pw2.rpmhub.dev/topicos/fault/bulkhead/)
- [Simulador: Circuit Breaker](https://pw2.rpmhub.dev/topicos/fault/circuit/)
- [Trace e Log](https://pw2.rpmhub.dev/topicos/logging/logging.html)
- [Questões: Trace e Log](https://pw2.rpmhub.dev/topicos/logging/questions.html)
- [Hibernate e Panache](https://pw2.rpmhub.dev/topicos/jpa/hibernate.html)
- [Programação reativa](https://pw2.rpmhub.dev/topicos/reactive/reactive.html)
- [Simulados](https://pw2.rpmhub.dev/simulados.html)
- [Simulado da 1ª avaliação](https://pw2.rpmhub.dev/topicos/exercicios/simulado.html)
- [Exercícios de WS, Rest e JWT](https://pw2.rpmhub.dev/topicos/exercicios/exercicios-ws-rest-jwt.html)
- [Simulado da 2ª avaliação](https://pw2.rpmhub.dev/topicos/exercicios/simulado2.html)
- [Exercícios de configuração, observabilidade e JPA](https://pw2.rpmhub.dev/topicos/exercicios/exercicios-config-observabilidade-jpa.html)
- [Estudo por projeto](https://pw2.rpmhub.dev/estudo-por-projeto.html)
- [Enunciado do projeto](https://pw2.rpmhub.dev/topicos/projeto/enunciado.html)
- [Rubrica de avaliação](https://pw2.rpmhub.dev/topicos/projeto/rubrica.html)

#### Validação e Verificação de Sistemas

- [Home](https://vvs.rpmhub.dev/)
- [Ambiente](https://vvs.rpmhub.dev/ambiente/ambiente.html)
- [Introdução](https://vvs.rpmhub.dev/introducao/introducao.html)
- [Análise estática](https://vvs.rpmhub.dev/estatica/estatica.html)
- [Maven](https://vvs.rpmhub.dev/maven/maven.html)
- [Questões: Maven](https://vvs.rpmhub.dev/maven/questions.html)
- [PMD e Checkstyle](https://vvs.rpmhub.dev/pmd/pmd.html)
- [Sonar](https://vvs.rpmhub.dev/sonar/sonar.html)
- [Teste de desenvolvimento](https://vvs.rpmhub.dev/desenvolvimento/teste.html)
- [Teste unitário](https://vvs.rpmhub.dev/unitario/junit.html)
- [Mock](https://vvs.rpmhub.dev/unitario/mock.html)
- [Teste de componente](https://vvs.rpmhub.dev/componente/componente.html)
- [Questões: componente](https://vvs.rpmhub.dev/componente/questions.html)
- [Rest Assured](https://vvs.rpmhub.dev/componente/restassured.html)
- [Teste de estresse com K6](https://vvs.rpmhub.dev/carga/carga.html)
- [JaCoCo](https://vvs.rpmhub.dev/jacoco/jacoco.html)
- [Teste de sistema](https://vvs.rpmhub.dev/sistema/sistema.html)
- [Cypress](https://vvs.rpmhub.dev/cypress/cypress.html)
- [Selenium](https://vvs.rpmhub.dev/selenium/selenium.html)
- [Playwright](https://vvs.rpmhub.dev/playwirght/playwright.html)
- [Questões: Playwright](https://vvs.rpmhub.dev/playwirght/questions.html)
- [Arquitetura hexagonal](https://vvs.rpmhub.dev/hexagonal/hexagonal.html)
- [Simulador: arquitetura hexagonal](https://vvs.rpmhub.dev/hexagonal/simulador.html)
- [Simulador v1: arquitetura hexagonal](https://vvs.rpmhub.dev/hexagonal/simulador-v1.html)
- [Exercícios de teste](https://vvs.rpmhub.dev/exercicios/exerciciosTeste.html)
- [Teste de lançamento e integração contínua](https://vvs.rpmhub.dev/lancamento/lancamento.html)
- [Teste de lançamento](https://vvs.rpmhub.dev/usuario/usuario.html)
- [Temas relacionados](https://vvs.rpmhub.dev/perifericos/perifericos.html)
- [Simulados](https://vvs.rpmhub.dev/exercicios/simulados.html)
- [Simulado 1](https://vvs.rpmhub.dev/exercicios/simulado1.html)
- [Exercícios do simulado 1](https://vvs.rpmhub.dev/exercicios/simulado1-exercicios.html)
- [Simulado 2](https://vvs.rpmhub.dev/exercicios/simulado2.html)
- [Exercícios do simulado 2](https://vvs.rpmhub.dev/exercicios/simulado2-exercicios.html)
- [Estudo por projeto](https://vvs.rpmhub.dev/projeto/projeto.html)
- [Enunciado do projeto](https://vvs.rpmhub.dev/projeto/enunciado.html)
- [Rubrica de avaliação](https://vvs.rpmhub.dev/projeto/rubrica.html)

## Running locally

You need Java 25, Docker, and an OpenAI API key. Docker starts Orion Users and the databases Bella uses in development.

1. Clone this repository.
2. Copy `.env.example` to `.env`. Set `POSTGRES_PASSWORD` and `OPENAI_API_KEY`. For local email confirmation, set `ORION_USERS_EMAIL_VALIDATION_URL` to `http://localhost:8082/users/validateEmail`.
3. Copy `frontend/.env.example` to `frontend/.env`. The example already points Orion Users at `http://localhost:8082`.
4. Start the application.

```shell
./mvnw quarkus:dev
```

The first start builds Orion Users 0.0.9 and can take several minutes. Later starts reuse that image. Open <http://localhost:8080>. Quarkus builds the Vue app on startup and serves it. You do not need a separate `npm run dev` for normal use.

Development uses the same OpenAI models as production. The teacher, the classifier, the prompt-injection detector and the administrative agent use `gpt-6-luna`. The teacher keeps the default chat model, and the other services keep the named `simple` model, so either slot can switch to a different model later. Embeddings use `text-embedding-3-small`. If a local Postgres database still has an embeddings table from the previous 384 dimension model, drop that table once. Startup can then recreate it at 1536 dimensions.

The Vue build runs once, when `./mvnw quarkus:dev` starts. If you edit anything under `frontend/src` while development mode is already running, stop it and start it again. Live reload watches `src/main/java` and `src/main/resources` only.

If you want instant reload while you work on Vue components, run this in `frontend`:

```shell
npm run dev
```

Vite then serves the interface at <http://localhost:5173> and proxies API calls to port 8080. That server is only a convenience for frontend work.

The test profile does not start Orion Users. Tests use OpenAI `gpt-6-luna` for chat and the local MiniLM model for embeddings.

In development mode, the Quarkus Dev UI is at <http://localhost:8080/q/dev/>.

### Package a jar

```shell
./mvnw package
```

Run the result with `java -jar target/quarkus-app/quarkus-run.jar`. Dependencies are copied into `target/quarkus-app/lib/`. This is not an uber jar.

### Native executable

With GraalVM installed:

```shell
./mvnw package -Dnative
```

Without GraalVM, build inside a container:

```shell
./mvnw package -Dnative -Dquarkus.native.container-build=true
```

Run it with `./target/bella-0.1.2-runner`.

Production for students runs from the `Scaffolding` branch on an EC2 instance in São Paulo (`sa-east-1`) at [bella.orion-services.dev](https://bella.orion-services.dev). The `main` branch deploys to a second instance without a custom domain. See [docs/aws.md](docs/aws.md).
