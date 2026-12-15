package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.dto.GrupoDePermissoes;
import br.com.ananias.lojabackoffice.dto.PerfilForm;
import br.com.ananias.lojabackoffice.dto.PerfilResumo;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.service.PerfilService;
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
public class PerfisBean implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final String CONFLITO = "Este perfil foi alterado por outra pessoa. Abra-o de novo para continuar.";

    private final transient PerfilService servico;
    private final transient Acesso acesso;

    private String texto;
    private List<PerfilResumo> perfis = List.of();
    private PerfilResumo selecionado;
    private List<GrupoDePermissoes> gruposDoSelecionado = List.of();
    private PerfilForm form;
    private List<GrupoDePermissoes> grupos = List.of();

    public PerfisBean(PerfilService servico, Acesso acesso) {
        this.servico = servico;
        this.acesso = acesso;
    }

    @PostConstruct
    public void iniciar() {
        buscar();
    }

    public void buscar() {
        try {
            perfis = servico.listar(texto);
        } catch (NegocioException e) {
            Mensagens.erro(e.getMessage());
        }
    }

    public void visualizar(PerfilResumo linha) {
        try {
            selecionado = servico.detalhar(linha.getId());
            gruposDoSelecionado = servico.permissoesDe(linha.getId());
        } catch (NegocioException e) {
            Mensagens.erro(e.getMessage());
        }
    }

    public void novo() {
        form = servico.paraIncluir();
        grupos = servico.gruposParaEdicao(null);
    }

    public void alterar(PerfilResumo linha) {
        try {
            form = servico.paraAlterar(linha.getId());
            grupos = servico.gruposParaEdicao(form.getId());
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

    public void excluir(PerfilResumo linha) {
        try {
            servico.excluir(linha.getId());
            Mensagens.info("Perfil excluído.");
        } catch (NegocioException e) {
            Mensagens.erro(e.getMessage());
        }
        buscar();
    }

    private void gravar() {
        List<String> codigos = grupos.stream().flatMap(grupo -> grupo.getSelecionados().stream()).toList();
        if (form.isInclusao()) {
            servico.incluir(form, codigos);
            Mensagens.info("Perfil incluído.");
            return;
        }
        servico.alterar(form, codigos);
        Mensagens.info("Perfil alterado.");
    }

    public String getTituloDoCadastro() {
        if (form == null) {
            return "Perfil";
        }
        if (form.isInclusao()) {
            return "Novo perfil";
        }
        return "Alterar perfil";
    }

    public boolean isPodeIncluir() {
        return acesso.tem(CodigoPermissao.PERFIL_INCLUIR);
    }

    public boolean isPodeAlterar() {
        return acesso.tem(CodigoPermissao.PERFIL_ALTERAR);
    }

    public boolean isPodeExcluir() {
        return acesso.tem(CodigoPermissao.PERFIL_EXCLUIR);
    }

    public String getTexto() {
        return texto;
    }

    public void setTexto(String texto) {
        this.texto = texto;
    }

    public List<PerfilResumo> getPerfis() {
        return perfis;
    }

    public PerfilResumo getSelecionado() {
        return selecionado;
    }

    public List<GrupoDePermissoes> getGruposDoSelecionado() {
        return gruposDoSelecionado;
    }

    public PerfilForm getForm() {
        return form;
    }

    public List<GrupoDePermissoes> getGrupos() {
        return grupos;
    }
}
