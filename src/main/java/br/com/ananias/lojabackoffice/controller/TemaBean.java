package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.security.UsuarioLogado;
import br.com.ananias.lojabackoffice.service.UsuarioService;
import br.com.ananias.lojabackoffice.util.TemaUtil;
import br.com.ananias.lojabackoffice.util.jsf.FacesUtil;
import br.com.ananias.lojabackoffice.util.jsf.UtilMensagens;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Component
@SessionScope
@RequiredArgsConstructor
public class TemaBean implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient Acesso acesso;
    private final transient UsuarioService servico;

    private Long carregadoPara;
    private String tema = TemaUtil.TEMA_PADRAO;
    private String escolha;

    public String aplicar() {
        try {
            servico.gravarTema(escolha);
        } catch (NegocioException e) {
            UtilMensagens.mensagemError(e.getMessage());
            FacesUtil.validationFailed();
            return null;
        }
        tema = escolha;
        return "/app/aparencia?faces-redirect=true";
    }

    public List<String> getTemas() {
        return TemaUtil.TEMAS;
    }

    public String getTema() {
        Optional<UsuarioLogado> usuario = acesso.usuario();
        if (usuario.isEmpty()) {
            return TemaUtil.TEMA_PADRAO;
        }
        if (!Objects.equals(carregadoPara, usuario.get().getId())) {
            carregadoPara = usuario.get().getId();
            tema = TemaUtil.temaOuPadrao(usuario.get().getTema());
        }
        return tema;
    }

    public String getEscolha() {
        if (escolha == null) {
            return getTema();
        }
        return escolha;
    }

    public void setEscolha(String escolha) {
        this.escolha = escolha;
    }
}
