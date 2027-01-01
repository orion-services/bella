---
layout: default
title: AWS deploy
nav_exclude: true
published: false
render_with_liquid: false
---

# Deploy do bella na AWS (infra de baixo custo, uma EC2 por ambiente)

Este guia cobre o deploy do bella em EC2, rodando o app, Postgres+pgvector e
Redis via Docker Compose, com HTTPS automático via Caddy. Há duas instâncias
enquanto `Scaffolding` e `main` coexistirem:

- **Scaffolding** (`project_name=bella`, runner `bella-scaffolding`): servidor
  dos alunos em `bella.orion-services.dev`.
- **main** (`project_name=bella-main`, runner `bella-main`): instância
  temporária sem domínio próprio; o Caddy usa o hostname `sslip.io` do
  Elastic IP. Será desligada quando `Scaffolding` virar `main`.

Cada ambiente é uma máquina só: sem RDS, ElastiCache ou ALB. Em produção o
chat e os embeddings usam a API da OpenAI (`gpt-6-luna` no professor e nos
demais serviços, com o professor no modelo padrão e os demais no modelo
nomeado `simple`, e `text-embedding-3-small`), o mesmo esquema do modo de
desenvolvimento — não é preciso rodar um LLM local na instância.

A infraestrutura é criada na região **São Paulo (`sa-east-1`)**, e o app roda
em **Java 25** (Amazon Corretto 25 no host para o build, imagem
`ubi9/openjdk-25-runtime` no container).

Custo aproximado (região `sa-east-1`): cada `t4g.small` (2 vCPU / 2 GiB). O
compute dessa família entra no trial da AWS de até 750 horas/mês até 31 de
dezembro de 2026, então uma instância 24/7 fica sem cobrança de CPU nesse
período. A instância usa crédito de CPU `standard`: passou da linha de base, a
CPU desacelera, em vez de gerar cobrança de crédito extra. Depois do trial, a
mesma máquina fica em torno de US$ 20/mês sob demanda (ou cerca de US$ 11/mês
com Reserved de 1 ano). Os 50 GiB de EBS gp3 (20 GiB de root + 30 GiB de
dados) ficam em torno de US$ 5 a 7/mês. O IPv4 público em uso custa cerca de
US$ 0,005/hora (~US$ 3,60/mês), associado ou não a um Elastic IP. Piso com o
site no ar o tempo todo, até o fim de 2026: disco + IPv4, cerca de US$ 9/mês
por instância. Duas instâncias dobram disco e IPv4.

## Pré-requisitos

- Conta AWS com permissão para criar EC2, IAM roles, EIP e Security Groups
- [AWS CLI](https://docs.aws.amazon.com/cli/latest/userguide/getting-started-install.html) configurado (`aws configure`)
- [Session Manager plugin do AWS CLI](https://docs.aws.amazon.com/systems-manager/latest/userguide/session-manager-working-with-install-plugin.html) instalado (necessário para `aws ssm start-session`)
- [Terraform](https://developer.hashicorp.com/terraform/install) >= 1.5
- Um domínio (ou subdomínio) que você controla, para apontar ao Elastic IP e emitir o certificado HTTPS — **opcional**: se não tiver um, veja "Não quero um domínio próprio" no passo 2

## 0. Guardar o token do GitHub no SSM (passo único)

A instância registra sozinha o runner do GitHub Actions no primeiro boot
(veja o passo 8). Para isso ela lê um GitHub PAT do SSM Parameter Store, que
fica fora do Terraform para o segredo nunca ir parar no state.

1. No GitHub, crie um **fine-grained personal access token** em
   **Settings -> Developer settings -> Personal access tokens -> Fine-grained
   tokens**, com acesso somente ao repositório `orion-services/bella` e a
   permissão **Administration: Read and write** (é o que permite gerar tokens
   de registro de runner).
2. Salve o token no SSM, na mesma região da infraestrutura:

```bash
aws ssm put-parameter \
  --region sa-east-1 \
  --name /bella/github-runner-pat \
  --type SecureString \
  --value '<GITHUB_PAT>'
# para trocar o token depois: acrescente --overwrite
```

Se o parâmetro não existir no boot, a instância sobe normalmente, sem runner
(um aviso aparece em `/var/log/bella-user-data.log`). Veja o passo 8.1 para
registrar o runner depois.

## 1. Provisionar a infraestrutura com Terraform

Aplique o mesmo módulo duas vezes, com workspaces e states separados, para um
`destroy` de um ambiente não apagar o outro:

```bash
cd infra/terraform
terraform init

terraform workspace select scaffolding || terraform workspace new scaffolding
terraform plan  -var-file=scaffolding.tfvars
terraform apply -var-file=scaffolding.tfvars
terraform output

terraform workspace select main || terraform workspace new main
terraform plan  -var-file=main.tfvars
terraform apply -var-file=main.tfvars
terraform output
```

Cada apply cria, em `sa-east-1`:
- 1 instância EC2 `t4g.small` (Amazon Linux 2023, ARM/Graviton, crédito de CPU `standard`) com Docker, Compose, buildx e Amazon Corretto 25
- Security Group com apenas as portas 80 e 443 abertas (sem porta 22 — acesso administrativo via SSM)
- IAM role com a policy `AmazonSSMManagedInstanceCore` (acesso via Session Manager) e permissão de leitura somente no parâmetro `/bella/github-runner-pat`
- Runner self-hosted do GitHub Actions (`bella-scaffolding` ou `bella-main`) instalado como serviço em `/opt/actions-runner`
- Volume EBS extra (30 GiB) para dados do Postgres/Redis e para as imagens Docker
- Elastic IP associado à instância

Ao final de cada apply, anote os outputs:

```bash
terraform output
# instance_id, public_ip, public_dns, sslip_domain, ssm_connect_command, security_group_id
```

Para customizar (tipo de instância, região, tamanho de disco), copie
`terraform.tfvars.example` para `terraform.tfvars` e ajuste antes do `apply`.

## 2. Apontar o DNS

Só a instância de **Scaffolding** entra no DNS. No Netlify DNS de
`orion-services.dev`, crie um registro `A` `bella` apontando para o
`public_ip` da workspace `scaffolding`. Não altere o apex, `www` nem `users`.
Aguarde a propagação antes do passo 4 (o Caddy precisa resolver o domínio
para emitir o certificado Let's Encrypt).

A instância de **main** não recebe domínio próprio. Use o output
`sslip_domain` dessa workspace como `DOMAIN` no `.env`.

### Não quero um domínio próprio — pode ser uma URL gerada?

Sim. O Caddy só precisa de um **hostname público que resolva para o IP da
instância** — não precisa ser um domínio que você registrou. O ACME
(Let's Encrypt) valida apenas que você controla o servidor respondendo
naquele host, não a "posse" do domínio. Duas opções prontas, sem nenhum
passo de DNS manual, usando outputs do próprio Terraform:

```bash
terraform output sslip_domain
# ex: 52-91-12-34.sslip.io  (serviço público gratuito, resolve pro IP embutido no nome)

terraform output public_dns
# ex: ec2-52-91-12-34.sa-east-1.compute.amazonaws.com  (hostname que a própria AWS já atribui ao IP)
```

Use qualquer um dos dois como `DOMAIN` no `.env` (passo 4) — o restante do
guia não muda. Pule este passo 2 (não precisa criar registro `A` em lugar
nenhum) e vá direto para o passo 3.

## 3. Conectar na instância via SSM Session Manager

Não há chave SSH nem porta 22 aberta — a conexão é feita via SSM:

```bash
aws ssm start-session --target <instance_id> --region <aws_region>
```

(o comando exato está no output `ssm_connect_command` do Terraform)

## 4. Clonar o repositório e configurar os secrets

Dentro da sessão SSM (já como `ec2-user` após `sudo su - ec2-user` ou usando
`sudo -u ec2-user -i`):

```bash
cd /opt/bella
# Scaffolding: git clone -b Scaffolding ...
# main:        git clone -b main ...
git clone -b Scaffolding https://github.com/orion-services/bella.git .
cp .env.example .env
nano .env   # preencha DOMAIN, ACME_EMAIL, POSTGRES_PASSWORD, OPENAI_API_KEY, mailer e URLs do Orion Users
```

Variáveis obrigatórias em `.env`:
- `DOMAIN` — `bella.orion-services.dev` na instância de Scaffolding; o
  `sslip_domain` da workspace `main` na instância de main
- `ACME_EMAIL` — e-mail usado pelo Caddy no registro do Let's Encrypt
- `POSTGRES_PASSWORD` — senha forte para o banco (compartilhado entre `bella` e `orion-users`)
- `OPENAI_API_KEY` — modelo de chat (`gpt-6-luna`) e embeddings (`text-embedding-3-small`) em produção; gere em
  [platform.openai.com](https://platform.openai.com/api-keys)
- `VITE_ORION_USERS_URL` — **`https://<DOMAIN>/orion-users`** (mesmo domínio/TLS do app,
  ver `Caddyfile`). Precisa do valor final de `DOMAIN` já definido, pois é embutido no
  bundle do frontend no momento do build (`docker compose build`).
- `QUARKUS_MAILER_FROM` e `QUARKUS_MAILER_USERNAME` — endereço Google Workspace
  institucional usado pelo Orion Users (o padrão upstream é `devoriontest@gmail.com`)
- `QUARKUS_MAILER_PASSWORD` — senha de aplicativo do Google (nunca a senha normal
  da conta)
- `ORION_USERS_EMAIL_VALIDATION_URL` —
  **`https://<DOMAIN>/orion-users/users/validateEmail`**, link público incluído nos
  e-mails de confirmação
- `USERS_CORS_ORIGINS` — origem do site, **`https://<DOMAIN>`**. O Compose usa esse
  valor quando a variável fica vazia. Sem ela, o navegador não consegue entrar.
- `ORION_USERS_PASSWORD_RESET_URL` —
  **`https://<DOMAIN>/orion-users/users/resetPassword`**, página aberta pelo link
  de redefinição de senha

Variáveis opcionais (deixe em branco/padrão para desabilitar a feature ou usar o default):
- `WHATSAPP_ACCESS_TOKEN`, `WHATSAPP_PHONE_NUMBER_ID`, `WHATSAPP_VERIFY_TOKEN`, `WHATSAPP_APP_SECRET`
- `ORION_USERS_HOST_PORT` (padrão `8082`) — acesso direto ao Orion Users pela instância,
  útil para depuração manual (o Security Group só abre 80/443/22, então isso não expõe
  a porta para a internet)
- `QUARKUS_MAILER_MOCK` (padrão `false`) — use `true` apenas para desabilitar o envio
  real de e-mails
- `VITE_GOOGLE_CLIENT_ID` — habilita "Entrar com Google" na tela de login. Deixe vazio neste semestre.

O backend verifica o JWT com `src/main/resources/publicKey.pem`. Essa chave
pública precisa ser a mesma do par RSA usado pelo Orion Users para assinar os
tokens (`mp.jwt.verify.issuer=orion-users`). Se a chave não coincidir, as
rotas autenticadas da Bella respondem 401.

## 5. Build e subida do stack

O `src/main/docker/Dockerfile.jvm` compila o frontend (Vue) e o backend (Quarkus) a
partir do código-fonte — não é preciso rodar `./mvnw package` manualmente antes.

```bash
sudo usermod -aG docker ec2-user   # se ainda não estiver no grupo docker (relogar depois)
newgrp docker

docker compose -p bella up -d --build
```

Isso sobe toda a stack, incluindo o `orion-users` 0.0.9 (serviço de login/cadastro/2FA,
construído a partir do commit `0c0b396` de `github.com/orion-services/users`,
compartilhando o mesmo Postgres do `bella`). O Compose reconstrói `bella` e
`orion-users` juntos: a API da Bella só aceita JWT com o claim `emailValid`.

O `-p bella` fixa o nome do projeto Compose — importante para que o deploy
automático via CI (passo 8) reutilize os mesmos containers/volumes, mesmo
rodando a partir de um diretório de checkout diferente.

Acompanhe os logs até o app subir (a ingestão de documentos/scraping no
startup pode levar 1-2 minutos):

```bash
docker compose -p bella logs -f bella
```

## 6. Validar

```bash
curl -I https://bella.example.com/
```

Deve responder `200 OK` com certificado válido (emitido automaticamente pelo
Caddy). Teste também a interface web abrindo o domínio no navegador.

## 7. Configurar o webhook do WhatsApp (opcional)

Se for usar a integração com WhatsApp, configure no painel do Meta for
Developers o webhook apontando para:

```
https://bella.example.com/webhook/whatsapp
```

Usando o `WHATSAPP_VERIFY_TOKEN` definido no `.env`.

## 8. CI/CD com GitHub Actions

Push na branch **`Scaffolding`** faz rebuild da instância com domínio.
Push na branch **`main`** faz rebuild da instância `sslip.io`. Cada máquina
tem o próprio runner e o próprio label, para um push não cair no host errado.

A abordagem usada é um **self-hosted runner do GitHub Actions rodando na
própria instância EC2** — o workflow executa localmente na máquina, com as
mesmas permissões do deploy manual. Não é preciso guardar credenciais AWS
como secret no GitHub.

### 8.1 Registro automático do runner

O runner é registrado sozinho no primeiro boot da instância pelo
`infra/terraform/user_data.sh.tftpl`, que:

1. lê o PAT do parâmetro SSM `/bella/github-runner-pat` (passo 0);
2. troca o PAT por um token de registro de curta duração na API do GitHub;
3. baixa a versão mais recente do runner Linux ARM64 em `/opt/actions-runner`;
4. registra o runner em `orion-services/bella` com o label da workspace
   (`bella-scaffolding` ou `bella-main`) e o instala como serviço systemd
   (sobrevive a reboots).

Para conferir: **Settings** do repositório -> **Actions** -> **Runners** deve
listar `bella-<hostname>` e `bella-main-<hostname>` como *Idle*. Na instância,
o log fica em `/var/log/<project_name>-user-data.log`.

Repositório, labels e nome do parâmetro são configuráveis pelas variáveis
`github_repo`, `github_runner_labels` e `github_pat_ssm_parameter` do
Terraform. O label precisa bater com o `runs-on` do workflow (veja 8.2).

Se o parâmetro não existia no boot (ou o PAT estava errado), crie ou corrija o
parâmetro e reexecute só o registro, dentro da sessão SSM:

```bash
sudo bash /var/lib/cloud/instance/scripts/part-001
```

Esse é o próprio user_data já renderizado. Ele é idempotente: não reformata o
volume de dados e pula o registro se o runner já estiver configurado.

### 8.2 Workflow

Há ações separadas para o servidor e para a extensão:

- [`.github/workflows/deploy.yml`](../.github/workflows/deploy.yml)
  (**Publish AWS**): push em `Scaffolding` (ou **Actions -> Publish AWS**),
  runner `bella-scaffolding`. Publica o backend, o frontend web e o site em
  `/docs`.
- [`.github/workflows/deploy-main.yml`](../.github/workflows/deploy-main.yml):
  push em `main` (ou **Actions -> Deploy main to AWS**), runner `bella-main`.
- [`.github/workflows/publish-vscode.yml`](../.github/workflows/publish-vscode.yml)
  (**Publish VS Code extension**): só dispara em **Actions -> Publish VS Code
  extension**, na branch `Scaffolding`. Publica no Marketplace e no Open VSX
  com os secrets `VSCE_PAT` e `OPEN_VSX_TOKEN`. Um push em `Scaffolding` não
  envia a extensão às lojas.

Os deploys validam o Compose, reconstroem `bella` e `orion-users` e recriam o
`caddy`. Reutilizam o `.env` já configurado manualmente em `/opt/bella/.env`
(passo 4) — o `.env` nunca entra no repositório nem em secrets do GitHub. O
caminho fixo é necessário porque o `actions/checkout` limpa arquivos não
versionados no diretório de trabalho do runner a cada execução (o `.env`,
sendo `.gitignore`d, seria apagado se estivesse dentro do checkout). O
`-p bella` garante que o CI atualiza os mesmos containers/volumes do deploy
manual, mesmo rodando de um diretório diferente (o runner faz checkout em seu
próprio `_work/`, não em `/opt/bella`).

### 8.3 Nota de segurança

Um self-hosted runner executa o código de qualquer push na branch que ele
observa, com as credenciais da própria máquina. Mantenha *branch protection*
em `Scaffolding` e em `main` (exigindo PR revisado antes do merge) para não
expor as instâncias a código não confiável de pushes diretos.

## Operação do dia a dia

| Ação | Comando |
|------|---------|
| Ver logs | `docker compose -p bella logs -f [servico]` |
| Reiniciar um serviço | `docker compose -p bella restart bella` |
| Atualizar toda a aplicação (deploy manual) | `git pull && docker compose -p bella --env-file /opt/bella/.env up -d --build bella orion-users && docker compose -p bella --env-file /opt/bella/.env up -d --force-recreate caddy` |
| Parar tudo | `docker compose -p bella down` |
| Destruir um ambiente AWS | `cd infra/terraform && terraform workspace select scaffolding` (ou `main`) e então `terraform destroy -var-file=scaffolding.tfvars` (ou `main.tfvars`) |

## Exportar a tabela `message` para CSV

A tabela `message` (histórico de conversas) fica no container `postgres`,
sem porta publicada no host — só é acessível pela rede interna do Compose.
Não há SSH/scp na instância (só SSM), então o jeito mais direto de tirar um
`.csv` já no seu computador é abrir um túnel via SSM até o container e
rodar o `psql` localmente.

```bash
# 1. Dentro da sessão SSM (aws ssm start-session --target <instance_id> ...),
#    descobrir o IP do container postgres:
cd /opt/bella
docker inspect -f '{{range .NetworkSettings.Networks}}{{.IPAddress}}{{end}}' \
  $(docker compose -p bella ps -q postgres)
# ex: 172.20.0.3
```

```bash
# 2. No seu computador (outro terminal), abrir o túnel TCP até o container:
aws ssm start-session \
  --target <instance_id> --region <aws_region> \
  --document-name AWS-StartPortForwardingSessionToRemoteHost \
  --parameters '{"host":["<ip_do_container>"],"portNumber":["5432"],"localPortNumber":["5432"]}'
```

```bash
# 3. Ainda no seu computador, com psql instalado localmente (brew install libpq
#    ou postgresql), exportar via localhost:5432. A senha é o POSTGRES_PASSWORD
#    do /opt/bella/.env na instância:
PGPASSWORD='<POSTGRES_PASSWORD>' psql -h localhost -p 5432 -U bella -d bella \
  -c "\copy (SELECT * FROM message ORDER BY chat_id, sequence) TO 'message.csv' WITH CSV HEADER"
```

O arquivo `message.csv` é gravado diretamente na máquina local, sem precisar
copiar/colar saída de terminal.

Alternativa rápida (sem túnel, só pra espiar poucas linhas): dentro da
sessão SSM, `docker compose -p bella exec -T postgres psql -U bella -d bella -c
"\copy (SELECT * FROM message ORDER BY chat_id, sequence) TO STDOUT WITH CSV
HEADER" > /tmp/message.csv` e depois `cat /tmp/message.csv` para copiar a
saída manualmente — só vale para volumes pequenos de dados.

## Fora do escopo deste guia (próximos passos sugeridos)

- **Backups**: snapshots automáticos do volume EBS de dados (`aws_ebs_volume.data`) ou `pg_dump` agendado
- **Alta disponibilidade**: cada ambiente é uma única instância — sem redundância. Para HA seria necessário migrar para RDS + ElastiCache + múltiplas instâncias/ECS, com custo bem maior
- **Desligar `main`**: quando `Scaffolding` virar `main`, destruir a workspace `main`
