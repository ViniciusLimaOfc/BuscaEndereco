package com.buscaendereco;

/**
 * Thread que exibe uma animacao ASCII (spinner) no console enquanto
 * a busca do endereco e realizada em paralelo pela thread principal.
 *
 * Utiliza caracteres de controle especiais para atualizar sempre a
 * mesma linha do terminal, em vez de imprimir uma nova linha a cada quadro:
 *
 *  - "\r"      -> retorno de carro: volta o cursor para o inicio da linha
 *  - "\033[K"  -> limpa o restante da linha a partir do cursor (ANSI escape)
 *  - "\033[36m" / "\033[0m" -> aplica e depois remove a cor ciano (ANSI escape)
 *
 * Como o proprio print (sem "ln") e usado, a linha e reaproveitada,
 * criando o efeito de animacao no lugar de varias linhas soltas.
 */
public class AnimadorConsole implements Runnable {

    private static final String[] QUADROS = {"⠋", "⠙", "⠹", "⠸", "⠼", "⠴", "⠦", "⠧", "⠇", "⠏"};

    private static final String COR_CIANO = "\033[36m";
    private static final String COR_RESET = "\033[0m";
    private static final String LIMPAR_LINHA = "\033[K";

    private final String mensagem;
    private volatile boolean rodando = true;

    public AnimadorConsole(String mensagem) {
        this.mensagem = mensagem;
    }

    /** Sinaliza para a thread parar assim que possivel. */
    public void pare() {
        this.rodando = false;
    }

    @Override
    public void run() {
        int indice = 0;
        try {
            while (rodando) {
                String quadro = QUADROS[indice % QUADROS.length];

                // "\r" volta ao inicio da linha, "\033[K" apaga o que sobrou
                // da impressao anterior, e a mensagem + spinner sao reescritos.
                System.out.print("\r" + LIMPAR_LINHA + COR_CIANO + quadro + COR_RESET + " " + mensagem);
                System.out.flush();

                indice++;
                Thread.sleep(100);
            }
        } catch (InterruptedException e) {
            // Interrompida propositalmente quando a resposta da API chega.
            Thread.currentThread().interrupt();
        } finally {
            // Limpa a linha da animacao para o resultado ser impresso "limpo".
            System.out.print("\r" + LIMPAR_LINHA);
            System.out.flush();
        }
    }
}
