package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.dto.OpcaoPerfil;
import br.com.ananias.lojabackoffice.dto.UsuarioFiltroDTO;
import br.com.ananias.lojabackoffice.dto.UsuarioForm;
import br.com.ananias.lojabackoffice.dto.UsuarioListaDTO;
import br.com.ananias.lojabackoffice.dto.UsuarioResumo;
import org.springframework.data.domain.Page;

import java.util.List;

public interface UsuarioService {

    Page<UsuarioListaDTO> buscaPaginada(UsuarioFiltroDTO filtro);

    UsuarioResumo detalhar(Long id);

    UsuarioForm paraIncluir();

    UsuarioForm paraAlterar(Long id);

    List<OpcaoPerfil> opcoesDePerfil();

    List<String> perfisFixos(Long usuarioId);

    Long incluir(UsuarioForm form);

    void alterar(UsuarioForm form);

    void excluir(Long id);

    void gravarTema(String tema);

    void criarPrimeiroAdministrador(String login, String senha);
}
