package br.com.ananias.lojabackoffice.service.impl;

import br.com.ananias.lojabackoffice.dto.ClienteFiltroDTO;
import br.com.ananias.lojabackoffice.dto.ClienteListaDTO;
import br.com.ananias.lojabackoffice.dto.ClienteResumo;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.Cliente;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.repository.ClienteRepository;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.service.ClienteService;
import br.com.ananias.lojabackoffice.specifications.ClienteSpecification;
import br.com.ananias.lojabackoffice.specifications.OrdenacaoUtil;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.regex.Pattern;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ClienteServiceImpl implements ClienteService {

    private static final String NAO_ENCONTRADO = "Cliente não encontrado.";
    private static final int TAMANHO_MAXIMO_DO_MOTIVO = 500;
    private static final Pattern CONTROLE_FORA_DE_QUEBRA_DE_LINHA = Pattern.compile("[\\p{Cntrl}&&[^\\r\\n\\t]]");

    private final ClienteRepository clientes;
    private final Acesso acesso;
    private final Validator validator;

    @Override
    public Page<ClienteListaDTO> buscaPaginada(ClienteFiltroDTO filtro) {
        acesso.exigir(CodigoPermissao.CLIENTE_VISUALIZAR);
        conferir(filtro);
        return clientes.findAll(ClienteSpecification.build(filtro), paginacao(filtro)).map(ClienteListaDTO::new);
    }

    @Override
    public ClienteResumo detalhar(Long id) {
        acesso.exigir(CodigoPermissao.CLIENTE_VISUALIZAR);
        if (id == null) {
            throw new NegocioException(NAO_ENCONTRADO);
        }
        return clientes.detalhar(id).orElseThrow(() -> new NegocioException(NAO_ENCONTRADO));
    }

    @Transactional
    @Override
    public void bloquear(Long id, String motivo) {
        acesso.exigir(CodigoPermissao.CLIENTE_BLOQUEAR);
        String motivoLimpo = motivoValido(motivo);
        Cliente cliente = paraBloqueio(id);
        if (!cliente.isAtivo()) {
            throw new NegocioException("Este cliente já está bloqueado.");
        }
        cliente.bloquear(motivoLimpo, acesso.exigirUsuario().getId());
    }

    @Transactional
    @Override
    public void desbloquear(Long id) {
        acesso.exigir(CodigoPermissao.CLIENTE_BLOQUEAR);
        Cliente cliente = paraBloqueio(id);
        if (cliente.isAtivo()) {
            throw new NegocioException("Este cliente não está bloqueado.");
        }
        cliente.desbloquear();
    }

    private Cliente paraBloqueio(Long id) {
        if (id == null) {
            throw new NegocioException(NAO_ENCONTRADO);
        }
        return clientes.buscarParaBloqueio(id).orElseThrow(() -> new NegocioException(NAO_ENCONTRADO));
    }

    private static String motivoValido(String motivo) {
        if (motivo == null || motivo.isBlank()) {
            return null;
        }
        String limpo = motivo.strip();
        if (limpo.length() > TAMANHO_MAXIMO_DO_MOTIVO) {
            throw new NegocioException("O motivo deve ter até 500 caracteres.");
        }
        if (CONTROLE_FORA_DE_QUEBRA_DE_LINHA.matcher(limpo).find()) {
            throw new NegocioException("O motivo não pode ter caracteres de controle.");
        }
        return limpo;
    }

    private static Pageable paginacao(ClienteFiltroDTO filtro) {
        Sort ordenacao = OrdenacaoUtil.criar(filtro.getSortBy(), Sort.by("nome", "id"));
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
