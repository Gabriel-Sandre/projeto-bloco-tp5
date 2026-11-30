package br.com.infnet.estagiocli;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

// Leitura do teclado e impressao das respostas (como nos projetos de console do bloco 1)
public class Console {
    private static final Scanner teclado = new Scanner(System.in);

    public static String lerTexto(String pergunta) {
        System.out.print(pergunta + ": ");
        String resposta = teclado.nextLine().trim();
        // Para gravar uma demonstracao com as respostas vindas de um arquivo: java -Destagio.eco=true ...
        if (Boolean.getBoolean("estagio.eco")) {
            System.out.println(resposta);
        }
        return resposta;
    }

    public static Long lerNumero(String pergunta) {
        while (true) {
            try {
                return Long.parseLong(lerTexto(pergunta));
            } catch (NumberFormatException e) {
                System.out.println("  Digite um número.");
            }
        }
    }

    public static String lerData(String pergunta) {
        while (true) {
            String texto = lerTexto(pergunta + " (AAAA-MM-DD)");
            try {
                return LocalDate.parse(texto).toString();
            } catch (DateTimeParseException e) {
                System.out.println("  Data inválida. Exemplo: 2027-03-15");
            }
        }
    }

    public static String lerDataHora(String pergunta) {
        while (true) {
            String texto = lerTexto(pergunta + " (AAAA-MM-DD HH:MM)");
            try {
                return LocalDateTime.parse(texto.replace(" ", "T")).toString();
            } catch (DateTimeParseException e) {
                System.out.println("  Data/hora inválida. Exemplo: 2026-12-01 14:30");
            }
        }
    }

    public static boolean lerSimNao(String pergunta) {
        return lerTexto(pergunta + " (s/n)").equalsIgnoreCase("s");
    }

    // Monta o corpo JSON: mapa("vagaId", 3, "motivo", "x") -> {"vagaId":3,"motivo":"x"}
    public static Map<String, Object> mapa(Object... chavesEValores) {
        Map<String, Object> corpo = new LinkedHashMap<>();
        for (int i = 0; i < chavesEValores.length; i += 2) {
            corpo.put((String) chavesEValores[i], chavesEValores[i + 1]);
        }
        return corpo;
    }

    // Imprime a resposta da API: cada objeto vira uma linha "campo: valor | campo: valor"
    public static void imprimir(Object resposta) {
        if (resposta instanceof List<?> lista) {
            if (lista.isEmpty()) {
                System.out.println("  (nenhum registro)");
            }
            for (Object item : lista) {
                imprimir(item);
            }
        } else if (resposta instanceof Map<?, ?> objeto) {
            StringBuilder linha = new StringBuilder("  ");
            for (Map.Entry<?, ?> campo : objeto.entrySet()) {
                Object valor = campo.getValue();
                if (valor == null || (valor instanceof List<?> l && l.isEmpty())) {
                    continue;
                }
                if (valor instanceof Map<?, ?> || valor instanceof List<?>) {
                    if (linha.length() > 2) {
                        System.out.println(linha);
                    }
                    System.out.println("  -- " + campo.getKey() + ":");
                    imprimir(valor);
                    linha = new StringBuilder("  ");
                } else {
                    linha.append(campo.getKey()).append(": ").append(valor).append(" | ");
                }
            }
            if (linha.length() > 2) {
                System.out.println(linha);
            }
        } else if (resposta != null) {
            System.out.println("  " + resposta);
        }
    }
}
