# Bella

Bella supports programming classes. She is the virtual tutor for Construção de Páginas Web II, in the Sistemas para Internet program at IFRS, Porto Alegre campus.

## Purpose

Bella is a study chatbot that helps students learn programming and find their way through the program. She helps them understand the material, not skip it, and she gives reliable answers about how the program works.

**Learning without shortcuts.** While studying, students can ask Bella to explain a concept, find the cause of an error, or suggest practice. For graded work, she guides the reasoning but never hands over a finished solution, so the learning stays with the student.

**Answers they can trust.** In the same conversation, students can ask about dates, workload, and rules. These answers come only from official program documents, so students don't have to guess or rely on word of mouth.

## How it works

Students talk to Bella on the website or on WhatsApp. A classifier reads each message and routes it to the right assistant:

- **Tutor:** programming questions on JavaScript, the DOM, Vue, HTTP, Node, and exercises. She explains the idea and helps the student reason through it, but does not complete assignments.
- **Document assistant:** questions about the pedagogical project, the curriculum, the academic calendar, and the rules. It answers only from official documents.

```mermaid
flowchart LR
  student[Student]
  web[Website]
  whatsapp[WhatsApp]
  router[Classifier]
  teacher[Programming tutor]
  admin[Course assistant]
  student --> web
  student --> whatsapp
  web --> router
  whatsapp --> router
  router --> teacher
  router --> admin
```

The website is a Vue 3 app with Vuetify. Sign in uses [Orion Users](https://github.com/orion-services/users), with email and password, Google, and two factor authentication. The server is Quarkus.

<p align="center">
  <img src="docs/screenshots/login.png" width="220" alt="Sign in" />
  <img src="docs/screenshots/conversations.png" width="220" alt="Conversations" />
  <img src="docs/screenshots/chat.png" width="220" alt="Chat" />
</p>

## Documentation

The documentation site lives in [`docs/`](docs/index.md). It presents the project and its [features](docs/features/features.md):

- [Programming tutor](docs/features/programming-tutor.md)
- [Administrative assistant](docs/features/administrative-assistant.md)
- [Web chat](docs/features/web-chat.md)
- [WhatsApp](docs/features/whatsapp.md)
- [Authentication](docs/features/authentication.md)
- [Scheduling](docs/features/scheduling.md)

Production deploy is described in [docs/aws.md](docs/aws.md).

To read the site locally you need Ruby 3 or newer. The Ruby that ships with macOS is 2.6 and cannot install these gems. Homebrew Ruby is enough; `ruby -v` should not say 2.6.

```shell
cd docs && bundle install && bundle exec jekyll serve
```

Open <http://127.0.0.1:4000>.

## Documents

Bella accepts three kinds of documents: plain text (for example Markdown), PDF files, and URLs. Text files and PDFs are read from the folder in `rag.location`. URLs are listed in `rag.scrape.urls` and converted to Markdown. On startup, Bella indexes all of them and stores the chunks in two separate corpora. Each message is searched in one corpus only. Programming questions use the discipline pages. Questions about the program use the institutional documents.

Both lists live in [application.properties](src/main/resources/application.properties).

### Program corpus

The program corpus holds two local files. [ppc-sistemas-para-internet.md](src/main/resources/rag/ppc-sistemas-para-internet.md) is the pedagogical project of the Sistemas para Internet technology program at IFRS, Porto Alegre campus, dated December 2025. [calendario.md](src/main/resources/rag/calendario.md) is the 2027 academic calendar for subsequent and higher-education courses at the same campus, approved by CONCAMP on 8 December 2026.

### Discipline corpus

The discipline corpus is scraped from [cpw2.rpmhub.dev](https://cpw2.rpmhub.dev) and stored as Markdown. The list follows the course menu.

JavaScript básico:

- [Introdução](https://cpw2.rpmhub.dev/introducao/introducao.html)
- [Variáveis](https://cpw2.rpmhub.dev/variaveis/variaveis.html)
- [Tipos](https://cpw2.rpmhub.dev/tipos/tipos.html)
- [Operadores](https://cpw2.rpmhub.dev/operadores/operadores.html)
- [Estruturas de controle](https://cpw2.rpmhub.dev/controle/controle.html)
- [Funções](https://cpw2.rpmhub.dev/funcoes/funcoes.html)
- [DOM](https://cpw2.rpmhub.dev/dom/dom.html)
- [AJAX](https://cpw2.rpmhub.dev/ajax/ajax.html)

Frameworks:

- [Promise](https://cpw2.rpmhub.dev/promise/promise.html)
- [Vue](https://cpw2.rpmhub.dev/vuejs/vuejs.html)
- [Componentes](https://cpw2.rpmhub.dev/vuejs/components.html)
- [Exercícios de Vue](https://cpw2.rpmhub.dev/exercicios/vue.html)

Conceitos transversais:

- [Orientação a objetos](https://cpw2.rpmhub.dev/objetos/objeto.html)
- [Web Storage](https://cpw2.rpmhub.dev/web-storage/web-storage.html)

Simulados:

- [Simulado da 1ª parte](https://cpw2.rpmhub.dev/exercicios/simulados.html)
- [Exercícios da 1ª avaliação](https://cpw2.rpmhub.dev/exercicios/indice-1a-avaliacao.html)
- [Simulado da 2ª parte](https://cpw2.rpmhub.dev/exercicios/simulados2.html)
- [Exercícios da 2ª avaliação](https://cpw2.rpmhub.dev/exercicios/indice-2a-avaliacao.html)

Estudo por projeto:

- [Enunciado do projeto](https://cpw2.rpmhub.dev/projeto/enunciado.html)
- [Rubrica de avaliação](https://cpw2.rpmhub.dev/projeto/rubrica.html)

## Running locally

You need Java 25, Docker, and an OpenAI API key. Docker starts Orion Users and the databases Bella uses in development.

1. Clone this repository.
2. Copy `.env.example` to `.env`. Set `POSTGRES_PASSWORD` and `OPENAI_API_KEY`. For local email confirmation, set `ORION_USERS_EMAIL_VALIDATION_URL` to `http://localhost:8082/users/validateEmail`.
3. Copy `frontend/.env.example` to `frontend/.env`. The example already points Orion Users at `http://localhost:8082`.
4. Start the application.

```shell
./mvnw quarkus:dev
```

The first start builds Orion Users and can take several minutes. Later starts reuse that image when `main` has not changed. Open <http://localhost:8080>. Quarkus builds the Vue app on startup and serves it. You do not need a separate `npm run dev` for normal use.

Development uses the same OpenAI models as production. The teacher uses `gpt-6.3-astra`. The classifier, the prompt-injection detector and the administrative agent use `gpt-6-luna`. Embeddings use `text-embedding-3-small`. If a local Postgres database still has an embeddings table from the previous 384 dimension model, drop that table once. Startup can then recreate it at 1536 dimensions.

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

Run it with `./target/bella-1.0.0-runner`.

Production runs on a single EC2 instance in São Paulo (`sa-east-1`). See [docs/aws.md](docs/aws.md).
