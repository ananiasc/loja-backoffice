package br.com.ananias.lojabackoffice.service.impl;

import br.com.ananias.lojabackoffice.dto.ArquivoHigienizado;
import br.com.ananias.lojabackoffice.dto.EstiloFiltroDTO;
import br.com.ananias.lojabackoffice.dto.EstiloForm;
import br.com.ananias.lojabackoffice.dto.EstiloListaDTO;
import br.com.ananias.lojabackoffice.dto.EstiloResumo;
import br.com.ananias.lojabackoffice.enums.TipoArquivoEnum;
import br.com.ananias.lojabackoffice.event.ImagemTrocada;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Estilo;
import br.com.ananias.lojabackoffice.repository.EstiloRepository;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.service.ArquivoService;
import br.com.ananias.lojabackoffice.service.EstiloService;
import br.com.ananias.lojabackoffice.service.ImagemService;
import br.com.ananias.lojabackoffice.specifications.EstiloSpecification;
import br.com.ananias.lojabackoffice.specifications.OrdenacaoUtil;
import br.com.ananias.lojabackoffice.util.ImagemUtil;
import br.com.ananias.lojabackoffice.util.SlugUtil;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;

@Service
@Transactional
@RequiredArgsConstructor
public class EstiloServiceImpl implements EstiloService {

    private static final String NAO_ENCONTRADO = "Estilo não encontrado.";
    private static final String CONFLITO = "Este estilo foi alterado por outra pessoa. Abra-o de novo para continuar.";

    private final EstiloRepository estilos;
    private final Acesso acesso;
    private final Validator validator;
    private final ArquivoService arquivos;
    private final ImagemService imagens;
    private final ApplicationEventPublisher eventos;

    @Transactional(readOnly = true)
    @Override
    public Page<EstiloListaDTO> buscaPaginada(EstiloFiltroDTO filtro) {
        acesso.exigir(CodigoPermissao.ESTILO_VISUALIZAR);
        conferir(filtro);
        return estilos.findAll(EstiloSpecification.build(filtro), paginacao(filtro)).map(EstiloListaDTO::new);
    }

    @Transactional(readOnly = true)
    @Override
    public EstiloResumo detalhar(Long id) {
        acesso.exigir(CodigoPermissao.ESTILO_VISUALIZAR);
        return new EstiloResumo(encontrar(id));
    }

    @Override
    public EstiloForm paraIncluir() {
        acesso.exigir(CodigoPermissao.ESTILO_INCLUIR);
        return new EstiloForm();
    }

    @Transactional(readOnly = true)
    @Override
    public EstiloForm paraAlterar(Long id) {
        acesso.exigir(CodigoPermissao.ESTILO_ALTERAR);
        Estilo estilo = encontrar(id);
        EstiloForm form = new EstiloForm();
        form.setId(estilo.getId());
        form.setVersao(estilo.getVersao());
        form.setNome(estilo.getNome());
        form.setOrdem(estilo.getOrdem());
        form.setAtivo(estilo.isAtivo());
        form.setNomeDaImagem(ImagemUtil.nomeDe(estilo.getImagemUrl()));
        return form;
    }

    @Override
    public void anexarImagem(EstiloForm form, byte[] conteudo) {
        exigirGravacao(form);
        form.setImagemNova(arquivos.higienizar(conteudo, TipoArquivoEnum.IMAGENS_DE_PRODUTO));
    }

    @Transactional(readOnly = true)
    @Override
    public Optional<byte[]> imagem(String nome) {
        acesso.exigir(CodigoPermissao.ESTILO_VISUALIZAR);
        return imagens.buscar(nome);
    }

    @Override
    public Long incluir(EstiloForm form) {
        acesso.exigir(CodigoPermissao.ESTILO_INCLUIR);
        conferir(form);
        String nome = form.getNome().strip();
        exigirNomeLivre(nome, null);
        String slug = SlugUtil.slugLimitado(nome);
        if (slug.isEmpty()) {
            throw new NegocioException("O nome precisa ter ao menos uma letra ou número.");
        }
        if (estilos.existsBySlug(slug)) {
            throw new NegocioException("Já existe um estilo com o endereço \"" + slug + "\". Escolha outro nome.");
        }
        Estilo estilo = new Estilo();
        estilo.setNome(nome);
        estilo.setSlug(slug);
        estilo.setOrdem(form.getOrdem());
        estilo.setAtivo(form.isAtivo());
        enviarImagemNova(estilo, form);
        return estilos.saveAndFlush(estilo).getId();
    }

    @Override
    public void alterar(EstiloForm form) {
        acesso.exigir(CodigoPermissao.ESTILO_ALTERAR);
        Estilo estilo = encontrar(form.getId());
        if (!Objects.equals(estilo.getVersao(), form.getVersao())) {
            throw new NegocioException(CONFLITO);
        }
        conferir(form);
        String nome = form.getNome().strip();
        exigirNomeLivre(nome, estilo.getId());
        estilo.setNome(nome);
        estilo.setOrdem(form.getOrdem());
        estilo.setAtivo(form.isAtivo());
        enviarImagemNova(estilo, form);
        estilos.flush();
    }

    @Override
    public void excluir(Long id) {
        acesso.exigir(CodigoPermissao.ESTILO_EXCLUIR);
        Estilo estilo = encontrar(id);
        String imagem = ImagemUtil.nomeDe(estilo.getImagemUrl());
        estilos.delete(estilo);
        estilos.flush();
        if (imagem != null) {
            eventos.publishEvent(new ImagemTrocada(null, imagem));
        }
    }

    private void enviarImagemNova(Estilo estilo, EstiloForm form) {
        ArquivoHigienizado nova = form.getImagemNova();
        if (nova == null) {
            return;
        }
        String antiga = ImagemUtil.nomeDe(estilo.getImagemUrl());
        String nome = ImagemUtil.nomeNovo(estilo.getSlug(), nova.tipo());
        estilo.setImagemUrl(imagens.enviar(nome, nova));
        eventos.publishEvent(new ImagemTrocada(nome, antiga));
    }

    private void exigirGravacao(EstiloForm form) {
        if (form.isInclusao()) {
            acesso.exigir(CodigoPermissao.ESTILO_INCLUIR);
            return;
        }
        acesso.exigir(CodigoPermissao.ESTILO_ALTERAR);
    }

    private void exigirNomeLivre(String nome, Long id) {
        if (estilos.existeNome(nome, id)) {
            throw new NegocioException("Já existe um estilo com este nome.");
        }
    }

    private Estilo encontrar(Long id) {
        if (id == null) {
            throw new NegocioException(NAO_ENCONTRADO);
        }
        return estilos.findById(id).orElseThrow(() -> new NegocioException(NAO_ENCONTRADO));
    }

    private static Pageable paginacao(EstiloFiltroDTO filtro) {
        Sort ordenacao = OrdenacaoUtil.criar(filtro.getSortBy(), Sort.by("ordem", "id"));
        return PageRequest.of(filtro.getQtdRegistros(), filtro.getPageSize(), ordenacao);
    }

    private void conferir(Object objeto) {
        validator.validate(objeto).stream()
                .min(Comparator.comparing(violacao -> violacao.getPropertyPath().toString()))
                .map(ConstraintViolation::getMessage)
                .ifPresent(mensagem -> {
                    throw new NegocioException(mensagem);
                });
    }
}
