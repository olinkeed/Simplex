public class OperacoesMatriz { 

    public static double determinante(double[][] matrizEntrada) {
        int dimensao = matrizEntrada.length; 

        if (dimensao == 1) {
            return matrizEntrada[0][0];
        }

        if (dimensao == 2) {
            return matrizEntrada[0][0] * matrizEntrada[1][1] - matrizEntrada[0][1] * matrizEntrada[1][0];
        }

        double determinanteAcumulado = 0;
        for (int coluna = 0; coluna < dimensao; coluna++) {

            determinanteAcumulado += Math.pow(-1, coluna) * matrizEntrada[0][coluna] * determinante(extrairMenorMatriz(matrizEntrada, 0, coluna));
        }
        return determinanteAcumulado;
    }

    public static double[][] extrairMenorMatriz(double[][] matrizOriginal, int linhaParaRemover, int colunaParaRemover) {
        int dimensaoOriginal = matrizOriginal.length;
        
        double[][] matrizResultado = new double[dimensaoOriginal - 1][dimensaoOriginal - 1];
        int linhaDestino = 0;

        for (int linhaOrigem = 0; linhaOrigem < dimensaoOriginal; linhaOrigem++) {
            if (linhaOrigem == linhaParaRemover) continue;
            int colunaDestino = 0;
            for (int colunaOrigem = 0; colunaOrigem < dimensaoOriginal; colunaOrigem++) {
                if (colunaOrigem != colunaParaRemover) {
                    matrizResultado[linhaDestino][colunaDestino] = matrizOriginal[linhaOrigem][colunaOrigem];
                    colunaDestino++;
                }
            }
            linhaDestino++;
        }
        return matrizResultado;
    }

    public static double[][] calcularInversa(double[][] matrizParaInverter) throws Exception {
        int dimensao = matrizParaInverter.length;
        
        double[][] matrizAumentada = new double[dimensao][2 * dimensao];

        for (int linha = 0; linha < dimensao; linha++) {
            for (int coluna = 0; coluna < dimensao; coluna++) {
                matrizAumentada[linha][coluna] = matrizParaInverter[linha][coluna];
            }
            for (int coluna = 0; coluna < dimensao; coluna++) {
                matrizAumentada[linha][dimensao + coluna] = (linha == coluna) ? 1.0 : 0.0;
            }
        }

        for (int i = 0; i < dimensao; i++) {
            
            if (Math.abs(matrizAumentada[i][i]) < ConstantesSimplex.TOLERANCIA) {
                boolean encontrouNovoPivo = false;
                for (int j = i + 1; j < dimensao; j++) {
                    if (Math.abs(matrizAumentada[j][i]) > ConstantesSimplex.TOLERANCIA) {
                        double[] temp = matrizAumentada[i];
                        matrizAumentada[i] = matrizAumentada[j];
                        matrizAumentada[j] = temp;
                        encontrouNovoPivo = true;
                        break;
                    }
                }
                if (!encontrouNovoPivo) {
                    throw new Exception("Matriz não inversível.");
                }
            }

            double valorPivo = matrizAumentada[i][i];
            for (int j = i; j < 2 * dimensao; j++) {
                matrizAumentada[i][j] /= valorPivo;
            }

            for (int linhaK = 0; linhaK < dimensao; linhaK++) {
                if (linhaK != i) {
                    double fatorMultiplicador = matrizAumentada[linhaK][i];
                    for (int colunaJ = i; colunaJ < 2 * dimensao; colunaJ++) {
                        matrizAumentada[linhaK][colunaJ] -= fatorMultiplicador * matrizAumentada[i][colunaJ];
                    }
                }
            }
        }

        double[][] matrizInversa = new double[dimensao][dimensao];
        for (int linha = 0; linha < dimensao; linha++) {
            for (int coluna = 0; coluna < dimensao; coluna++) {
                matrizInversa[linha][coluna] = matrizAumentada[linha][dimensao + coluna];
            }
        }
        return matrizInversa;
    }

    public static double[][] multiplicarMatrizes(double[][] matrizA, double[][] matrizB) throws Exception {
        if (matrizA.length == 0 || matrizB.length == 0) return new double[0][0];

        int linhasA = matrizA.length;
        int colunasA = matrizA[0].length;
        int linhasB = matrizB.length;
        int colunasB = matrizB[0].length;

        if (colunasA != linhasB) {
            throw new Exception("Número de colunas de A deve ser igual ao número de linhas de B.");
        }

        double[][] matrizResultado = new double[linhasA][colunasB];

        for (int i = 0; i < linhasA; i++) {
            for (int j = 0; j < colunasB; j++) {
                double somaAcumulada = 0;
                for (int k = 0; k < colunasA; k++) {
                    somaAcumulada += matrizA[i][k] * matrizB[k][j];
                }
                matrizResultado[i][j] = somaAcumulada;
            }
        }
        return matrizResultado;
    }

    public static double[] multiplicarMatrizVetor(double[][] matrizEntrada, double[] vetorEntrada) throws Exception {
        double[][] matrizColunaTemporaria = new double[vetorEntrada.length][1];
        for (int i = 0; i < vetorEntrada.length; i++) {
            matrizColunaTemporaria[i][0] = vetorEntrada[i];
        }

        double[][] matrizResultado = multiplicarMatrizes(matrizEntrada, matrizColunaTemporaria);

        double[] vetorResultado = new double[matrizResultado.length];
        for (int i = 0; i < matrizResultado.length; i++) {
            vetorResultado[i] = matrizResultado[i][0];
        }
        return vetorResultado;
    }

    public static double[] multiplicarVetorMatriz(double[] vetorLinha, double[][] matrizEntrada) {
        int linhasMatriz = matrizEntrada.length;
        int colunasMatriz = matrizEntrada[0].length;
        double[] vetorResultado = new double[colunasMatriz];

        for (int j = 0; j < colunasMatriz; j++) {
            for (int i = 0; i < linhasMatriz; i++) {
                vetorResultado[j] += vetorLinha[i] * matrizEntrada[i][j];
            }
        }
        return vetorResultado;
    }

    public static double produtoEscalar(double[] vetor1, double[] vetor2) {
        double somaProdutos = 0;
        int tamanhoMinimo = Math.min(vetor1.length, vetor2.length);
        for (int i = 0; i < tamanhoMinimo; i++) {
            somaProdutos += vetor1[i] * vetor2[i];
        }
        return somaProdutos;
    }
}
