import java.io.BufferedReader;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LeitorProblema {

    public static List<Map<String, Object>> capturarTermos(String expressao) {
        expressao = expressao.replace(" ", "").replace(",", ".");
        Pattern padraoRegex = Pattern.compile("([+-]?(?:\\d+(?:\\.\\d+)?|\\d*))\\s*(x_?\\d+)", Pattern.CASE_INSENSITIVE);
        Matcher correspondenciaRegex = padraoRegex.matcher(expressao);

        List<Map<String, Object>> listaTermosExtraidos = new ArrayList<>();
        while (correspondenciaRegex.find()) {
            String coeficienteTexto = correspondenciaRegex.group(1);
            double coeficienteNumerico = (coeficienteTexto.isEmpty() || coeficienteTexto.equals("+")) ? 1.0 : 
                                         (coeficienteTexto.equals("-")) ? -1.0 : Double.parseDouble(coeficienteTexto);
            int indiceVariavel = Integer.parseInt(correspondenciaRegex.group(2).replaceAll("[^0-9]", ""));
            
            Map<String, Object> mapaTermo = new HashMap<>();
            mapaTermo.put("coeficiente", coeficienteNumerico);
            mapaTermo.put("variavel", indiceVariavel);
            listaTermosExtraidos.add(mapaTermo);
        }
        return listaTermosExtraidos;
    }

    public static List<Map<String, Object>> lerTodosProblemas(String caminhoArquivo) throws Exception {
        List<Map<String, Object>> listaProblemasProcessados = new ArrayList<>();
        List<String> blocoLinhasProblemaAtual = new ArrayList<>();
        String tituloDoProblemaAtual = "Problema sem título";

        try (BufferedReader leitorArquivo = new BufferedReader(new FileReader(caminhoArquivo))) {
            String linhaLida;
            while ((linhaLida = leitorArquivo.readLine()) != null) {
                linhaLida = linhaLida.trim();
                if (linhaLida.isEmpty()) continue;

                if (linhaLida.toLowerCase().contains("max z =") || linhaLida.toLowerCase().contains("min z =")) {
                    
                    if (!blocoLinhasProblemaAtual.isEmpty() && (blocoLinhasProblemaAtual.get(0).toLowerCase().contains("max z =") || blocoLinhasProblemaAtual.get(0).toLowerCase().contains("min z ="))) {
                        listaProblemasProcessados.add(analisarEProcessarBloco(blocoLinhasProblemaAtual, tituloDoProblemaAtual));
                        blocoLinhasProblemaAtual.clear();
                        tituloDoProblemaAtual = "Problema sem título";
                    }
                    blocoLinhasProblemaAtual.add(linhaLida);
                } 
                
                else if (linhaLida.contains("<=") || linhaLida.contains(">=") || (linhaLida.contains("=") && !linhaLida.contains("max") && !linhaLida.contains("min"))) {
                    blocoLinhasProblemaAtual.add(linhaLida);
                } 
                
                else {
                    if (!blocoLinhasProblemaAtual.isEmpty()) {
                        listaProblemasProcessados.add(analisarEProcessarBloco(blocoLinhasProblemaAtual, tituloDoProblemaAtual));
                        blocoLinhasProblemaAtual.clear();
                    }
                    tituloDoProblemaAtual = linhaLida;
                }
            }
            
            if (!blocoLinhasProblemaAtual.isEmpty()) {
                listaProblemasProcessados.add(analisarEProcessarBloco(blocoLinhasProblemaAtual, tituloDoProblemaAtual));
            }
        }
        return listaProblemasProcessados;
    }

    private static Map<String, Object> analisarEProcessarBloco(List<String> linhasDoProblema, String titulo) throws Exception {
        if (linhasDoProblema.isEmpty()) return null;

        String linhaFuncaoObjetivo = linhasDoProblema.get(0).toLowerCase();
        String tipoOtimizacao = linhaFuncaoObjetivo.contains("max") ? "max" : "min";

        String[] partesDaFO = linhaFuncaoObjetivo.split("=");
        if (partesDaFO.length < 2) throw new Exception("Função Objetivo inválida no problema: " + titulo);
        List<Map<String, Object>> listaTermosFO = capturarTermos(partesDaFO[1]);

        int maiorIndiceVariavel = 0;
        for (Map<String, Object> termo : listaTermosFO) {
            maiorIndiceVariavel = Math.max(maiorIndiceVariavel, (int) termo.get("variavel"));
        }

        List<double[]> listaLinhasMatrizA_Previa = new ArrayList<>();
        List<Double> listaValoresVetorB_RHS = new ArrayList<>();
        List<String> listaOperadoresRestricoes = new ArrayList<>();
        int contadorVariaveisFolgaExcesso = 0;

        for (int i = 1; i < linhasDoProblema.size(); i++) {
            String linhaRestricao = linhasDoProblema.get(i);
            String operadorEncontrado = linhaRestricao.contains(">=") ? ">=" : linhaRestricao.contains("<=") ? "<=" : linhaRestricao.contains("=") ? "=" : "";
            if (operadorEncontrado.isEmpty()) continue;

            String[] ladosDaRestricao = linhaRestricao.split(Pattern.quote(operadorEncontrado), 2);
            List<Map<String, Object>> listaTermosLadoEsquerdo = capturarTermos(ladosDaRestricao[0]);
            
            String textoLadoDireitoRHS = ladosDaRestricao[1].replace(",", ".").trim();
            Pattern padraoNumericoRHS = Pattern.compile("^-?\\d*\\.?\\d+(?:[eE][-+]?\\d+)?");
            Matcher correspondenciaNumericaRHS = padraoNumericoRHS.matcher(textoLadoDireitoRHS);
            double valorNumericoRHS = correspondenciaNumericaRHS.find() ? Double.parseDouble(correspondenciaNumericaRHS.group()) : 0.0;

            double[] coeficientesRestricao = new double[maiorIndiceVariavel];
            for (Map<String, Object> termo : listaTermosLadoEsquerdo) {
                int indiceAjustado = (int) termo.get("variavel") - 1;
                if (indiceAjustado < maiorIndiceVariavel) {
                    coeficientesRestricao[indiceAjustado] = (double) termo.get("coeficiente");
                }
            }

            if (!operadorEncontrado.equals("=")) contadorVariaveisFolgaExcesso++;
            listaLinhasMatrizA_Previa.add(coeficientesRestricao);
            listaValoresVetorB_RHS.add(valorNumericoRHS);
            listaOperadoresRestricoes.add(operadorEncontrado);
        }

        int totalColunasMatrizA = maiorIndiceVariavel + contadorVariaveisFolgaExcesso;
        double[][] matrizAFinal = new double[listaLinhasMatrizA_Previa.size()][totalColunasMatrizA];
        int posicaoAtualFolga = 0;

        for (int i = 0; i < listaLinhasMatrizA_Previa.size(); i++) {
            double[] coeficientesOriginais = listaLinhasMatrizA_Previa.get(i);
            for (int j = 0; j < maiorIndiceVariavel; j++) {
                matrizAFinal[i][j] = coeficientesOriginais[j];
            }
            String operador = listaOperadoresRestricoes.get(i);
            if (operador.equals("<=")) {
                matrizAFinal[i][maiorIndiceVariavel + posicaoAtualFolga++] = 1.0;
            } else if (operador.equals(">=")) {
                matrizAFinal[i][maiorIndiceVariavel + posicaoAtualFolga++] = -1.0;
            }
        }

        double[] vetorCustosFinal = new double[totalColunasMatrizA];
        for (Map<String, Object> termo : listaTermosFO) {
            vetorCustosFinal[(int) termo.get("variavel") - 1] = (double) termo.get("coeficiente");
        }

        double[] vetorB_RHS_Final = new double[listaValoresVetorB_RHS.size()];
        for (int i = 0; i < listaValoresVetorB_RHS.size(); i++) {
            vetorB_RHS_Final[i] = listaValoresVetorB_RHS.get(i);
        }

        Map<String, Object> mapaEstruturaProblema = new HashMap<>();
        mapaEstruturaProblema.put("titulo", titulo);
        mapaEstruturaProblema.put("matrizA", matrizAFinal);
        mapaEstruturaProblema.put("vetorB", vetorB_RHS_Final);
        mapaEstruturaProblema.put("vetorC", vetorCustosFinal);
        mapaEstruturaProblema.put("tipoOtimizacao", tipoOtimizacao);
        mapaEstruturaProblema.put("numVariaveisOriginais", maiorIndiceVariavel);
        mapaEstruturaProblema.put("operadoresRestricoes", listaOperadoresRestricoes.toArray(new String[0]));
        return mapaEstruturaProblema;
    }
}
