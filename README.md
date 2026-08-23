# busca-endereco

Aplicação Java (console) que consulta a API pública [ViaCEP](https://viacep.com.br/) para
buscar um endereço a partir de um CEP, utilizando **Threads** para exibir uma animação
ASCII no terminal enquanto a requisição HTTP é processada em segundo plano.

## Funcionalidades

- Consulta a API ViaCEP via **HTTP GET**: `https://viacep.com.br/ws/{cep}/json/`
- Aceita o CEP de duas formas:
  - **Por argumento**: `java -jar busca-endereco.jar 74735060`
  - **Interativamente**: se nenhum argumento for informado, o programa pergunta o CEP no console
- Enquanto a requisição está em andamento, uma **thread separada** mantém uma animação
  ASCII (spinner) rodando no terminal, usando caracteres de controle especiais:
  - `\r` — retorno de carro, para reescrever sempre a mesma linha
  - `\033[K` — código ANSI que limpa o restante da linha
  - `\033[36m` / `\033[0m` — códigos ANSI de cor (ciano) e reset
- Assim que a resposta da API chega, a animação é interrompida e o endereço é exibido
  formatado (ou uma mensagem de erro, caso o CEP não exista ou seja inválido).
- Não depende de nenhuma biblioteca externa de JSON: usa `java.net.http.HttpClient`
  (nativo do Java 11+) e um parser simples baseado em expressão regular, já que o
  retorno da API ViaCEP é um objeto plano (sem aninhamento).

## Tecnologias

- Java 17
- Maven
- `java.net.http.HttpClient` (nativo do JDK)
- Threads (`java.lang.Thread` / `Runnable`)

## Estrutura do projeto

```
busca-endereco/
├── pom.xml
└── src/main/java/com/buscaendereco/
    ├── Main.java             # ponto de entrada da aplicação
    ├── ViaCepClient.java     # faz a chamada HTTP GET e converte o JSON em Endereco
    ├── Endereco.java         # modelo (POJO) do endereço retornado pela API
    └── AnimadorConsole.java  # thread responsável pela animação ASCII no console
```

## Como compilar

Pré-requisitos: JDK 17+ e Maven instalados.

```bash
mvn clean package
```

Isso gera o arquivo executável em `target/busca-endereco.jar`.

## Como executar

**Informando o CEP por argumento:**

```bash
java -jar target/busca-endereco.jar 74735060
```

**Sem argumento (o programa pede o CEP no console):**

```bash
java -jar target/busca-endereco.jar
```

```
Informe o CEP (somente numeros, ex: 74735060): 74735060
```

## Exemplo de saída

```
=== Busca de Endereco - ViaCEP ===
CEP informado: 74735-060

⠹ Consultando a API ViaCEP...

Endereco encontrado:
-------------------------------------------
CEP         : 74735-060
Logradouro  : Rua Capauam
Complemento : -
Bairro      : Jardim Califórnia
Localidade  : Goiânia
UF          : GO
Estado      : Goiás
Regiao      : Centro-Oeste
IBGE        : 5208707
DDD         : 62
SIAFI       : 9373
-------------------------------------------
```

## Sobre o uso de Threads

O requisito da atividade era usar multithreading para não deixar o usuário observando
uma tela travada enquanto a API responde. A solução implementada funciona assim:

1. A thread principal (`main`) inicia uma segunda thread (`AnimadorConsole`), que fica em
   um laço `while` imprimindo quadros de um spinner ASCII a cada 100ms, sempre reescrevendo
   a mesma linha do terminal.
2. Enquanto essa thread de animação está rodando, a **thread principal realiza a chamada
   HTTP GET** (`ViaCepClient.buscarEndereco`), que é uma operação bloqueante.
3. Quando a resposta HTTP chega (ou ocorre um erro), a thread principal sinaliza para a
   thread de animação parar (`animador.pare()` + `interrupt()`), aguarda ela finalizar
   (`join()`) e só então imprime o resultado — evitando que a saída da animação se
   misture com o resultado final.

## Tratamento de erros

- CEP com formato inválido (diferente de 8 dígitos): o programa solicita novamente o CEP
  no console.
- CEP inexistente: a API ViaCEP retorna `{"erro": true}`, que é tratado e exibido como
  "CEP não encontrado na base dos Correios".
- Falhas de rede/conexão: são capturadas e exibidas com uma mensagem de erro amigável.
