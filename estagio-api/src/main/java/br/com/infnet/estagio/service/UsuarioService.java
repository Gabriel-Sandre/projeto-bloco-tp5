package br.com.infnet.estagio.service;

import br.com.infnet.estagio.exception.AcessoNegadoException;
import br.com.infnet.estagio.exception.NaoEncontradoException;
import br.com.infnet.estagio.model.PerfilAcesso;
import br.com.infnet.estagio.model.Usuario;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

// UC14 - Autenticar e gerir perfis de acesso
@Service
public class UsuarioService {
    private static final String ARQUIVO = "usuarios.csv";
    private static final String CABECALHO = "id;nome;email;senha;perfil;instituicao;curso;area";

    private final CsvService csv;
    private final List<Usuario> usuarios = new ArrayList<>();
    private Long proximoId = 1L;

    public UsuarioService(CsvService csv) {
        this.csv = csv;
        carregar();
        if (usuarios.isEmpty()) {
            // Primeira execucao: usuarios de exemplo (como as 3 missoes do construtor do MissaoService)
            incluir(new Usuario(null, "Marina Souza", "marina@empresa.com", "rh123", PerfilAcesso.RH, null, null, "Recursos Humanos"));
            incluir(new Usuario(null, "Carlos Lima", "carlos@empresa.com", "gestor123", PerfilAcesso.GESTOR, null, null, "Tecnologia"));
            incluir(new Usuario(null, "Paula Reis", "paula@empresa.com", "gestor123", PerfilAcesso.GESTOR, null, null, "Recursos Humanos"));
            incluir(new Usuario(null, "Ricardo Alves", "ricardo@ufexemplo.edu.br", "coord123", PerfilAcesso.COORDENADOR, "Universidade Federal Exemplo", null, null));
            incluir(new Usuario(null, "Helena Duarte", "helena@fatecexemplo.edu.br", "coord123", PerfilAcesso.COORDENADOR, "Faculdade de Tecnologia Exemplo", null, null));
            incluir(new Usuario(null, "Ana Ferreira", "ana@email.com", "aluno123", PerfilAcesso.ESTUDANTE, "Universidade Federal Exemplo", "Engenharia de Software", null));
            incluir(new Usuario(null, "Bruno Costa", "bruno@email.com", "aluno123", PerfilAcesso.ESTUDANTE, "Faculdade de Tecnologia Exemplo", "Sistemas de Informacao", null));
            incluir(new Usuario(null, "Carla Mendes", "carla@email.com", "aluno123", PerfilAcesso.ESTUDANTE, "Faculdade de Tecnologia Exemplo", "Sistemas de Informacao", null));
            salvar();
        }
    }

    // UC14, passos 1 a 3 (fluxo 2a: a mensagem nao diz se errou o email ou a senha)
    public Usuario login(String email, String senha) {
        for (Usuario usuario : usuarios) {
            if (usuario.getEmail().equalsIgnoreCase(email) && usuario.getSenha().equals(senha)) {
                return usuario;
            }
        }
        throw new IllegalArgumentException("Email ou senha inválidos");
    }

    public List<Usuario> listarTodos() {
        return usuarios;
    }

    public Usuario buscarPeloId(Long id) {
        for (Usuario usuario : usuarios) {
            if (usuario.getId().equals(id)) {
                return usuario;
            }
        }
        return null;
    }

    public Usuario obter(Long id) {
        Usuario usuario = buscarPeloId(id);
        if (usuario == null) {
            throw new NaoEncontradoException("Usuário " + id + " não encontrado");
        }
        return usuario;
    }

    // UC14, passo 3: confere se quem esta logado tem um dos perfis permitidos
    public Usuario exigirPerfil(Long usuarioId, PerfilAcesso... permitidos) {
        Usuario usuario = buscarPeloId(usuarioId);
        if (usuario == null) {
            throw new AcessoNegadoException("Usuário não identificado. Faça login novamente");
        }
        for (PerfilAcesso perfil : permitidos) {
            if (usuario.getPerfil() == perfil) {
                return usuario;
            }
        }
        throw new AcessoNegadoException("O perfil " + usuario.getPerfil() + " não pode fazer esta operação");
    }

    public List<Usuario> listarPorPerfil(PerfilAcesso perfil) {
        List<Usuario> resultado = new ArrayList<>();
        for (Usuario usuario : usuarios) {
            if (usuario.getPerfil() == perfil) {
                resultado.add(usuario);
            }
        }
        return resultado;
    }

    public List<Usuario> listarCoordenadoresDa(String instituicao) {
        List<Usuario> resultado = new ArrayList<>();
        for (Usuario usuario : listarPorPerfil(PerfilAcesso.COORDENADOR)) {
            if (usuario.getInstituicao().equalsIgnoreCase(instituicao)) {
                resultado.add(usuario);
            }
        }
        return resultado;
    }

    /**
     * UC14 passo 4 (o RH cadastra gestores, coordenadores e outros RH)
     * e UC03 passo 5 (o estudante cria o proprio cadastro, sem precisar de login).
     */
    public Usuario cadastrar(Long solicitanteId, Usuario novo) {
        if (novo.getPerfil() != PerfilAcesso.ESTUDANTE) {
            exigirPerfil(solicitanteId, PerfilAcesso.RH);
        }
        if (novo.getPerfil() == PerfilAcesso.ESTUDANTE
                && (vazio(novo.getInstituicao()) || vazio(novo.getCurso()))) {
            throw new IllegalArgumentException("O estudante deve informar instituição e curso");
        }
        for (Usuario usuario : usuarios) {
            if (usuario.getEmail().equalsIgnoreCase(novo.getEmail())) {
                throw new IllegalArgumentException("Já existe um usuário com esse email");
            }
        }
        incluir(novo);
        salvar();
        return novo;
    }

    // UC14 passo 4 e fluxo 4a: o RH remove acessos, mas nunca o proprio
    public void remover(Long solicitanteId, Long id) {
        exigirPerfil(solicitanteId, PerfilAcesso.RH);
        if (solicitanteId.equals(id)) {
            throw new IllegalStateException("O RH não pode remover o próprio acesso");
        }
        boolean removeu = false;
        for (int i = 0; i < usuarios.size(); i++) {
            if (usuarios.get(i).getId().equals(id)) {
                usuarios.remove(i);
                removeu = true;
            }
        }
        if (!removeu) {
            throw new NaoEncontradoException("Usuário " + id + " não encontrado");
        }
        salvar();
    }

    private void incluir(Usuario usuario) {
        usuario.setId(proximoId++);
        usuarios.add(usuario);
    }

    private boolean vazio(String texto) {
        return texto == null || texto.isBlank();
    }

    private void carregar() {
        for (String[] c : csv.ler(ARQUIVO)) {
            Usuario usuario = new Usuario(Long.parseLong(c[0]), c[1], c[2], c[3], PerfilAcesso.valueOf(c[4]),
                    CsvService.texto(c[5]), CsvService.texto(c[6]), CsvService.texto(c[7]));
            usuarios.add(usuario);
            proximoId = Math.max(proximoId, usuario.getId() + 1);
        }
    }

    private void salvar() {
        List<String> linhas = new ArrayList<>();
        for (Usuario u : usuarios) {
            linhas.add(CsvService.linha(u.getId(), u.getNome(), u.getEmail(), u.getSenha(), u.getPerfil(),
                    u.getInstituicao(), u.getCurso(), u.getArea()));
        }
        csv.gravar(ARQUIVO, CABECALHO, linhas);
    }
}
