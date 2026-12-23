# Minha entrega: assistente financeiro por voz com Spring AI

Este é o meu fork do projeto final da trilha de Spring Boot da DIO. Mantive o projeto do Poiani como base e fiz uma melhoria em cima dele. O README original, em inglês, continua abaixo desta seção.

## O que o projeto faz

A API recebe um áudio, por exemplo "gastei 80 reais no mercado", e transforma esse áudio em texto com o Whisper. O texto vai para o modelo da OpenAI pelo `ChatClient`, que decide qual método Java chamar (salvar a transação, listar por categoria ou somar uma categoria). O Spring executa esse método, o modelo monta a resposta e ela volta para quem chamou como um arquivo MP3.

A IA não acessa o banco direto. Ela só chama os casos de uso que os endpoints REST também usam.

## O que eu mudei

Quando li o código, percebi que o valor é salvo em centavos mas a resposta não dividia por 100, então 80 reais apareciam como 8000.0. Corrigi isso no `TransactionOutput`.

Também coloquei validação na classe `Transaction`: descrição vazia, valor zero ou negativo e categoria ausente não são aceitos. Pela API REST o erro volta como 400. Pelo áudio, o erro volta para a IA, que avisa a pessoa do problema.

A melhoria principal é uma ferramenta nova, `SumTransactionsByCategoryUseCase`, que soma os gastos de uma categoria. Registrei ela no `ChatClient`, então dá para perguntar "quanto eu gastei no mercado?". Ela também tem um endpoint REST: `GET /transactions/{category}/total`.

Por último, escrevi testes unitários para essas partes. Os testes dos casos de uso usam um repositório em memória, e nenhum deles precisa de chave da OpenAI nem de banco.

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

Não rodei essa parte porque ela é paga. A ferramenta nova foi validada pelos testes unitários e pelo endpoint REST, que chamam o mesmo caso de uso que a IA chama.

As categorias são `GROCERIES` (mercado), `PHARMA` (farmácia) e `AUTO` (carro).

## O que aprendi

Entendi que com `@Tool` quem decide qual método chamar é o modelo, mas quem executa é a aplicação. A descrição das ferramentas e o prompt de sistema mudam bastante o que o modelo faz. Também vi que a validação tem que ficar no domínio e não no prompt, porque assim ela vale tanto para a IA quanto para a API REST. E deu para testar boa parte do projeto sem chamar a OpenAI.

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
