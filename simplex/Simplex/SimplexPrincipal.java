import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.io.File;

public class SimplexPrincipal {
    public static void main(String[] args) throws Exception {
        String caminhoArquivoEntrada;
        
        if (args.length < 1) {
            
            caminhoArquivoEntrada = "problems.txt";
            File arquivoTeste = new File(caminhoArquivoEntrada);
            if (!arquivoTeste.exists()) {
                System.out.println("Uso: java SimplexPrincipal <arquivo.txt>");
                return;
            }
        } else {
            caminhoArquivoEntrada = args[0];
        }

        List<Map<String, Object>> listaProblemasDetectados = LeitorProblema.lerTodosProblemas(caminhoArquivoEntrada);
        
        if (listaProblemasDetectados.isEmpty()) {
            System.out.println("Nenhum problema encontrado ou erro na leitura do arquivo.");
            return;
        }

        System.out.println("Foram encontrados " + listaProblemasDetectados.size() + " problemas.\n");

        for (Map<String, Object> dadosProblema : listaProblemasDetectados) {
            executarResolucaoDoProblema(dadosProblema);
            System.out.println("\n" + "=".repeat(50) + "\n");
        }
    }

    private static void executarResolucaoDoProblema(Map<String, Object> mapaDados) throws Exception {
        
        String tituloDoProblema = (String) mapaDados.get("titulo");
        double[][] matrizA_Original = (double[][]) mapaDados.get("matrizA");
        double[] vetorB_RHS_Original = (double[]) mapaDados.get("vetorB");
        double[] vetorC_CustosOriginal = (double[]) mapaDados.get("vetorC");
        String tipoDeOtimizacao = (String) mapaDados.get("tipoOtimizacao");
        int totalVariaveisDecisaoOriginais = (int) mapaDados.get("numVariaveisOriginais");
        String[] operadoresRestricoesOriginais = (String[]) mapaDados.get("operadoresRestricoes");

        System.out.println(">>> RESOLVENDO: " + tituloDoProblema);

        double[] vetorCustosTrabalho = Arrays.copyOf(vetorC_CustosOriginal, vetorC_CustosOriginal.length);
        if (tipoDeOtimizacao.equals("max")) {
            for (int i = 0; i < vetorCustosTrabalho.length; i++) {
                vetorCustosTrabalho[i] *= -1;
            }
        }

        double[][] matrizA_Trabalho = new double[matrizA_Original.length][matrizA_Original[0].length];
        for (int i = 0; i < matrizA_Original.length; i++) {
            matrizA_Trabalho[i] = Arrays.copyOf(matrizA_Original[i], matrizA_Original[i].length);
        }
        double[] vetorB_Trabalho = Arrays.copyOf(vetorB_RHS_Original, vetorB_RHS_Original.length);
        String[] operadoresTrabalho = Arrays.copyOf(operadoresRestricoesOriginais, operadoresRestricoesOriginais.length);

        for (int i = 0; i < vetorB_Trabalho.length; i++) {
            if (vetorB_Trabalho[i] < 0) {
                vetorB_Trabalho[i] *= -1;
                for (int j = 0; j < matrizA_Trabalho[i].length; j++) {
                    matrizA_Trabalho[i][j] *= -1;
                }
                
                if (operadoresTrabalho[i].equals("<=")) operadoresTrabalho[i] = ">=";
                else if (operadoresTrabalho[i].equals(">=")) operadoresTrabalho[i] = "<=";
            }
        }

        boolean requerFase1 = false;
        for (String operador : operadoresTrabalho) {
            if (operador.equals(">=") || operador.equals("=")) {
                requerFase1 = true;
                break;
            }
        }

        int[] indicesBaseInicial = null;

        if (requerFase1) {
            
            Map<String, Object> resultadoFase1 = SolucionadorSimplex.executarFase1(
                    matrizA_Trabalho, 
                    vetorB_Trabalho, 
                    vetorCustosTrabalho, 
                    totalVariaveisDecisaoOriginais, 
                    operadoresTrabalho);
            
            if (resultadoFase1.get("status").equals("sucesso")) {
                indicesBaseInicial = (int[]) resultadoFase1.get("base");
            } else {
                String status = resultadoFase1.get("status").toString().toUpperCase();
                if (status.equals("INVIAVEL")) status = "INVIÁVEL / INFACTÍVEL";
                System.out.println("Status: " + status);
                System.out.println("Mensagem: " + resultadoFase1.get("mensagem"));
                return;
            }
        } else {
            
            int totalLinhas = matrizA_Trabalho.length;
            int totalColunas = matrizA_Trabalho[0].length;
            long limiteTentativas = 1000;
            int contadorTentativas = 0;

            while (contadorTentativas < limiteTentativas) {
                contadorTentativas++;
                List<Integer> listaIndicesDisponiveis = new ArrayList<>();
                for (int i = 0; i < totalColunas; i++) listaIndicesDisponiveis.add(i);
                Collections.shuffle(listaIndicesDisponiveis);
                
                int[] baseTesteIndices = new int[totalLinhas];
                for (int i = 0; i < totalLinhas; i++) baseTesteIndices[i] = listaIndicesDisponiveis.get(i);
                Arrays.sort(baseTesteIndices);

                double[][] matrizBaseB_Teste = new double[totalLinhas][totalLinhas];
                for (int i = 0; i < totalLinhas; i++) {
                    for (int k = 0; k < totalLinhas; k++) {
                        matrizBaseB_Teste[i][k] = matrizA_Trabalho[i][baseTesteIndices[k]];
                    }
                }

                try {
                    double[][] inversaB_Teste = OperacoesMatriz.calcularInversa(matrizBaseB_Teste);
                    double[] solucaoXB_Teste = OperacoesMatriz.multiplicarMatrizVetor(inversaB_Teste, vetorB_Trabalho);
                    boolean ehSolucaoViavel = true;
                    for (double valor : solucaoXB_Teste) {
                        if (valor < -ConstantesSimplex.TOLERANCIA) {
                            ehSolucaoViavel = false;
                            break;
                        }
                    }
                    if (ehSolucaoViavel) {
                        indicesBaseInicial = baseTesteIndices;
                        break;
                    }
                } catch (Exception e) {
                    continue; 
                }
            }
            if (indicesBaseInicial == null) {
                System.out.println("Status: ERRO");
                System.out.println("Mensagem: Nenhuma base inicial viável encontrada após 1000 tentativas.");
                return;
            }
        }

        Arrays.sort(indicesBaseInicial);
        Map<String, Object> resultadoFinal = SolucionadorSimplex.executarFase2(vetorCustosTrabalho, matrizA_Trabalho, vetorB_Trabalho, indicesBaseInicial);

        System.out.println("\n--- RESULTADO FINAL ---");
        if (resultadoFinal.get("status").equals("otimo")) {
            double valorOtimoZ = (double) resultadoFinal.get("valor");
            
            if (tipoDeOtimizacao.equals("max")) {
                valorOtimoZ *= -1;
            }
            System.out.printf("Valor Ótimo (Z): %.4f%n", valorOtimoZ);
            double[] vetorSolucaoFinal = (double[]) resultadoFinal.get("solucao");
            System.out.println("Variáveis de Decisão:");
            for (int i = 0; i < totalVariaveisDecisaoOriginais; i++) {
                double valorVariavel = vetorSolucaoFinal[i];
                if (Math.abs(valorVariavel) < ConstantesSimplex.TOLERANCIA) valorVariavel = 0.0;
                System.out.printf("    x%d = %.4f%n", i + 1, valorVariavel);
            }
        } else {
            String status = resultadoFinal.get("status").toString().toUpperCase();
            if (status.equals("INVIAVEL")) status = "INVIÁVEL / INFACTÍVEL";
            System.out.println("Status: " + status);
            System.out.println("Mensagem: " + resultadoFinal.get("mensagem"));
        }
    }
}
