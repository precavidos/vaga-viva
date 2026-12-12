# Como publicar a API do Vaga Viva

A API roda no Render a partir do `Dockerfile` da raiz, com o PostgreSQL no Neon. A cada push no `main`, o CI roda os testes e, só se passarem, chama o *deploy hook* do Render. Só uma pessoa do time precisa fazer isto, uma vez.

A demo roda nos planos gratuitos. No gratuito do Render a API dorme após um tempo sem uso e leva alguns segundos para acordar; um monitor externo (UptimeRobot) chama a demo a intervalos curtos para ela não dormir. Para uso com turmas, troque para um plano pago que não dorme. Confira os limites atuais de cada plano no site do Render e do Neon.

## 1. Banco no Neon

O repositório já está ligado ao projeto Neon (`neon.ts` e o arquivo `.neon`, que fica fora do Git), na branch `production`, em `AWS us-east-1`. O Render não tem região no Brasil; crie o serviço em Virginia, a mesma região do banco, para cada consulta não atravessar o continente.

Para trazer as variáveis do Neon para a sua máquina (vão para o `.env`):

```bash
neon env pull
```

Ele grava duas strings de conexão no formato do Neon (`postgresql://usuario:senha@host/banco?...`), e a API aceita as duas como vêm:

| Variável | Conexão | Quem usa |
| --- | --- | --- |
| `DATABASE_URL` | com pooler (host com `-pooler`) | a aplicação |
| `DATABASE_URL_UNPOOLED` | direta | o Flyway, porque migrações não funcionam bem atrás do pooler |

A conversão para o formato JDBC fica em `PostgresUrlEnvironmentPostProcessor`. Ela descarta a opção `channel_binding` (com ela o driver JDBC tem a conexão recusada pelo Neon); a conexão continua com TLS por causa do `sslmode=require`. O formato JDBC antigo (`jdbc:postgresql://...` com `DATABASE_USERNAME` e `DATABASE_PASSWORD`) continua funcionando, e é o que o banco local do `compose.yaml` usa.

O Spring não lê o `.env` sozinho. Para rodar a API na sua máquina contra o Neon:

```bash
set -a; . ./.env; set +a; ./mvnw spring-boot:run
```

As tabelas são criadas pelo Flyway na primeira subida da API.

## 2. Serviço no Render

Em <https://dashboard.render.com>, *New → Web Service*, conecte o repositório `precavidos/vaga-viva` e preencha:

| Campo | Valor |
| --- | --- |
| Language | `Docker` |
| Branch | `main` |
| Region | a mesma região do Neon |
| Instance Type | `Free` por enquanto |
| Health Check Path | `/actuator/health/readiness` |
| Auto-Deploy | **Off** (quem dispara o deploy é o CI, depois dos testes) |

Em *Environment*, cadastre `DATABASE_URL` e `DATABASE_URL_UNPOOLED` com os mesmos valores do seu `.env` (passo 1), sem mudar nada. O Render define `PORT` sozinho, e a API já lê essa variável.

Para o modo turma, cadastre `CLASSROOM_TEACHERS` com os logins do GitHub dos professores do piloto, separados por vírgula (maiúsculas e minúsculas não importam, e espaços em volta das vírgulas são ignorados). Vazia, ninguém consegue criar turma, e os professores recebem 403.

Exclusão manual de um aluno ou de uma turma (procedimento de privacidade do piloto): as chaves estrangeiras não têm cascata, então apague nesta ordem. Primeiro `enrollment_progress` do aluno (ou de todos os alunos da turma), depois `enrollment`, e por último `classroom`.

Cadastre também `ANTHROPIC_API_KEY` com a chave da conta do time na Anthropic. Sem ela, a API funciona e os alunos recebem os textos padrão.

Cadastre `FIRECRAWL_API_KEY` com a chave do Firecrawl. Ela só é usada quando o link de uma vaga leva a uma página montada por JavaScript, ou a um site que recusa o download do app. Sem ela, essas páginas pedem que o aluno cole o texto da vaga.

## 3. Ligar o CI ao Render

1. No serviço do Render, em *Settings → Deploy Hook*, copie a URL do hook.
2. No GitHub, em *Settings → Secrets and variables → Actions* do repositório:
   - em **Secrets**, crie `RENDER_DEPLOY_HOOK_URL` com a URL do hook;
   - em **Variables**, crie `API_URL` com a URL pública do serviço (por exemplo, `https://vaga-viva-49kj.onrender.com`). Ela aparece no ambiente `production` do GitHub.

A URL do hook permite publicar o serviço: trate-a como senha. Nunca a coloque no repositório nem no chat.

Enquanto o secret não existir, o job `deploy` só avisa e termina sem erro.

## 4. Conferir

Depois do próximo push no `main`:

1. No GitHub, em *Actions*, os jobs `build` e `deploy` ficam verdes.
2. No Render, o deploy aparece em *Events* e termina como *Live*.
3. `https://<sua-url>/actuator/health` responde `{"status":"UP", ...}`.

Para testar a imagem na sua máquina, com o banco do `compose.yaml` no ar:

```bash
docker build -t vaga-viva:local .
docker run --rm --network vaga-viva_default -p 8080:8080 -e DATABASE_URL=jdbc:postgresql://postgres:5432/vagaviva vaga-viva:local
```

## E-mail (Resend)

O aluno pode encaminhar uma vaga por e-mail e receber o plano de volta. Quem recebe e responde é o Resend; sem as variáveis abaixo, o endpoint responde 503 e o resto da API segue normal.

1. No Resend, verifique o domínio de envio e ative o recebimento (*Receiving*) nesse domínio. Se preferir não mexer no DNS, use o endereço de recebimento que o próprio Resend dá à conta.
2. Em *Webhooks*, crie um webhook para o evento `email.received` apontando para `https://<app>/api/inbound-email`. Copie o segredo de assinatura (`whsec_…`).
3. No Render, em *Environment*, cadastre:
   - `RESEND_API_KEY`: a chave de API do Resend;
   - `RESEND_WEBHOOK_SECRET`: o `whsec_…` do webhook;
   - `RESEND_FROM`: o remetente das respostas, num domínio verificado (por exemplo, `Vaga Viva <vaga@seu-dominio.com>`);
   - `VAGAVIVA_PUBLIC_URL`: a URL pública da API (por exemplo, `https://vaga-viva-49kj.onrender.com`), usada para montar o link `#vaga=` das respostas.
4. Para testar, encaminhe uma vaga fictícia (com mais de 200 caracteres) para o endereço de recebimento. A resposta com o plano deve chegar em alguns segundos, e o link dela abre a página já com a vaga preenchida.

Tudo o que chega por e-mail (remetente, assunto, corpo e link) fica só em memória e não vai para o log (ADR 0003).

### E-mail semanal

Quem marca o checkbox na página recebe toda segunda a missão da semana. Quem dispara é o workflow `.github/workflows/weekly-email.yml`, que chama `POST /api/weekly-emails` com um segredo compartilhado. Sem o segredo, sem a chave do Resend ou sem o GitHub App configurado, o endpoint responde 503.

1. Gere um segredo longo (por exemplo, `openssl rand -hex 32`).
2. No Render, em *Environment*, cadastre `WEEKLY_EMAIL_SECRET` com esse valor. As variáveis `RESEND_*` da seção acima também são necessárias, além de `GITHUB_APP_ID` e `GITHUB_APP_PRIVATE_KEY`.
3. No GitHub, em *Settings > Secrets and variables > Actions*, cadastre o *secret* `WEEKLY_EMAIL_SECRET` (o mesmo valor) e, em *Variables*, a variável `VAGAVIVA_PUBLIC_URL` (a mesma URL pública do Render, sem barra no fim).
4. Para testar sem esperar a segunda-feira, rode o workflow *Weekly e-mail* em *Actions > Run workflow*. Uma execução verde significa que o endpoint respondeu 200 com `{"sent":n,"skipped":n,"failed":n}`.

Quem já recebeu nos últimos 6 dias é pulado, então rodar duas vezes não manda e-mail em dobro. O log registra o login do GitHub e o resultado, nunca o e-mail.

### Empresas seguidas

Desligado por padrão. Ligado, quem recebe o e-mail semanal segue até 3 empresas em `/companies`, e o e-mail de segunda ganha a seção "Vagas novas nas empresas que você segue". Quem lê as páginas é o workflow `.github/workflows/company-watch.yml`, que chama `POST /api/company-watch/checks` no domingo às 22h (horário de Brasília). Sem o segredo, a página e os endpoints respondem 404 e o e-mail semanal fica como era. Com um segredo errado, responde 401. Sem `FIRECRAWL_API_KEY`, responde 503.

1. Gere outro segredo longo (por exemplo, `openssl rand -hex 32`).
2. No Render, em *Environment*, cadastre `COMPANY_WATCH_SECRET` com esse valor. `FIRECRAWL_API_KEY` e o e-mail semanal também são necessários.
3. No GitHub, em *Settings > Secrets and variables > Actions*, cadastre o *secret* `COMPANY_WATCH_SECRET` com o mesmo valor. A variável `VAGAVIVA_PUBLIC_URL` é a mesma do e-mail semanal.
4. Para testar sem esperar o domingo, rode o workflow *Company watch* em *Actions > Run workflow*. Uma execução verde significa que o endpoint respondeu 200 com `{"pages":n,"failed":n,"newPostings":n,"alerts":n}`.

Para desligar, apague `COMPANY_WATCH_SECRET` no Render. As tabelas ficam, mas nada é lido nem enviado. O log registra o id da página e contagens, nunca um link.

### Resumo semanal do professor

O professor que informa o e-mail e marca o consentimento ao criar a turma recebe toda segunda um resumo com os contadores, quem está travado ou parado e o link do painel. Quem dispara é o workflow `.github/workflows/classroom-summary.yml`, que chama `POST /api/classrooms/weekly-summaries`. Sem o segredo, o endpoint responde 404. Com um segredo errado, responde 401. Sem as variáveis `RESEND_*`, responde 503.

1. Gere outro segredo longo (por exemplo, `openssl rand -hex 32`).
2. No Render, em *Environment*, cadastre `CLASSROOM_SUMMARY_SECRET` com esse valor. `CLASSROOM_TEACHERS` e as variáveis `RESEND_*` também são necessárias.
3. No GitHub, em *Settings > Secrets and variables > Actions*, cadastre o *secret* `CLASSROOM_SUMMARY_SECRET` com o mesmo valor. A variável `VAGAVIVA_PUBLIC_URL` é a mesma do e-mail semanal.
4. Para testar sem esperar a segunda-feira, rode o workflow *Classroom summary* em *Actions > Run workflow*. Uma execução verde significa que o endpoint respondeu 200 com `{"sent":n,"failed":n}`.

Cada resumo leva uma chave de idempotência por turma e por segunda-feira. Por isso, o Resend descarta um segundo envio da mesma semana feito nas 24 horas seguintes. O log registra o id da turma e o resultado, nunca o e-mail do professor nem os nomes dos alunos.

## Depois

Para o login com GitHub, cadastre também `GITHUB_CLIENT_ID` e `GITHUB_CLIENT_SECRET` no Render (e `GITHUB_APP_SLUG`, se o app não se chamar `vaga-viva`). A Callback URL e a Setup URL do GitHub App estão em `docs/github-app.md`. A API já confia nos cabeçalhos `X-Forwarded-*` do Render, então os redirecionamentos do login saem com `https`.
