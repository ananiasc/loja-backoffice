package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.dto.OpcaoPerfil;
import br.com.ananias.lojabackoffice.dto.UsuarioForm;
import br.com.ananias.lojabackoffice.dto.UsuarioResumo;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.security.RegraDeSenha;
import br.com.ananias.lojabackoffice.service.UsuarioService;
import br.com.ananias.lojabackoffice.util.Mensagens;
import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Component;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Component
@ViewScoped
public class UsuariosBean implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final String CONFLITO = "Este usuário foi alterado por outra pessoa. Abra-o de novo para continuar.";

    private final transient UsuarioService servico;
    private final transient Acesso acesso;

    private String texto;
    private String situacao = "ATIVOS";
    private List<UsuarioResumo> usuarios = List.of();
    private UsuarioResumo selecionado;
    private UsuarioForm form;
    private List<OpcaoPerfil> opcoes = List.of();
    private List<String> fixos = List.of();

    public UsuariosBean(UsuarioService servico, Acesso acesso) {
        this.servico = servico;
        this.acesso = acesso;
    }

    @PostConstruct
    public void iniciar() {
        buscar();
    }

    public void buscar() {
        try {
            usuarios = servico.listar(texto, ativoDoFiltro());
        } catch (NegocioException e) {
            Mensagens.erro(e.getMessage());
        }
    }

    public void visualizar(UsuarioResumo linha) {
        try {
            selecionado = servico.detalhar(linha.getId());
        } catch (NegocioException e) {
            Mensagens.erro(e.getMessage());
        }
    }

    public void novo() {
        form = servico.paraIncluir();
        opcoes = servico.opcoesDePerfil();
        fixos = List.of();
    }

    public void alterar(UsuarioResumo linha) {
        try {
            form = servico.paraAlterar(linha.getId());
            opcoes = servico.opcoesDePerfil();
            fixos = servico.perfisFixos(form.getId());
        } catch (NegocioException e) {
            form = null;
            Mensagens.erro(e.getMessage());
        }
    }

    public void salvar() {
        if (form == null) {
            return;
        }
        try {
            gravar();
            form = null;
            buscar();
        } catch (NegocioException e) {
            Mensagens.erroNoModal(e.getMessage());
        } catch (OptimisticLockingFailureException e) {
            Mensagens.erroNoModal(CONFLITO);
        }
    }

    public void excluir(UsuarioResumo linha) {
        try {
            servico.excluir(linha.getId());
            Mensagens.info("Usuário excluído.");
        } catch (NegocioException e) {
            Mensagens.erro(e.getMessage());
        }
        buscar();
    }

    private void gravar() {
        if (form.isInclusao()) {
            servico.incluir(form);
            Mensagens.info("Usuário incluído.");
            return;
        }
        servico.alterar(form);
        Mensagens.info("Usuário alterado.");
    }

    private Boolean ativoDoFiltro() {
        if ("ATIVOS".equals(situacao)) {
            return Boolean.TRUE;
        }
        if ("INATIVOS".equals(situacao)) {
            return Boolean.FALSE;
        }
        return null;
    }

    public String getTituloDoCadastro() {
        if (form == null) {
            return "Usuário";
        }
        if (form.isInclusao()) {
            return "Novo usuário";
        }
        return "Alterar usuário";
    }

    public boolean isMostraSenha() {
        return form != null && (form.isInclusao() || !form.getLogin().equals(acesso.getLogin()));
    }

    public String getRotuloDaSenha() {
        if (form == null || form.isInclusao()) {
            return "Senha inicial";
        }
        return "Nova senha (deixe em branco para manter)";
    }

    public boolean podeExcluir(UsuarioResumo linha) {
        return isPodeExcluir() && !linha.getLogin().equals(acesso.getLogin());
    }

    public boolean isPodeIncluir() {
        return acesso.tem(CodigoPermissao.USUARIO_INCLUIR);
    }

    public boolean isPodeAlterar() {
        return acesso.tem(CodigoPermissao.USUARIO_ALTERAR);
    }

    public boolean isPodeExcluir() {
        return acesso.tem(CodigoPermissao.USUARIO_EXCLUIR);
    }

    public String getRegraDeSenha() {
        return RegraDeSenha.DESCRICAO;
    }

    public String getTexto() {
        return texto;
    }

    public void setTexto(String texto) {
        this.texto = texto;
    }

    public String getSituacao() {
        return situacao;
    }

    public void setSituacao(String situacao) {
        this.situacao = situacao;
    }

    public List<UsuarioResumo> getUsuarios() {
        return usuarios;
    }

    public UsuarioResumo getSelecionado() {
        return selecionado;
    }

    public UsuarioForm getForm() {
        return form;
    }

    public List<OpcaoPerfil> getOpcoes() {
        return opcoes;
    }

    public List<String> getFixos() {
        return fixos;
    }
}
