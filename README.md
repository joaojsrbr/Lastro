# Lastro

Finanças pessoais para Android, offline e privado: gastos, receitas, contas, orçamentos, metas, recorrências e carteira de investimentos, num tema escuro editorial.

## Funcionalidades

| Área | O que faz |
|---|---|
| **Início** | Patrimônio (contas + carteira) com sparkline de 12 meses, saldo por conta, entrou/saiu no mês, rosca "para onde foi", alertas de orçamento, próximas recorrências e lançamentos recentes. Modo discreto (olho) esconde todos os valores. |
| **Extrato** | Navegação por mês, busca em todos os meses (descrição, categoria, conta), filtros por tipo e lista agrupada por dia com total diário. |
| **Lançamento** | Editor de tela cheia com teclado numérico próprio (estilo app de banco), gasto/receita/transferência, conta de origem e destino, categoria, data e descrição, além de repetição semanal, mensal ou anual. |
| **Planos** | Orçamento mensal por categoria com ritmo de gasto × dias do mês; metas com anel de progresso, prazo e valor mensal necessário; recorrências que são lançadas sozinhas na data, com custo fixo mensal estimado. |
| **Carteira** | Ações, FIIs, ETFs, Tesouro, renda fixa e cripto. Compras, vendas e proventos, preço médio ponderado, resultado realizado e não realizado, alocação por classe e cotação manual. |
| **Relatórios** | Entradas × saídas em 6 meses, taxa de poupança, despesas por categoria com variação mensal, patrimônio em 12 meses e maiores gastos. |
| **Mais** | Contas (corrente, poupança, cartão, dinheiro, corretora; arquivar), categorias com ícone e cor, bloqueio por biometria/PIN, backup e restauração em JSON, exportação CSV (pt-BR, abre no Excel). |

## Arquitetura

Monorepo multi-módulo no padrão do [Now in Android](https://github.com/android/nowinandroid):

```
build-logic/convention   convention plugins (lastro.android.*, lastro.hilt, lastro.jvm.library)
gradle/libs.versions.toml version catalog único

core/model         modelos puros (Kotlin/JVM) + datas
core/database      Room: entidades, DAOs, mapeadores, DatabaseModule (Hilt)
core/data          repositórios (interface + implementação offline), DataStore, backup
core/domain        regras de negócio puras (saldos, preço médio, patrimônio) + use cases
core/designsystem  tema, tipografia, componentes, gráficos em Canvas, formatação pt-BR
core/ui            UI compartilhada entre features (linha de lançamento, seletor de mês)

feature/home | transactions | planning | portfolio | reports | settings
app                MainActivity, navegação (type-safe), barra inferior, bloqueio
```

- **DI:** Hilt. Repositórios ficam expostos como interfaces (`@Binds`), e as implementações são `internal`.
- **Estado:** cada tela tem seu ViewModel com `StateFlow` e UDF; os composables recebem estado e lambdas.
- **Providers:** o modo discreto é distribuído via `CompositionLocal` (`LocalHideValues`).
- **Dinheiro:** sempre `Long` em centavos. Datas em `epochDay`.
- **Features não dependem umas das outras.** Quem liga as rotas é o `:app`.

## Build

Requer JDK 17 e Android SDK 35.

```bash
./gradlew :app:assembleDebug          # app/build/outputs/apk/debug
./gradlew :core:domain:testDebugUnitTest
```

Pelo GitHub, todo push na `main` roda o workflow `.github/workflows/android.yml`, que gera o APK e o publica como artefato. Uma tag `v1.0.0` cria uma Release com o APK anexado.

> O release é assinado com a chave de debug para facilitar a instalação. Antes de publicar na Play Store, configure uma keystore própria.
