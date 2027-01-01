---
layout: default
title: Início
nav_order: 1
---

# Orion Bella

<div class="bella-hero">
<img src="{{ '/assets/images/logo.png' | relative_url }}" alt="Mascote da Bella" />
<p>A Bella é a companheira de estudos do professor Rodrigo Prestes Machado, no curso de Sistemas para Internet do IFRS, campus Porto Alegre. Ela ajuda a aprender Construção de Páginas Web II, Programação para Web II e Validação e Verificação de Sistemas, a encontrar respostas oficiais sobre o curso e a marcar atendimento. Ela guia o trabalho. Ela não entrega a solução pronta.</p>
</div>

Abra a Bella em [https://bella.orion-services.dev](https://bella.orion-services.dev).

<div class="bella-cta" markdown="1">
  [Abrir a Bella](https://bella.orion-services.dev){: .btn .btn-primary }
  [Primeiros passos]({% link features/getting-started.md %}){: .btn }
  [VS Code Marketplace](https://marketplace.visualstudio.com/items?itemName=orion-services.bella-vscode){: .btn }
</div>

## Comece no lugar em que você já estuda

<div class="bella-channels">
<div class="bella-card">
<p><strong>Site</strong></p>
<p>Crie uma conta, confirme o e-mail e estude no navegador.</p>
</div>
<div class="bella-card">
<p><strong>VS Code</strong></p>
<p>Mantenha o chat ao lado do código. Anexe o projeto ou um trecho quando a Bella precisar ver.</p>
</div>
<div class="bella-card">
<p><strong>Estudo com um plano</strong></p>
<p>Em um exercício, a Bella monta o plano com você e faz a próxima pergunta útil.</p>
</div>
</div>

## Como funciona

```mermaid
flowchart TB
  accTitle: Como a Bella encaminha uma pergunta
  accDescr: O aluno usa o site ou o VS Code. Um classificador envia a pergunta para a tutora de programação ou para a assistente do curso.
  student[Aluno]
  web[Site]
  vscode[VS Code]
  router[Classificador]
  teacher[Tutora de programação]
  admin[Assistente do curso]
  student --> web
  student --> vscode
  web --> router
  vscode --> router
  router --> teacher
  router --> admin
```

1. Você pergunta no site ou no VS Code.
2. A Bella lê a mensagem.
3. A pergunta vai para a tutora de programação ou para a assistente do curso.

O WhatsApp existe no código, mas não está disponível para os alunos.

## Estudo com um plano

Quando você traz um exercício, a Bella não pula para a resposta. Ela ajuda a montar um plano, um passo de cada vez:

```mermaid
flowchart TB
  accTitle: Plano de estudo de um exercício
  accDescr: Entender o problema, dividir em passos, planejar o teste, acompanhar a tentativa e avaliar o resultado.
  understand[Entender o problema]
  split[Dividir em passos]
  testPlan[Planejar o teste]
  follow[Acompanhar a tentativa]
  review[Avaliar o resultado]
  understand --> split
  split --> testPlan
  testPlan --> follow
  follow --> review
```

1. Entender o problema.
2. Dividir em passos.
3. Planejar o teste.
4. Acompanhar a tentativa.
5. Avaliar o resultado.

Ela pergunta o que o problema pede, como você dividiria e como vai saber que um passo funciona. Se você travar, ela dá uma dica mais concreta. O aprendizado fica com você.

## Veja a Bella em ação

<div class="bella-shots">
  <figure>
    <a target="_blank" rel="noopener noreferrer" href="{{ '/screenshots/login.png' | relative_url }}">
      <img src="{{ '/screenshots/login.png' | relative_url }}" alt="Tela de entrar na Bella" />
    </a>
    <figcaption>Entre com a conta que você criou</figcaption>
  </figure>
  <figure>
    <a target="_blank" rel="noopener noreferrer" href="{{ '/screenshots/conversations.png' | relative_url }}">
      <img src="{{ '/screenshots/conversations.png' | relative_url }}" alt="Lista de conversas salvas" />
    </a>
    <figcaption>Volte às mesmas conversas</figcaption>
  </figure>
  <figure>
    <a target="_blank" rel="noopener noreferrer" href="{{ '/screenshots/chat.png' | relative_url }}">
      <img src="{{ '/screenshots/chat.png' | relative_url }}" alt="Conversa com a Bella" />
    </a>
    <figcaption>Pergunte, leia e continue estudando</figcaption>
  </figure>
</div>

<figure class="bella-shot-wide">
  <a target="_blank" rel="noopener noreferrer" href="{{ '/screenshots/vscode-chat.png' | relative_url }}">
    <img src="{{ '/screenshots/vscode-chat.png' | relative_url }}" alt="Chat da Bella na barra lateral do VS Code" />
  </a>
  <figcaption>Converse com a Bella na barra lateral do VS Code. Clique na imagem para ampliar.</figcaption>
</figure>

## Por que os alunos usam

**Aprender sem atalho.** Peça uma explicação, a causa de um erro ou um exercício. Em trabalho avaliado, ela fica no raciocínio.

**Respostas em que dá para confiar.** A busca nos documentos oficiais usa as páginas do professor, [cpw2.rpmhub.dev](https://cpw2.rpmhub.dev), [pw2.rpmhub.dev](https://pw2.rpmhub.dev) e [vvs.rpmhub.dev](https://vvs.rpmhub.dev). Datas, carga horária e regras vêm dos documentos oficiais do curso.

**Atendimento na mesma conversa.** Marque, consulte, remarque ou cancele um Google Meet com o professor.

As páginas de [Funcionalidades]({% link features/features.md %}) mostram cada parte dessa experiência. Se for a primeira vez, comece pelos [primeiros passos]({% link features/getting-started.md %}).
