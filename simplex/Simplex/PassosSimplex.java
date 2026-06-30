import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

public class PassosSimplex {

    public static double[] calcularSolucaoBasica(double[][] matrizInversaBase, double[] vetorRecursosRHS) throws Exception {
        
        return OperacoesMatriz.multiplicarMatrizVetor(matrizInversaBase, vetorRecursosRHS);
    }

    public static Map<Integer, Double> calcularCustosRelativos(
            double[] vetorCustosOriginais,
            int[] indicesBaseAtual,
            double[][] matrizInversaBase,
            double[][] matrizA,
            int totalVariaveis,
            int totalRestricoes) throws Exception {

        double[] custosVariaveisBasicas = new double[indicesBaseAtual.length];
        for (int i = 0; i < indicesBaseAtual.length; i++) {
            custosVariaveisBasicas[i] = vetorCustosOriginais[indicesBaseAtual[i]];
        }
        double[] multiplicadorSimplexLambda = OperacoesMatriz.multiplicarVetorMatriz(custosVariaveisBasicas, matrizInversaBase);

        Map<Integer, Double> mapaCustosRelativos = new LinkedHashMap<>();
        for (int j = 0; j < totalVariaveis; j++) {
            boolean variavelEstaNaBase = false;
            for (int k = 0; k < indicesBaseAtual.length; k++) {
                if (j == indicesBaseAtual[k]) {
                    variavelEstaNaBase = true;
                    break;
                }
            }

            if (!variavelEstaNaBase) {
                double[] colunaVariavelJ = new double[totalRestricoes];
                for (int linha = 0; linha < totalRestricoes; linha++) {
                    colunaVariavelJ[linha] = matrizA[linha][j];
                }
                
                double custoRelativoCalculado = vetorCustosOriginais[j] - OperacoesMatriz.produtoEscalar(multiplicadorSimplexLambda, colunaVariavelJ);
                mapaCustosRelativos.put(j, custoRelativoCalculado);
            }
        }
        return mapaCustosRelativos;
    }

    public static int escolherVariavelQueEntra(Map<Integer, Double> mapaCustosRelativos) {
        int indiceVariavelQueEntra = -1;
        double menorCustoEncontrado = -ConstantesSimplex.TOLERANCIA;

        for (Map.Entry<Integer, Double> entrada : mapaCustosRelativos.entrySet()) {

            if (entrada.getValue() < menorCustoEncontrado) {
                menorCustoEncontrado = entrada.getValue();
                indiceVariavelQueEntra = entrada.getKey();
            }
        }
        return indiceVariavelQueEntra;
    }

    public static double[] calcularDirecaoSimplex(double[][] matrizInversaBase, double[][] matrizA, int indiceVariavelQueEntra, int totalRestricoes) throws Exception {
        double[] colunaVariavelEntrante = new double[totalRestricoes];
        for (int linha = 0; linha < totalRestricoes; linha++) {
            colunaVariavelEntrante[linha] = matrizA[linha][indiceVariavelQueEntra];
        }
        
        return OperacoesMatriz.multiplicarMatrizVetor(matrizInversaBase, colunaVariavelEntrante);
    }

    public static int escolherVariavelQueSai(double[] direcaoSimplexY, double[] valoresSolucaoBasicaXB) {
        int posicaoNaBaseQueSai = -1;
        double menorRazaoEncontrada = Double.POSITIVE_INFINITY;

        for (int i = 0; i < direcaoSimplexY.length; i++) {
            double valorDirecao = direcaoSimplexY[i];

            if (valorDirecao > ConstantesSimplex.TOLERANCIA) {
                double razaoTeste = valoresSolucaoBasicaXB[i] / valorDirecao;
                if (razaoTeste < menorRazaoEncontrada) {
                    menorRazaoEncontrada = razaoTeste;
                    posicaoNaBaseQueSai = i;
                }
            }
        }
        return posicaoNaBaseQueSai;
    }

    public static int[] atualizarIndicesDaBase(int[] indicesBaseAtual, int posicaoNaBaseQueSai, int indiceVariavelQueEntra) {
        int[] novaBaseIndices = Arrays.copyOf(indicesBaseAtual, indicesBaseAtual.length);
        novaBaseIndices[posicaoNaBaseQueSai] = indiceVariavelQueEntra;
        return novaBaseIndices;
    }
}
