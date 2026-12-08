# Quelea — Qualidade de Software (Grupo 4)

Este repositório é um fork do [Quelea](https://github.com/quelea-projection/Quelea), um software livre de projeção para igrejas e eventos (letras de músicas, passagens bíblicas, vídeos e apresentações) escrito em Java/JavaFX. Aqui está o trabalho do Grupo 4 na disciplina de Qualidade de Software: planejamento, testes em vários níveis, cobertura, mutação e inspeção de código sobre classes escolhidas do projeto.

O README original do projeto está em [README-old.md](README-old.md).

## Entregáveis

| Artefato | Link |
|---|---|
| Plano de Teste | [Google Docs](https://docs.google.com/document/d/1W9rzVyTb6wh5Y_6eOLU4Ks-7dwK2GycstxrSxLhgEn8/edit?usp=sharing) |
| Casos de Testes Manuais | [Google Docs](https://docs.google.com/document/d/1QJ5FkHs9aCBI0sHBZsJFooUV3UZgR6g0vYblQULsLe4/edit?usp=sharing) |
| Relatório de Erros | [Google Docs](https://docs.google.com/document/d/1nW5-w_wN1wD6EOEg169A-AuM_uzNzJeRYREIW40EznY/edit?usp=sharing) |
| Caso de Teste + Relatório pelo TestLink | [RelatorioTestLink.pdf](RelatorioTestLink.pdf) |
| Slides (Entrega 1) | [Google Slides](https://docs.google.com/presentation/d/1y8RgUqxfBIel2-36SD5XXL34ZR15UgY5jJ9kLwRnIX0/edit?usp=sharing) |
| Slides (Entrega 2) | [Google Slides](https://docs.google.com/presentation/d/13VRQXpKzN9HICzBFe2EY0ZWXtAZ0dfrbKgPzsd-r0Tg/edit?usp=sharing) |
| Defeitos registrados | [GitHub Issues](https://github.com/mhscardoso/Quelea/issues) |
| Medidas de qualidade (ISO/IEC 25010) | [docs/ISO_25010_QUALIDADE.md](docs/ISO_25010_QUALIDADE.md) |
| Histórico de atividades | [HISTORICO.md](HISTORICO.md) |
| Evidências de execução (relatórios de testes, cobertura, mutação e inspeção) | [Quelea/evidencias/](Quelea/evidencias/) |

## Classes-alvo

| Classe | Pacote | Código-fonte |
|---|---|---|
| `ChordTransposer` | `org.quelea.data.chord` | [ChordTransposer.java](Quelea/src/main/java/org/quelea/data/chord/ChordTransposer.java) |
| `PlainTextParser` | `org.quelea.services.importexport` | [PlainTextParser.java](Quelea/src/main/java/org/quelea/services/importexport/PlainTextParser.java) |
| `WordDrawer` | `org.quelea.windows.main` | [WordDrawer.java](Quelea/src/main/java/org/quelea/windows/main/WordDrawer.java) |
| `BibleVerse` | `org.quelea.data.bible` | [BibleVerse.java](Quelea/src/main/java/org/quelea/data/bible/BibleVerse.java) |
| `ScheduleSaver` | `org.quelea.data` | [ScheduleSaver.java](Quelea/src/main/java/org/quelea/data/ScheduleSaver.java) |

## Testes unitários (`src/test`)

Feitos com JUnit 5 e Mockito e executados pela task `test`.

| Classe-alvo | Testes |
|---|---|
| `ChordTransposer` | [ChordTransposerTest](Quelea/src/test/java/org/quelea/data/chord/ChordTransposerTest.java), [ChordLineTransposerTest](Quelea/src/test/java/org/quelea/data/chord/ChordLineTransposerTest.java), [ChordLineTransposerParentesesTest](Quelea/src/test/java/org/quelea/data/chord/ChordLineTransposerParentesesTest.java) |
| `PlainTextParser` | [PlainTextParserTest](Quelea/src/test/java/org/quelea/services/importexport/PlainTextParserTest.java) |
| `WordDrawer` | [TesteWordDrawer](Quelea/src/test/java/org/quelea/windows/main/TesteWordDrawer.java) |
| `BibleVerse` | [BibleVerseTest](Quelea/src/test/java/org/quelea/data/bible/BibleVerseTest.java) |
| `ScheduleSaver` | [ScheduleSaverTest](Quelea/src/test/java/org/quelea/data/ScheduleSaverTest.java), [ScheduleSaverCaminhosTest](Quelea/src/test/java/org/quelea/data/ScheduleSaverCaminhosTest.java) |

## Testes de integração (`src/integrationTest`)

Executados pela task `integrationTest`, numa JVM separada.

| Classe-alvo | Testes |
|---|---|
| `ChordTransposer` | [TesteIntegracaoChordTransposer](Quelea/src/integrationTest/java/org/quelea/data/chord/TesteIntegracaoChordTransposer.java) |
| `PlainTextParser` | [PlainTextParserIntegrationTest](Quelea/src/integrationTest/java/org/quelea/services/importexport/PlainTextParserIntegrationTest.java) |
| `WordDrawer` | [TesteIntegracaoWordDrawer](Quelea/src/integrationTest/java/org/quelea/windows/main/TesteIntegracaoWordDrawer.java) |
| `ScheduleSaver` | [ScheduleSaverIntegrationTest](Quelea/src/integrationTest/java/org/quelea/data/ScheduleSaverIntegrationTest.java) |

## Testes de sistema / E2E (TestFX)

Os testes de ponta a ponta exercitam a interface JavaFX com o TestFX. Ele substitui o Selenium porque o Quelea é uma aplicação desktop. Rodam pela task `systemTest` e precisam de sessão gráfica (no Linux, use `xvfb-run`).

| Classe-alvo | Testes |
|---|---|
| `ChordTransposer` | [TransposeSongE2ETest](Quelea/src/systemTest/java/org/quelea/data/chord/TransposeSongE2ETest.java) |
| `PlainTextParser` | [PlainTextImportSystemTest](Quelea/src/systemTest/java/org/quelea/services/importexport/PlainTextImportSystemTest.java) |
| `WordDrawer` | [ProjecaoWordDrawerTest](Quelea/src/systemTest/java/org/quelea/windows/main/ProjecaoWordDrawerTest.java) |
| `ScheduleSaver` | [ScheduleOpenE2ETest](Quelea/src/test/java/org/quelea/data/ScheduleOpenE2ETest.java) (fica em `src/test` e roda pela task `test`) |

Arquivo de exemplo usado na importação: [testsExamples/test.txt](testsExamples/test.txt).

## Cobertura, mutação e inspeção

- **Cobertura (JaCoCo):** o `jacocoTestReport` roda automaticamente depois de `test`. O `jacocoTestCoverageVerification` exige no mínimo 80% de cobertura de arestas (`BRANCH`) em `ChordTransposer`, `PlainTextParser`, `WordDrawer` e `ScheduleSaver`.
- **Mutação (PITest):** sem propriedades, roda em todas as classes-alvo. Com `-PpitTargetClasses` e `-PpitTargetTests`, roda numa classe só. A meta é escore de mutação ≥ 80%.
- **Inspeção (SonarQube / PMD):** o SonarQube local (Community + PostgreSQL) está em [docker-compose.sonarqube.yml](docker-compose.sonarqube.yml). As análises antes e depois das correções estão em [Quelea/evidencias/](Quelea/evidencias/).

Os relatórios gerados ficam em `Quelea/build/reports/`: `tests/test`, `tests/integrationTest`, `tests/systemTest`, `jacoco/test/html` e `pitest`. As cópias usadas como evidência estão em [Quelea/evidencias/](Quelea/evidencias/).

## Como executar

Requisitos e ambiente: [docs/SETUP-LOCAL.md](docs/SETUP-LOCAL.md) (JDK 25, JavaFX 25) e [docs/SETUP.md](docs/SETUP.md). O script [dev.sh](dev.sh), na raiz, usa o JDK em `.local-tools/jdk-25` e repassa os argumentos ao Gradle com `-x dependencyUpdates`. Sem o script, rode `./gradlew -x dependencyUpdates <task>` dentro de `Quelea/`.

```bash
# Testes unitários (o relatório JaCoCo é gerado em seguida)
bash dev.sh test
bash dev.sh test --tests '<pacote>.<ClasseTeste>'

# Mínimo de 80% de arestas nas classes-alvo
bash dev.sh jacocoTestCoverageVerification

# Testes de integração
bash dev.sh integrationTest

# Testes de sistema / E2E (precisam de sessão gráfica)
bash dev.sh systemTest

# Mutação: em todas as classes-alvo ou numa só
bash dev.sh pitest
bash dev.sh pitest -PpitTargetClasses=<ClasseAlvo> -PpitTargetTests=<ClasseTeste>

# SonarQube local (http://localhost:9000)
docker compose -f docker-compose.sonarqube.yml up -d
bash dev.sh test jacocoTestReport sonar -Dsonar.token="$SONAR_TOKEN"
```
