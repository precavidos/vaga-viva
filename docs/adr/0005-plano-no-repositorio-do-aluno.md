# Plano gravado no repositório do aluno e testes marcados por missão

O repositório-modelo traz os testes de todas as missões do catálogo, mas cada plano usa só 5 ou 6. Em vez de apagar os testes que sobram, o Vaga Viva grava no repositório do aluno o arquivo `.vaga-viva/plan.json` com as missões do plano, e o modelo desliga os testes das missões que não estão nele. Assim existe um só repositório-modelo por arquétipo (ADR 0004) e nenhum arquivo do modelo precisa ser alterado depois da criação.

## Contrato com o repositório-modelo

- Cada teste de missão leva `@Tag("<id da missão>")`, com o mesmo id do catálogo (por exemplo, `@Tag("patients-api")`).
- Uma extensão JUnit do modelo lê `.vaga-viva/plan.json` e desativa os testes cuja tag não está em `missions`. Sem o arquivo, todos os testes rodam (é o caso da solução de referência).
- Para rodar só uma missão: `./mvnw test -Dgroups=<id da missão>`.
- Formato do arquivo, sem nenhum dado pessoal:

```json
{
  "archetype": "java-spring",
  "domain": "clinic-scheduling",
  "missions": ["patients-api", "persistence", "pagination", "scheduling-rules", "availability-query", "containerization"]
}
```

## Três arquétipos (12/12/2026)

O contrato acima foi escrito para o Java. Hoje os três arquétipos estão no ar, e o arquivo `.vaga-viva/plan.json` tem o mesmo formato em todos, mudando só o `archetype`. Cada repositório-modelo desliga os testes fora do plano do seu jeito, e o comando que roda uma missão vem de `missionTestCommand` em [`catalog.json`](../../src/main/resources/archetypes/catalog.json):

| Arquétipo | Como desliga os testes fora do plano | Uma missão |
| --- | --- | --- |
| `java-spring` | `@Tag("<id>")` em cada teste e uma extensão JUnit que lê o plano. | `./mvnw test -Dgroups=<id>` |
| `typescript-node` | Os testes de cada missão ficam em `test/missions/`, declarados por um helper que lê o plano e usa `describe.skip` nas missões que não estão nele. | `npm test -- missions/<id>` |
| `python-fastapi` | Cada teste leva a marca `mission("<id>")`, e o `conftest.py` lê o plano na coleta e marca com `skip` as missões que não estão nele. | `uv run pytest --mission <id>` |

Nos três, sem o arquivo todos os testes rodam.

## Considered Options

- **Apagar os testes das missões fora do plano:** o repositório fica mais limpo, mas são várias chamadas à API e uma convenção de caminhos frágil.
- **Arquivo de plano e tags (escolhido):** uma única gravação, e o aluno pode ver o plano no próprio repositório.

## Consequences

- O app precisa da permissão Contents com escrita.
- Os testes das missões fora do plano continuam no repositório do aluno, desativados; ele pode tentar fazê-las por conta própria.
