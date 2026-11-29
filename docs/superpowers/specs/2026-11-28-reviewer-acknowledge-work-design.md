# O revisor reconhece o trabalho que ainda não faz teste passar

Design da [issue 85](https://github.com/precavidos/vaga-viva/issues/85). Mudança pequena.

## Intenção

No piloto de 28/11, um tester abriu um PR que só criava o model `Patient`, e o revisor falou apenas dos testes que faltavam. Quando o diff muda código, o bloco "✅ O que já está funcionando" deve mostrar que essa mudança foi vista, mesmo fora da missão em foco e sem nenhum teste passando.

## Objetivos e limites

- O revisor **só descreve** o que o diff mudou. Não diz que está certo, correto ou funcionando: o LLM não executa o código (ADR 0002).
- O aviso de que os testes da missão em foco ainda não passam continua.
- PR vazio, ou só com docs e testes, continua sem reconhecimento (`DiffChanges`).
- Fora do escopo: `/dica`, os comentários de "tudo passando" e "testes não rodaram", e o `ReviewTextFilter`.

## Abordagens

- **A. Só o prompt.** Menor mudança, mas o texto fixo continua ignorando o trabalho quando o LLM devolve vazio, falha ou é recusado.
- **B. Só texto fixo com os arquivos alterados.** Previsível, mas seco e incapaz de dizer que o passo adianta outra missão.
- **C. A, com B de reserva (escolhida).** O trabalho aparece mesmo sem o LLM, ao custo de o `DiffChanges` devolver quais arquivos mudaram.

## Design

### Prompt (`ReviewPrompt`)

- A mensagem passa a listar título e resumo das outras missões do plano ainda não concluídas, para o LLM reconhecer um passo que as adianta. As perguntas continuam sendo só sobre a missão em foco.
- Regra do campo `working`: descrever em fatos o que o diff mudou, sem julgar se está certo. Se a mudança adianta outra missão, citar o título dela e dizer que ainda não conta para a missão em foco. Se nenhum teste da missão em foco passa, dizer que eles ainda não passam.
- Continuam valendo o limite de 40 palavras, a proibição de código e a de afirmar o que o diff não mostra.
- A regra "não fale delas agora" ganha essa única exceção.

### Texto de reserva (`DiffChanges`, `SocraticReviewer`, `ReviewComment`)

- `DiffChanges` passa a devolver os arquivos com mudança de código. `changesCode` vira "essa lista não está vazia", com o mesmo critério de hoje.
- Quando o LLM não fornece um `working` aceito e a lista tem arquivos, o texto fixo começa por eles:
  > Neste PR você alterou `prisma/schema.prisma`. Os testes da missão **Cadastro de pacientes** ainda não passam: comece pelo primeiro da tabela abaixo.
- Sem arquivos na lista, o texto é o de hoje.

## Testes

- Diff com código e 0 testes passando: com `working` do LLM, com `working` vazio e com `working` recusado pelo filtro.
- Diff vazio ou só com docs e testes: nenhum arquivo é citado.
- `DiffChanges`: quais arquivos são devolvidos.
- `ReviewPrompt`: as outras missões do plano aparecem com título e resumo.

O texto que o LLM escreve de fato não é coberto por teste automatizado.

## Decisões minhas, para conferir

- O "acertou" sai também para a missão em foco.
- Com alguns testes passando, a reserva também cita os arquivos, antes da contagem.
- No máximo 3 arquivos citados, depois "e mais N"; lockfiles vão para o fim da lista.
- Os nomes de arquivo vêm do repositório do aluno: são neutralizados, e as crases são retiradas no texto puro do painel e do e-mail.

## Pendente

O primeiro critério de aceite pede conferir nos logs do Render se houve `Review text (working) refused by the filter` para `joaomarcosmb/vaga-viva-clinic-scheduling#7`. Esta solução não depende do resultado. Se a linha aparecer, o filtro recusando frases normais é um segundo problema, a tratar à parte.
