package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.dto.OpcaoPerfil;
import br.com.ananias.lojabackoffice.dto.UsuarioFiltroDTO;
import br.com.ananias.lojabackoffice.dto.UsuarioForm;
import br.com.ananias.lojabackoffice.dto.UsuarioListaDTO;
import br.com.ananias.lojabackoffice.dto.UsuarioResumo;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.lazy.UsuarioLazyDataModel;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.security.RegraDeSenha;
import br.com.ananias.lojabackoffice.service.UsuarioService;
import br.com.ananias.lojabackoffice.util.jsf.FacesUtil;
import br.com.ananias.lojabackoffice.util.jsf.UtilMensagens;
import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.view.ViewScoped;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Component;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Component
@ViewScoped
@RequiredArgsConstructor
public class UsuariosBean implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final String CONFLITO = "Este usuário foi alterado por outra pessoa. Abra-o de novo para continuar.";

    private final transient UsuarioService servico;
    private final transient Acesso acesso;

    @Getter
    private final UsuarioLazyDataModel usuarios;
    @Getter
    private UsuarioFiltroDTO filtro;
    @Getter
    private UsuarioResumo selecionado;
    @Getter
    private UsuarioForm form;
    @Getter
    private List<OpcaoPerfil> opcoes = List.of();
    @Getter
    private List<String> fixos = List.of();

    @PostConstruct
    public void inicializar() {
        filtro = new UsuarioFiltroDTO();
        pesquisar();
    }

    public void pesquisar() {
        usuarios.setFiltro(filtro);
    }

    public void limpar() {
        inicializar();
    }

    public void visualizar(UsuarioListaDTO linha) {
        selecionado = null;
        try {
            selecionado = servico.detalhar(linha.getId());
        } catch (NegocioException e) {
            UtilMensagens.mensagemError(e.getMessage());
            FacesUtil.validationFailed();
        }
    }

    public void novo() {
        limparCadastro();
        form = servico.paraIncluir();
        opcoes = servico.opcoesDePerfil();
    }

    public void alterar(UsuarioListaDTO linha) {
        limparCadastro();
        try {
            form = servico.paraAlterar(linha.getId());
            opcoes = servico.opcoesDePerfil();
            fixos = servico.perfisFixos(form.getId());
        } catch (NegocioException e) {
            limparCadastro();
            UtilMensagens.mensagemError(e.getMessage());
            FacesUtil.validationFailed();
        }
    }

    public void salvar() {
        if (form == null) {
            return;
        }
        try {
            gravar();
            limparCadastro();
        } catch (NegocioException e) {
            UtilMensagens.mensagemComponenteEspecifico(UtilMensagens.COMPONENTE_DO_MODAL, e.getMessage(),
                    FacesMessage.SEVERITY_ERROR);
            FacesUtil.validationFailed();
        } catch (OptimisticLockingFailureException e) {
            UtilMensagens.mensagemComponenteEspecifico(UtilMensagens.COMPONENTE_DO_MODAL, CONFLITO,
                    FacesMessage.SEVERITY_ERROR);
            FacesUtil.validationFailed();
        }
    }

    public void excluir(UsuarioListaDTO linha) {
        try {
            servico.excluir(linha.getId());
            UtilMensagens.mensagemInfo("Usuário excluído.");
        } catch (NegocioException e) {
            UtilMensagens.mensagemError(e.getMessage());
            FacesUtil.validationFailed();
        }
    }

    private void gravar() {
        if (form.isInclusao()) {
            servico.incluir(form);
            UtilMensagens.mensagemInfo("Usuário incluído.");
            return;
        }
        servico.alterar(form);
        UtilMensagens.mensagemInfo("Usuário alterado.");
    }

    private void limparCadastro() {
        form = null;
        opcoes = List.of();
        fixos = List.of();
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
        if (form == null) {
            return false;
        }
        return form.isInclusao() || !form.getLogin().equals(acesso.getLogin());
    }

    public String getRotuloDaSenha() {
        if (form == null || form.isInclusao()) {
            return "Senha inicial";
        }
        return "Nova senha (deixe em branco para manter)";
    }

    public boolean podeExcluir(UsuarioListaDTO linha) {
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
}
