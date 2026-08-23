package com.buscaendereco;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Responsavel por realizar a requisicao HTTP GET na API ViaCEP e converter
 * o JSON de resposta em um objeto {@link Endereco}.
 *
 * Nao utiliza nenhuma biblioteca externa de JSON: como o retorno da API
 * e um objeto plano (sem aninhamento), um parser simples baseado em
 * expressao regular e suficiente e mantem o projeto Maven livre de
 * dependencias adicionais.
 */
public class ViaCepClient {

    private static final String URL_BASE = "https://viacep.com.br/ws/%s/json/";

    // Casa pares "chave": "valor" ou "chave": true/false do JSON retornado.
    private static final Pattern PADRAO_CAMPO =
            Pattern.compile("\"(\\w+)\"\\s*:\\s*(?:\"([^\"]*)\"|(true|false))");

    private final HttpClient httpClient;

    public ViaCepClient() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    /**
     * Consulta a API ViaCEP para o CEP informado.
     *
     * @param cep CEP apenas com digitos (8 caracteres)
     * @return objeto Endereco preenchido, ou com erro = true se o CEP nao existir
     * @throws IOException          se houver falha de rede/HTTP
     * @throws InterruptedException se a requisicao for interrompida
     */
    public Endereco buscarEndereco(String cep) throws IOException, InterruptedException {
        String url = String.format(URL_BASE, cep);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> response =
                httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new IOException("A API ViaCEP retornou o status HTTP " + response.statusCode());
        }

        return parseJson(response.body());
    }

    private Endereco parseJson(String json) {
        Endereco endereco = new Endereco();
        Matcher matcher = PADRAO_CAMPO.matcher(json);

        while (matcher.find()) {
            String chave = matcher.group(1);
            String valorString = matcher.group(2);
            String valorBooleano = matcher.group(3);

            switch (chave) {
                case "cep" -> endereco.setCep(valorString);
                case "logradouro" -> endereco.setLogradouro(valorString);
                case "complemento" -> endereco.setComplemento(valorString);
                case "unidade" -> endereco.setUnidade(valorString);
                case "bairro" -> endereco.setBairro(valorString);
                case "localidade" -> endereco.setLocalidade(valorString);
                case "uf" -> endereco.setUf(valorString);
                case "estado" -> endereco.setEstado(valorString);
                case "regiao" -> endereco.setRegiao(valorString);
                case "ibge" -> endereco.setIbge(valorString);
                case "gia" -> endereco.setGia(valorString);
                case "ddd" -> endereco.setDdd(valorString);
                case "siafi" -> endereco.setSiafi(valorString);
                case "erro" -> endereco.setErro(Boolean.parseBoolean(valorBooleano));
                default -> { /* campo desconhecido: ignora */ }
            }
        }

        return endereco;
    }
}
