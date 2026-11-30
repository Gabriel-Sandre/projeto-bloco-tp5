package br.com.infnet.estagio.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Persistencia em arquivos CSV (a mesma ideia do TP3 e do TP4).
 * Cada service guarda os dados numa lista em memoria e, a cada alteracao,
 * regrava o arquivo inteiro. Ao subir a aplicacao, a lista e lida do arquivo.
 *
 * O separador e ";" para nao confundir com a virgula dos textos.
 */
@Service
public class CsvService {
    private final String pasta;

    // @Value le a pasta do application.properties (estagio.pasta-dados)
    public CsvService(@Value("${estagio.pasta-dados}") String pasta) {
        this.pasta = pasta;
    }

    // Devolve as linhas ja separadas em colunas, sem o cabecalho
    public List<String[]> ler(String arquivo) {
        List<String[]> linhas = new ArrayList<>();
        File file = new File(pasta, arquivo);
        if (!file.exists()) {
            return linhas;
        }
        try (BufferedReader leitor = new BufferedReader(new FileReader(file, StandardCharsets.UTF_8))) {
            String linha = leitor.readLine(); // pula o cabecalho
            while ((linha = leitor.readLine()) != null) {
                if (!linha.isBlank()) {
                    linhas.add(linha.split(";", -1));
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Erro ao ler o arquivo " + arquivo, e);
        }
        return linhas;
    }

    public void gravar(String arquivo, String cabecalho, List<String> linhas) {
        new File(pasta).mkdirs();
        try (FileWriter escritor = new FileWriter(new File(pasta, arquivo), StandardCharsets.UTF_8)) {
            escritor.write(cabecalho + "\n");
            for (String linha : linhas) {
                escritor.write(linha + "\n");
            }
        } catch (IOException e) {
            throw new RuntimeException("Erro ao gravar o arquivo " + arquivo, e);
        }
    }

    // ---- ajudantes para montar e ler as colunas ----

    // Junta os valores numa linha: null vira vazio e ";" do texto vira ","
    public static String linha(Object... valores) {
        List<String> colunas = new ArrayList<>();
        for (Object valor : valores) {
            colunas.add(valor == null ? "" : valor.toString().replace(";", ",").replace("\n", " "));
        }
        return String.join(";", colunas);
    }

    public static String texto(String valor) {
        return valor.isEmpty() ? null : valor;
    }

    public static Long numero(String valor) {
        return valor.isEmpty() ? null : Long.parseLong(valor);
    }

    public static Integer inteiro(String valor) {
        return valor.isEmpty() ? null : Integer.parseInt(valor);
    }

    public static Double decimal(String valor) {
        return valor.isEmpty() ? null : Double.parseDouble(valor);
    }

    public static LocalDate data(String valor) {
        return valor.isEmpty() ? null : LocalDate.parse(valor);
    }

    public static LocalDateTime dataHora(String valor) {
        return valor.isEmpty() ? null : LocalDateTime.parse(valor);
    }
}
