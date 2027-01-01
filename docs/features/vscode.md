---
layout: default
title: VS Code
parent: Funcionalidades
nav_order: 6
---

# VS Code

Mantenha a Bella ao lado do código. A extensão abre um chat na barra lateral secundária, à direita do Visual Studio Code, com respostas em fluxo, tabelas, links e fórmulas. As mesmas conversas aparecem no [site](https://bella.orion-services.dev).

A extensão pede VS Code 1.106 ou mais novo.

<figure class="bella-shot-wide">
  <a target="_blank" rel="noopener noreferrer" href="{{ '/screenshots/vscode-chat.png' | relative_url }}">
    <img src="{{ '/screenshots/vscode-chat.png' | relative_url }}" alt="Chat da Bella na barra lateral do VS Code" />
  </a>
  <figcaption>Converse com a Bella na barra lateral do VS Code. Clique na imagem para ampliar.</figcaption>
</figure>

## Instalar e entrar

1. No VS Code, abra Extensões e busque **Bella**, do publicador **orion-services**.
2. Ou abra a loja:

<div class="bella-cta" markdown="1">
  [Visual Studio Marketplace](https://marketplace.visualstudio.com/items?itemName=orion-services.bella-vscode){: .btn .btn-primary }
  [Open VSX](https://open-vsx.org/extension/orion-services/bella-vscode){: .btn }
</div>

3. Crie a conta no [site da Bella](https://bella.orion-services.dev) e confirme o e-mail.
4. Se a barra da Bella não aparecer, abra a barra lateral secundária: **Exibir > Aparência > Barra lateral secundária**, ou o ícone da Bella na barra de atividades.
5. Clique em **Sign in** / **Entrar**. O navegador abre a página do Orion Users. Entre com o e-mail e a senha e, se a conta pedir, com o código de 6 dígitos. Depois o navegador devolve a sessão ao VS Code.
6. Se o e-mail ainda não foi confirmado, a extensão pede para confirmar a conta no site da Bella. Depois disso, entre de novo.

Os endereços do servidor precisam usar HTTPS. `http://localhost` e `http://127.0.0.1` também são aceitos. Esses endereços ficam nas configurações do usuário. Se a pasta do projeto tentar mudá-los, a extensão ignora o endereço do workspace e avisa.

## Anexar código

- **Attach project** / **Anexar projeto**, o comando `\project` ou **Bella: Attach project** envia o projeto aberto na próxima pergunta.
- **Add to Bella** / **Adicionar à Bella**, o menu de contexto do editor ou do terminal, ou `Ctrl+Alt+A` (`Cmd+Alt+A` no macOS) anexa o trecho selecionado.
- Projeto e seleção não vão juntos na mesma pergunta. Remova um anexo antes de acrescentar o outro.
- Entram arquivos de texto do projeto, como `.js`, `.vue`, `.java`, `.md` e `.json`. Ficam de fora `.git`, `node_modules`, `target`, `dist`, `.env`, `credentials.json` e keystores.
- Antes do envio, a extensão mostra quantos arquivos vão e pede confirmação.

O chat segue o idioma do editor: português, inglês ou espanhol. Cadastro e recuperação de senha ficam no site.

Se a sessão expirar, a extensão pede para entrar de novo.

## O que você pode fazer

- Abrir uma conversa existente ou começar uma nova.
- Fazer uma pergunta e ler a resposta enquanto ela chega.
- Curtir ou copiar uma resposta, como no site.
