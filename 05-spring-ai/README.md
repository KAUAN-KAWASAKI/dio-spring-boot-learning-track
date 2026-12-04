# Minha entrega: assistente financeiro por voz com Spring AI

Fork do projeto final da trilha Spring Boot da DIO, com uma melhoria feita por mim. A versão original, em inglês, continua logo abaixo desta seção.

## O que o projeto faz

É uma API de orçamento que entende comandos de voz. Você grava um áudio como "gastei 80 reais no mercado" e a API:

1. transcreve o áudio em texto (Whisper, via `TranscriptionModel`);
2. manda o texto para o modelo de linguagem (`ChatClient` com um prompt de sistema);
3. o modelo escolhe uma ferramenta (`@Tool`) e o Spring executa o caso de uso de verdade: salvar transação, listar por categoria ou somar o total de uma categoria;
4. o modelo escreve a resposta final;
5. a resposta é convertida em áudio MP3 (`TextToSpeechModel`) e devolvida para quem chamou.

A IA nunca acessa o banco diretamente. Ela só chama os mesmos casos de uso que os endpoints REST usam.

## Melhoria que implementei

**1. Correção dos valores em reais.** O valor é salvo em centavos (80 reais = 8000), mas a resposta mostrava 8000.00. Agora `TransactionOutput` converte para reais (80.00).

**2. Validação antes de salvar.** A classe de domínio `Transaction` não aceita descrição vazia, valor menor ou igual a zero nem categoria ausente. Pela API REST o erro volta como `400 Bad Request`. Pela voz, o erro volta para o modelo, que explica o problema para a pessoa.

**3. Nova ferramenta: total gasto por categoria.** O caso de uso `SumTransactionsByCategoryUseCase` soma as transações de uma categoria e foi registrado como ferramenta no `ChatClient`. Agora dá para perguntar por voz "quanto eu gastei no mercado?". Também criei o endpoint `GET /transactions/{category}/total`.

**4. Testes sem depender da OpenAI.** Testes unitários da validação, da conversão de centavos e dos casos de uso, usando um repositório em memória. Eles rodam sem chave de API e sem banco.

## Tecnologias

Java 25, Spring Boot 4, Spring AI 2 (OpenAI: `gpt-4o-mini`, `whisper-1` e `gpt-4o-mini-tts`), Spring Data JPA, MySQL com Docker Compose, Gradle, JUnit 5 e AssertJ.

## Como executar

Pré-requisitos: Java 25, Docker e uma chave da OpenAI com créditos.

```bash
cd 05-spring-ai
export OPENAI_API_KEY="sua_chave"
./gradlew bootRun
```

O MySQL sobe sozinho pelo `compose.yml` (porta 3307).

## Como testar

Testes unitários (não precisam de chave nem de banco):

```bash
./gradlew test --tests 'dio.budgeting.domain.*' --tests 'dio.budgeting.application.*'
```

Endpoints REST (valores em centavos na entrada e em reais na saída):

```bash
# criar transação
curl -X POST localhost:8080/transactions \
  -H "Content-Type: application/json" \
  -d '{"description":"Mercado","category":"GROCERIES","amount":8000}'

# validação: valor zero retorna 400
curl -X POST localhost:8080/transactions \
  -H "Content-Type: application/json" \
  -d '{"description":"Mercado","category":"GROCERIES","amount":0}'

# listar e somar por categoria
curl localhost:8080/transactions/GROCERIES
curl localhost:8080/transactions/GROCERIES/total
```

Fluxo por voz, usando um dos áudios de exemplo do projeto:

```bash
curl -X POST localhost:8080/transactions/ai \
  -F "file=@src/test/resources/audio/recording-1.m4a" \
  --output resposta.mp3
```

Categorias disponíveis: `GROCERIES` (mercado), `PHARMA` (farmácia) e `AUTO` (carro).

## O que aprendi

- Como o Spring AI conecta um modelo de linguagem a código Java real com `@Tool`: o modelo decide qual método chamar e com quais parâmetros, mas quem executa é a aplicação.
- Que a descrição das ferramentas e dos parâmetros (`@ToolParam`) e o prompt de sistema mudam muito o comportamento do modelo.
- Que regra de negócio deve ficar no domínio, e não no prompt: a validação protege a aplicação venha a chamada da IA ou da API REST.
- Que dá para testar a maior parte da aplicação sem chamar a IA, isolando os casos de uso com um repositório em memória.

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
