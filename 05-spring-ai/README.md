# Minha entrega: assistente financeiro por voz com Spring AI

Esse é o meu fork do projeto final da trilha de Spring Boot da DIO. A base é o projeto que o Poiani faz nas aulas, e em cima dela eu fiz uma melhoria. Deixei o README original dele, em inglês, logo abaixo.

## O que o projeto faz

A API recebe um áudio, por exemplo "gastei 80 reais no mercado", e transforma esse áudio em texto com o Whisper. O texto vai para o modelo da OpenAI pelo `ChatClient`, que decide qual método Java chamar (salvar a transação, listar por categoria ou somar uma categoria). O Spring executa esse método, o modelo monta a resposta e ela volta como um arquivo MP3.

A IA não mexe direto no banco. Ela chama os mesmos casos de uso que os endpoints REST.

## O que eu mudei

Comecei por um erro no valor: ele é salvo em centavos, mas a resposta não dividia por 100, então 80 reais apareciam como 8000.0. Arrumei isso no `TransactionOutput`.

Depois coloquei uma validação na classe `Transaction`, que não aceita descrição vazia, valor zero ou negativo, nem transação sem categoria. Pela API REST o erro volta como 400. Pelo áudio, a ideia é que o erro volte para a IA e ela explique o problema para a pessoa.

A melhoria principal é a `SumTransactionsByCategoryUseCase`, uma ferramenta que soma os gastos de uma categoria. Ela está registrada no `ChatClient`, para a pessoa poder perguntar "quanto eu gastei no mercado?". Também dá para usar sem IA, pelo endpoint `GET /transactions/{category}/total`.

Por último vieram os testes unitários dessas partes. Os dos casos de uso usam um repositório em memória, e nenhum precisa de chave da OpenAI nem de banco.

## Tecnologias

Java 25, Spring Boot 4, Spring AI 2 (OpenAI `gpt-4o-mini`, `whisper-1` e `gpt-4o-mini-tts`), Spring Data JPA, MySQL no Docker Compose, Gradle, JUnit 6 e AssertJ.

## Como rodar

Você precisa de Java 25 e do Docker aberto. O MySQL sobe sozinho pelo `compose.yml`, na porta 3307.

```bash
cd 05-spring-ai
export OPENAI_API_KEY="sua_chave"
./gradlew bootRun
```

O fluxo por voz chama a OpenAI, então só funciona com uma chave que tenha crédito. Os endpoints REST não usam IA: para testar só eles, sem gastar nada, qualquer valor serve como chave (por exemplo `OPENAI_API_KEY="chave-falsa"`), porque a aplicação só precisa que a variável exista para subir.

## Como testar

Testes unitários (não precisam de chave nem de banco):

```bash
./gradlew test --tests 'dio.budgeting.domain.*' --tests 'dio.budgeting.application.*'
```

Os 11 testes passam.

Com a aplicação rodando, testei os endpoints REST com uma chave falsa. O valor entra em centavos e sai em reais:

```bash
curl -X POST localhost:8080/transactions -H "Content-Type: application/json" \
  -d '{"description":"Mercado","category":"GROCERIES","amount":8000}'
# 201 {"category":"GROCERIES","description":"Mercado","amount":80.0, ...}

curl -X POST localhost:8080/transactions -H "Content-Type: application/json" \
  -d '{"description":"Feira","category":"GROCERIES","amount":4050}'
# 201 {"category":"GROCERIES","description":"Feira","amount":40.5, ...}

curl -X POST localhost:8080/transactions -H "Content-Type: application/json" \
  -d '{"description":"Mercado","category":"GROCERIES","amount":0}'
# 400 {"detail":"O valor da transação deve ser maior que zero.", ...}

curl localhost:8080/transactions/GROCERIES/total
# 200 {"category":"GROCERIES","quantity":2,"total":120.5}

curl localhost:8080/transactions/AUTO/total
# 200 {"category":"AUTO","quantity":0,"total":0.0}
```

No Windows (PowerShell 5.1), use `Invoke-RestMethod` no lugar do `curl` para os comandos com JSON, porque o PowerShell quebra as aspas.

Para o fluxo por voz, com uma chave válida, dá para usar um dos áudios que já vêm no projeto:

```bash
curl -X POST localhost:8080/transactions/ai \
  -F "file=@src/test/resources/audio/recording-1.m4a" \
  --output resposta.mp3
```

Essa parte eu não rodei, porque é paga. O que testei da ferramenta nova foi pelos testes unitários e pelo endpoint REST, que usam o mesmo caso de uso que a IA chamaria.

As categorias são `GROCERIES` (mercado), `PHARMA` (farmácia) e `AUTO` (carro).

## O que aprendi

O que mais ficou para mim foi o `@Tool`: o modelo escolhe qual método chamar, mas quem executa é a aplicação. Por isso a descrição de cada ferramenta é importante, já que é por ela que o modelo se guia.

Também entendi por que a validação fica no domínio e não no prompt: assim ela vale para a IA e para a API REST. E vi que dá para testar boa parte do projeto sem chamar a OpenAI.

O próximo passo seria rodar o fluxo por voz completo, com uma chave que tenha crédito.

---

# DIO Spring Boot - Final Project 05: Spring AI (budgeting)

## Introduction

This final module applies Spring AI in a budgeting API while preserving the same layered architecture used across the track.

The goal is to integrate AI capabilities without bypassing domain and use case boundaries.

## Code Context

The project processes voice commands to create and query financial transactions.

Primary flow:

1. Client uploads an audio file.
2. Audio is transcribed into text.
3. The model selects an application tool/use case.
4. The use case persists or queries transaction data.
5. The final response is converted to audio.

## Project Structure

- `src/main/java/dio/budgeting/domain`
  - Domain model and repository contract.
- `src/main/java/dio/budgeting/application`
  - Use cases used by both REST and AI tool calling.
- `src/main/java/dio/budgeting/infrastructure`
  - HTTP adapters, JPA adapters, and integration glue.

## Module-Specific Topics

### Speech-to-text

- Uses `TranscriptionModel` for audio transcription.
- Model settings are configured in `application.properties`.

### Tool calling

- `ChatClient` registers use-case tools.
- `@Tool` methods expose business capabilities to the model.

### Text-to-speech

- `TextToSpeechModel` produces MP3 output from final text.
- AI endpoint returns generated audio.

## Spring AI Documentation

- Spring AI Reference: https://docs.spring.io/spring-ai/reference/index.html
- ChatModel API: https://docs.spring.io/spring-ai/reference/api/chatmodel.html
- ChatClient API: https://docs.spring.io/spring-ai/reference/api/chatclient.html
- Tools API: https://docs.spring.io/spring-ai/reference/api/tools.html
- Audio Transcriptions API: https://docs.spring.io/spring-ai/reference/api/audio/transcriptions.html
- Audio Speech API: https://docs.spring.io/spring-ai/reference/api/audio/speech.html

## Shared Architecture References

Common architecture concepts are documented in the root README:

- [DDD layers](../README.md#ddd-layered-architecture)
- [Class vs record](../README.md#java-class-vs-java-record-in-domain-modeling)
- [Strong typed identifiers](../README.md#strong-typed-identifiers)
- [Repository pattern](../README.md#repository-pattern)
- [Use cases and Clean Architecture](../README.md#use-cases-and-clean-architecture)
- [Docker Compose support](../README.md#docker-compose-support-in-development)

## How to Run

Set your OpenAI API key:

```bash
export OPENAI_API_KEY="your_api_key_here"
```

Run the application and tests:

```bash
./gradlew bootRun
./gradlew test
```

## Notes

- Educational final project focused on AI plus architectural discipline.
- External provider integration tests may require active credentials.
