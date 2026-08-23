package com.buscaendereco;

import java.io.IOException;
import java.util.Scanner;

/**
 * Aplicacao console "busca-endereco".
 *
 * Fluxo:
 *  1. O CEP e obtido via argumento de linha de comando ou digitado pelo usuario.
 *  2. Uma Thread separada ({@link AnimadorConsole}) inicia uma animacao ASCII
 *     no terminal.
 *  3. Em paralelo, a thread principal realiza a chamada HTTP GET a API ViaCEP.
 *  4. Assim que a resposta chega, a animacao e interrompida e o endereco
 *     (ou uma mensagem de erro) e exibido.
 *
 * Exemplos de uso:
 *   java -jar busca-endereco.jar 74735060
 *   java -jar busca-endereco.jar          (o programa pedira o CEP no console)
 */
public class Main {

    private static final String COR_VERDE = "\033[32m";
    private static final String COR_VERMELHO = "\033[31m";
    private static final String COR_AMARELO = "\033[33m";
    private static final String COR_NEGRITO = "\033[1m";
    private static final String COR_RESET = "\033[0m";

    public static void main(String[] args) {
        String cep = obterCep(args);

        System.out.println();
        System.out.println(COR_NEGRITO + "=== Busca de Endereco - ViaCEP ===" + COR_RESET);
        System.out.println("CEP informado: " + formatarCep(cep));
        System.out.println();

        AnimadorConsole animador = new AnimadorConsole("Consultando a API ViaCEP...");
        Thread threadAnimacao = new Thread(animador, "thread-animacao");

        ViaCepClient client = new ViaCepClient();
        Endereco endereco = null;
        Exception erroOcorrido = null;

        // Inicia a thread de animacao. Ela roda em paralelo com a
        // requisicao HTTP feita logo abaixo, na thread principal.
        threadAnimacao.start();

        try {
            endereco = client.buscarEndereco(cep);
        } catch (IOException | InterruptedException e) {
            erroOcorrido = e;
        } finally {
            // Sinaliza para a animacao parar e aguarda a thread finalizar
            // antes de imprimir o resultado, evitando que as duas saidas
            // se misturem no console.
            animador.pare();
            threadAnimacao.interrupt();
            try {
                threadAnimacao.join();
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }

        if (erroOcorrido != null) {
            System.out.println(COR_VERMELHO + "Erro ao consultar a API ViaCEP: "
                    + erroOcorrido.getMessage() + COR_RESET);
            System.exit(1);
        }

        exibirResultado(endereco);
    }

    /**
     * Obtem o CEP a partir do argumento de linha de comando, se informado,
     * ou solicita ao usuario via console. Continua pedindo ate receber
     * um CEP valido (8 digitos numericos).
     */
    private static String obterCep(String[] args) {
        String candidato = (args.length > 0) ? args[0] : null;

        if (candidato != null && cepValido(candidato)) {
            return apenasDigitos(candidato);
        }

        if (candidato != null) {
            System.out.println(COR_AMARELO
                    + "O CEP informado por argumento e invalido. Digite um CEP valido."
                    + COR_RESET);
        }

        try (Scanner scanner = new Scanner(System.in)) {
            while (true) {
                System.out.print("Informe o CEP (somente numeros, ex: 74735060): ");
                String entrada = scanner.nextLine();

                if (cepValido(entrada)) {
                    return apenasDigitos(entrada);
                }

                System.out.println(COR_AMARELO
                        + "CEP invalido. Deve conter 8 digitos numericos." + COR_RESET);
            }
        }
    }

    private static boolean cepValido(String texto) {
        return apenasDigitos(texto).length() == 8;
    }

    private static String apenasDigitos(String texto) {
        return texto == null ? "" : texto.replaceAll("\\D", "");
    }

    private static String formatarCep(String cepDigitos) {
        if (cepDigitos.length() != 8) {
            return cepDigitos;
        }
        return cepDigitos.substring(0, 5) + "-" + cepDigitos.substring(5);
    }

    private static void exibirResultado(Endereco endereco) {
        if (endereco.isErro()) {
            System.out.println(COR_VERMELHO + "CEP nao encontrado na base dos Correios." + COR_RESET);
            return;
        }

        System.out.println(COR_VERDE + COR_NEGRITO + "Endereco encontrado:" + COR_RESET);
        System.out.println("-------------------------------------------");
        imprimirCampo("CEP", endereco.getCep());
        imprimirCampo("Logradouro", endereco.getLogradouro());
        imprimirCampo("Complemento", endereco.getComplemento());
        imprimirCampo("Bairro", endereco.getBairro());
        imprimirCampo("Localidade", endereco.getLocalidade());
        imprimirCampo("UF", endereco.getUf());
        imprimirCampo("Estado", endereco.getEstado());
        imprimirCampo("Regiao", endereco.getRegiao());
        imprimirCampo("IBGE", endereco.getIbge());
        imprimirCampo("DDD", endereco.getDdd());
        imprimirCampo("SIAFI", endereco.getSiafi());
        System.out.println("-------------------------------------------");
    }

    private static void imprimirCampo(String rotulo, String valor) {
        String texto = (valor == null || valor.isBlank()) ? "-" : valor;
        System.out.printf("%-12s: %s%n", rotulo, texto);
    }
}
