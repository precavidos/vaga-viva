# Vaga Viva

O Vaga Viva transforma uma vaga de emprego real em um projeto de estudo que o aluno constrói no GitHub, guiado por missões e por um revisor que pergunta em vez de responder.

O glossário é em português, a língua do domínio; o código é em inglês e usa o nome indicado em _No código_.

## Pessoas

**Aluno**:
Quem recebe um projeto de estudo e o implementa missão a missão.
_Evitar_: usuário, estudante, candidato
_No código_: conceito, sem classe própria; na turma, a matrícula é `Enrollment`

**Professor**:
Quem cria uma turma e acompanha o progresso dos alunos dela.
_Evitar_: tutor, mentor, instrutor
_No código_: `Teachers`; na turma, `Classroom.teacherLogin`

**Turma**:
Grupo de alunos de um professor que recebem o mesmo projeto, gerado a partir de uma única vaga-base.
_Evitar_: classe, grupo, sala
_No código_: `Classroom`

**Testador**:
Aluno que participa do piloto com consentimento por escrito; é um papel temporário, não um tipo diferente de pessoa.
_Evitar_: beta tester, usuário piloto
_No código_: conceito, sem classe própria

## Da vaga ao plano

**Vaga**:
Anúncio de emprego real que o aluno cola ou encaminha; é a entrada do sistema e não é guardada.
_Evitar_: oportunidade, job, anúncio
_No código_: pacote `jobposting`; o que sai dela é `ExtractedJobPosting`

**Vaga-base**:
A vaga que o professor escolhe para gerar o projeto de toda a turma.
_Evitar_: vaga da turma, vaga-modelo
_No código_: conceito, sem classe própria; a turma guarda só o plano dela, `StoredPlan`

**Competência**:
Habilidade do vocabulário de competências reconhecida em uma vaga; uma vaga nunca gera competências fora desse vocabulário.
_Evitar_: skill, habilidade (como termo técnico), requisito
_No código_: `Skill`

**Vocabulário de competências**:
Conjunto fechado de competências aceitas: as da ESCO mais uma lista curta própria.
_Evitar_: taxonomia, lista de skills
_No código_: `SkillVocabulary`

**Tecnologia nomeada**:
Tecnologia reconhecida na vaga só pelo próprio nome ou por termos listados para ela (“Java” não é “JavaScript”).
_Evitar_: stack (para um item isolado), ferramenta
_No código_: `NamedTechnology`

**Arquétipo**:
Tipo de projeto com tecnologia fixa (por exemplo, Java + Spring Boot) que define o repositório-modelo e as missões possíveis.
_Evitar_: template, trilha, stack
_No código_: `ArchetypeCatalog.Archetype`

**Compatibilidade com o arquétipo**:
O quanto o arquétipo escolhido pratica as linguagens e frameworks que a vaga cita: tudo, em parte, nada ou vaga sem linguagem (ADR 0006).
_Evitar_: match, aderência
_No código_: `ArchetypeFit`

**Nível**:
Senioridade pedida pela vaga (por exemplo, estágio ou júnior), que ajusta a dificuldade do plano.
_Evitar_: senioridade, grau
_No código_: `SeniorityLevel`

**Plano do projeto**:
O domínio fictício e a sequência ordenada de missões escolhidos para uma vaga.
_Evitar_: roteiro, trilha, currículo
_No código_: `ProjectPlan`

**Domínio fictício**:
O negócio inventado onde o projeto se passa; cada arquétipo tem um só (nos três de hoje, o mesmo: agendamento de clínica).
_Evitar_: cenário, tema, case
_No código_: `FictionalDomain`

**Catálogo de missões**:
Todas as missões que o repositório-modelo de um arquétipo oferece; o plano do projeto escolhe entre elas.
_Evitar_: banco de missões, lista de exercícios
_No código_: `MissionCatalog`

**Teto de dificuldade**:
A dificuldade máxima das missões de um plano, definida pelo menor nível citado na vaga; vaga sem nível conta como júnior.
_Evitar_: limite, nível máximo
_No código_: `difficultyCap`

## O projeto do aluno

**Missão**:
Unidade de trabalho do plano, com objetivo claro e testes que falham até o aluno implementá-la; as missões vêm em ordem crescente de dificuldade.
_Evitar_: tarefa, exercício, desafio, issue
_No código_: `Mission`

**Missão central**:
Missão que entra em todo plano, qualquer que seja a vaga.
_Evitar_: missão obrigatória, missão base
_No código_: `Mission.core`

**Missão por competência**:
Missão opcional que entra no plano porque exercita competências pedidas pela vaga.
_Evitar_: missão bônus, missão extra
_No código_: `Reason.SKILL_MATCH`

**Missão padrão**:
Missão opcional usada para completar um plano quando a vaga casou com poucas competências.
_Evitar_: missão de reserva, coringa
_No código_: `Reason.DEFAULT`

**Repositório-modelo**:
O repositório de partida de um arquétipo, com o código inicial e os testes de todas as missões possíveis.
_Evitar_: template, boilerplate, scaffold
_No código_: `Archetype.templateRepository`

**Solução de referência**:
Implementação privada que faz todos os testes do repositório-modelo passarem; serve para validar o modelo e nunca é mostrada ao aluno.
_Evitar_: gabarito, resposta
_No código_: conceito, sem classe própria (fica fora deste repositório)

**Repositório do aluno**:
Cópia do repositório-modelo criada na conta do aluno, com o README e as missões do seu plano.
_Evitar_: projeto (sozinho), fork
_No código_: `StudentRepositoryProvisioner`, `ProvisionedRepository`

## Revisão

**Revisor**:
O avaliador automático dos PRs do aluno, que responde com perguntas e dicas, nunca com código da solução.
_Evitar_: corretor, tutor, bot
_No código_: `SocraticReviewer` (`PullRequestReviewer`)

**Pergunta**:
Comentário do revisor que aponta o problema por meio de uma questão, sem dizer como resolvê-lo.
_Evitar_: feedback, correção
_No código_: `ReviewComment.Summary.questions`

**Dica**:
Ajuda progressiva sobre uma missão, em 3 níveis liberados um por vez a pedido do aluno; nem o último nível contém a solução.
_Evitar_: hint, resposta, spoiler
_No código_: `ThreeLevelHints` (`HintResponder`)

## Acompanhamento

**Painel da turma**:
Visão do professor com a missão atual de cada aluno e quem está travado.
_Evitar_: dashboard, relatório
_No código_: `DashboardService`, `DashboardController`

**Aluno travado**:
Aluno que está há tempo demais na mesma missão sem progresso; o limite padrão é 3 dias (`vagaviva.classroom.stuck-after`).
_Evitar_: aluno parado, aluno atrasado
_No código_: `StudentStatus.STUCK`

## Empresas seguidas

**Empresa seguida**:
Empresa que o aluno escolheu acompanhar, pela página de vagas dela, para receber as vagas novas no e-mail semanal; cada aluno segue até 3.
_Evitar_: favorito, alerta, inscrição
_No código_: `company_follow`, `CompanyWatchStore.Follow`

**Página de vagas**:
A lista pública de vagas de uma empresa numa plataforma conhecida (Gupy, Greenhouse, Lever, Ashby, Workable, SmartRecruiters ou Workday); uma só, mesmo que vários alunos sigam a empresa.
_Evitar_: site da empresa, portal, página de carreira (quando é uma vaga só)
_No código_: `career_page`, `CareerPageAddress`

**Vaga vista**:
Link de vaga já encontrado numa página de vagas; só um link que ainda não foi visto pode virar vaga nova.
_Evitar_: vaga lida, histórico
_No código_: `seen_posting`

**Vaga nova**:
Vaga vista pela primeira vez na leitura de domingo que cita ao menos uma tecnologia do vocabulário; o e-mail de segunda mostra as vagas novas, primeiro as que combinam com o arquétipo do plano do aluno.
_Evitar_: notificação
_No código_: `CompanyNews.Posting`; na tabela, `seen_posting.alert`

