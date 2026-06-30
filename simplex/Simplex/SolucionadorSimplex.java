import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SolucionadorSimplex {

    public static Map<String, Object> executarFase1(
            double[][] matrizA_Original, 
            double[] vetorB_Original, 
            double[] vetorCustosOriginais, 
            int totalVariaveisOriginais, 
            String[] tiposRestricoes) throws Exception {

        int totalRestricoes = matrizA_Original.length;
        int totalColunasOriginais = matrizA_Original[0].length;

        int contadorRestricoesComplexas = 0;
        List<Integer> indicesRestricoesComplexas = new ArrayList<>();

        for (int i = 0; i < totalRestricoes; i++) {
            if (tiposRestricoes[i].equals(">=") || tiposRestricoes[i].equals("=")) {
                contadorRestricoesComplexas++;
                indicesRestricoesComplexas.add(i);
            }
        }

        boolean usarVariaveisArtificiaisEmTudo = (contadorRestricoesComplexas >= 2);

        List<List<Double>> matrizAFase1Lista = new ArrayList<>();
        for (int i = 0; i < totalRestricoes; i++) {
            List<Double> novaLinha = new ArrayList<>();
            for (int j = 0; j < totalColunasOriginais; j++) {
                novaLinha.add(matrizA_Original[i][j]);
            }
            matrizAFase1Lista.add(novaLinha);
        }

        List<Double> custosFase1Lista = new ArrayList<>();
        for (int i = 0; i < totalColunasOriginais; i++) {
            custosFase1Lista.add(0.0);
        }

        List<Integer> indicesBaseFase1Lista = new ArrayList<>();
        int totalArtificiaisAdicionadas = 0;

        for (int i = 0; i < totalRestricoes; i++) {
            boolean precisaDeVariavelArtificial = false;
            String tipoAtual = tiposRestricoes[i];

            if (usarVariaveisArtificiaisEmTudo) {
                precisaDeVariavelArtificial = true;
            } else if (tipoAtual.equals(">=") || tipoAtual.equals("=")) {
                precisaDeVariavelArtificial = true;
            }

            if (precisaDeVariavelArtificial) {
                totalArtificiaisAdicionadas++;
                for (int linha = 0; linha < totalRestricoes; linha++) {
                    matrizAFase1Lista.get(linha).add(linha == i ? 1.0 : 0.0);
                }
                custosFase1Lista.add(1.0);
                indicesBaseFase1Lista.add(totalColunasOriginais + totalArtificiaisAdicionadas - 1);
            } else {
                for (int j = totalVariaveisOriginais; j < totalColunasOriginais; j++) {
                    boolean ehColunaDeFolgaDestaLinha = true;
                    for (int k = 0; k < totalRestricoes; k++) {
                        if (k == i) {
                            if (Math.abs(matrizA_Original[k][j] - 1.0) > ConstantesSimplex.TOLERANCIA) {
                                ehColunaDeFolgaDestaLinha = false;
                                break;
                            }
                        } else {
                            if (Math.abs(matrizA_Original[k][j]) > ConstantesSimplex.TOLERANCIA) {
                                ehColunaDeFolgaDestaLinha = false;
                                break;
                            }
                        }
                    }
                    if (ehColunaDeFolgaDestaLinha) {
                        indicesBaseFase1Lista.add(j);
                        break;
                    }
                }
            }
        }

        if (totalArtificiaisAdicionadas == 0) {
            Map<String, Object> resultadoImediato = new HashMap<>();
            resultadoImediato.put("status", "sucesso");
            resultadoImediato.put("base", indicesBaseFase1Lista.stream().mapToInt(Integer::intValue).toArray());
            return resultadoImediato;
        }

        int totalColunasFase1 = matrizAFase1Lista.get(0).size();
        double[][] matrizAFase1 = new double[totalRestricoes][totalColunasFase1];
        for (int i = 0; i < totalRestricoes; i++) {
            for (int j = 0; j < totalColunasFase1; j++) {
                matrizAFase1[i][j] = matrizAFase1Lista.get(i).get(j);
            }
        }
        double[] custosFase1 = custosFase1Lista.stream().mapToDouble(Double::doubleValue).toArray();
        int[] baseFase1Indices = indicesBaseFase1Lista.stream().mapToInt(Integer::intValue).toArray();

        while (true) {
            double[][] matrizBaseB = new double[totalRestricoes][totalRestricoes];
            for (int i = 0; i < totalRestricoes; i++) {
                for (int k = 0; k < totalRestricoes; k++) {
                    matrizBaseB[i][k] = matrizAFase1[i][baseFase1Indices[k]];
                }
            }

            double[][] matrizInversaB;
            try {
                matrizInversaB = OperacoesMatriz.calcularInversa(matrizBaseB);
            } catch (Exception e) {
                Map<String, Object> erroInversa = new HashMap<>();
                erroInversa.put("status", "erro");
                erroInversa.put("mensagem", "Matriz de base não inversível na Fase 1.");
                return erroInversa;
            }

            double[] valoresSolucaoBasicaXB = PassosSimplex.calcularSolucaoBasica(matrizInversaB, vetorB_Original);
            Map<Integer, Double> custosRelativos = PassosSimplex.calcularCustosRelativos(custosFase1, baseFase1Indices, matrizInversaB, matrizAFase1, totalColunasFase1, totalRestricoes);
            int indiceVariavelQueEntra = PassosSimplex.escolherVariavelQueEntra(custosRelativos);

            if (indiceVariavelQueEntra == -1) {
                double valorFuncaoObjetivoFase1 = 0;
                for (int i = 0; i < baseFase1Indices.length; i++) {
                    valorFuncaoObjetivoFase1 += custosFase1[baseFase1Indices[i]] * valoresSolucaoBasicaXB[i];
                }

                if (valorFuncaoObjetivoFase1 > ConstantesSimplex.TOLERANCIA) {
                    Map<String, Object> erroInfactivel = new HashMap<>();
                    erroInfactivel.put("status", "inviavel");
                    erroInfactivel.put("mensagem", "O problema é inviável (sem solução viável).");
                    return erroInfactivel;
                }

                Map<String, Object> sucessoFase1 = new HashMap<>();
                sucessoFase1.put("status", "sucesso");
                sucessoFase1.put("base", baseFase1Indices);
                return sucessoFase1;
            }

            double[] direcaoSimplexY = PassosSimplex.calcularDirecaoSimplex(matrizInversaB, matrizAFase1, indiceVariavelQueEntra, totalRestricoes);
            int posicaoNaBaseQueSai = PassosSimplex.escolherVariavelQueSai(direcaoSimplexY, valoresSolucaoBasicaXB);

            if (posicaoNaBaseQueSai == -1) {
                Map<String, Object> erroIlimitado = new HashMap<>();
                erroIlimitado.put("status", "ilimitado");
                erroIlimitado.put("mensagem", "O problema não possui solução finita (Ilimitado).");
                return erroIlimitado;
            }

            baseFase1Indices[posicaoNaBaseQueSai] = indiceVariavelQueEntra;
        }
    }

    public static Map<String, Object> executarFase2(double[] custosOriginais, double[][] matrizA, double[] vetorB, int[] indicesBaseInicial) throws Exception {
        int totalRestricoes = matrizA.length;
        int totalVariaveis = matrizA[0].length;
        int[] indicesBaseAtual = Arrays.copyOf(indicesBaseInicial, indicesBaseInicial.length);

        while (true) {
            double[][] matrizBaseB = new double[totalRestricoes][totalRestricoes];
            for (int i = 0; i < totalRestricoes; i++) {
                for (int k = 0; k < totalRestricoes; k++) {
                    int col = indicesBaseAtual[k];
                    if (col >= totalVariaveis) {

                        matrizBaseB[i][k] = (i == (col - totalVariaveis) ? 1.0 : 0.0);
                    } else {
                        matrizBaseB[i][k] = matrizA[i][col];
                    }
                }
            }

            double[][] matrizInversaB;
            try {
                matrizInversaB = OperacoesMatriz.calcularInversa(matrizBaseB);
            } catch (Exception e) {
                Map<String, Object> erroInversa = new HashMap<>();
                erroInversa.put("status", "erro");
                erroInversa.put("mensagem", "Matriz de base não inversível na Fase 2.");
                return erroInversa;
            }

            double[] valoresSolucaoBasicaXB = PassosSimplex.calcularSolucaoBasica(matrizInversaB, vetorB);
            Map<Integer, Double> custosRelativos = PassosSimplex.calcularCustosRelativos(custosOriginais, indicesBaseAtual, matrizInversaB, matrizA, totalVariaveis, totalRestricoes);
            int indiceVariavelQueEntra = PassosSimplex.escolherVariavelQueEntra(custosRelativos);

            if (indiceVariavelQueEntra == -1) {
                double valorOtimoZ = 0;
                for (int i = 0; i < totalRestricoes; i++) {
                    valorOtimoZ += custosOriginais[indicesBaseAtual[i]] * valoresSolucaoBasicaXB[i];
                }

                double[] vetorSolucaoCompleta = new double[totalVariaveis];
                for (int i = 0; i < totalRestricoes; i++) {
                    vetorSolucaoCompleta[indicesBaseAtual[i]] = valoresSolucaoBasicaXB[i];
                }

                Map<String, Object> resultadoOtimo = new HashMap<>();
                resultadoOtimo.put("status", "otimo");
                resultadoOtimo.put("solucao", vetorSolucaoCompleta);
                resultadoOtimo.put("valor", valorOtimoZ);
                return resultadoOtimo;
            }

            double[] direcaoSimplexY = PassosSimplex.calcularDirecaoSimplex(matrizInversaB, matrizA, indiceVariavelQueEntra, totalRestricoes);
            int posicaoNaBaseQueSai = PassosSimplex.escolherVariavelQueSai(direcaoSimplexY, valoresSolucaoBasicaXB);

            if (posicaoNaBaseQueSai == -1) {
                Map<String, Object> resultadoIlimitado = new HashMap<>();
                resultadoIlimitado.put("status", "ilimitado");
                resultadoIlimitado.put("mensagem", "O problema não possui solução finita (Ilimitado).");
                return resultadoIlimitado;
            }

            indicesBaseAtual[posicaoNaBaseQueSai] = indiceVariavelQueEntra;
        }
    }
}
