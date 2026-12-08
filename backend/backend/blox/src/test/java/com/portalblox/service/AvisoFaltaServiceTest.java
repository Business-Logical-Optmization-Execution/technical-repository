package com.portalblox.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.portalblox.bling.BlingClient;
import com.portalblox.bling.BlingException;
import com.portalblox.bling.BlingProduto;
import com.portalblox.entity.AvisoFalta;
import com.portalblox.entity.StatusAviso;
import com.portalblox.entity.Usuario;
import com.portalblox.exception.ProdutoInativoException;
import com.portalblox.exception.ProdutoNaoEncontradoException;
import com.portalblox.exception.UsuarioInativoException;
import com.portalblox.exception.UsuarioNaoEncontradoException;
import com.portalblox.exception.ValidacaoException;
import com.portalblox.repository.AvisoFaltaRepository;
import com.portalblox.repository.UsuarioRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class AvisoFaltaServiceTest {

	private static final long FITA = 6423817761L;

	private static final long ARRUELA = 6423817757L;

	private static final int VALDIR = 4;

	@Mock
	private AvisoFaltaRepository avisoFaltaRepository;

	@Mock
	private UsuarioRepository usuarioRepository;

	@Mock
	private BlingClient blingClient;

	@InjectMocks
	private AvisoFaltaService avisoFaltaService;

	private Usuario valdir;

	@BeforeEach
	void prepararUsuario() {
		valdir = usuario(VALDIR, "Valdir", true);
	}

	// ---- R1: validacao no Bling

	@Test
	void produtoInexistenteResponde404ENadaEGravado() {
		given(usuarioRepository.findById(VALDIR)).willReturn(Optional.of(valdir));
		given(blingClient.buscarProduto(1L))
				.willThrow(new BlingException(BlingException.Tipo.NAO_ENCONTRADO, "Produto não encontrado"));

		assertThrows(ProdutoNaoEncontradoException.class,
				() -> avisoFaltaService.registrar(1L, VALDIR, null, null));

		nadaGravado();
	}

	@Test
	void respostaVaziaDoBlingTambemEProdutoInexistente() {
		given(usuarioRepository.findById(VALDIR)).willReturn(Optional.of(valdir));
		given(blingClient.buscarProduto(1L)).willReturn(null);

		assertThrows(ProdutoNaoEncontradoException.class,
				() -> avisoFaltaService.registrar(1L, VALDIR, null, null));

		nadaGravado();
	}

	@Test
	void produtoInativoResponde422ENadaEGravado() {
		given(usuarioRepository.findById(VALDIR)).willReturn(Optional.of(valdir));
		given(blingClient.buscarProduto(ARRUELA)).willReturn(produto(ARRUELA, "000203", "Arruela Lisa 1/4", "I"));

		ProdutoInativoException erro = assertThrows(ProdutoInativoException.class,
				() -> avisoFaltaService.registrar(ARRUELA, VALDIR, null, null));

		assertEquals("Produto inativo não aceita aviso de falta.", erro.getMessage());
		nadaGravado();
	}

	@Test
	void blingForaDoArPropagaOErroENadaEGravado() {
		given(usuarioRepository.findById(VALDIR)).willReturn(Optional.of(valdir));
		given(blingClient.buscarProduto(FITA))
				.willThrow(new BlingException(BlingException.Tipo.INDISPONIVEL, "Bling fora do ar"));

		BlingException erro = assertThrows(BlingException.class,
				() -> avisoFaltaService.registrar(FITA, VALDIR, null, null));

		assertEquals(BlingException.Tipo.INDISPONIVEL, erro.getTipo());
		nadaGravado();
	}

	// ---- R2: copia

	@Test
	void primeiroAvisoGravaACopiaDoCodigoEDoNome() {
		fitaAtiva();
		given(avisoFaltaRepository.somarAoAberto(FITA)).willReturn(0);
		given(avisoFaltaRepository.saveAndFlush(any())).willAnswer(chamada -> chamada.getArgument(0));

		AvisoFalta aviso = avisoFaltaService.registrar(FITA, VALDIR, "acabou na prateleira", null);

		ArgumentCaptor<AvisoFalta> gravado = ArgumentCaptor.forClass(AvisoFalta.class);
		verify(avisoFaltaRepository).saveAndFlush(gravado.capture());
		assertSame(aviso, gravado.getValue());
		assertEquals(FITA, aviso.getProdutoId());
		assertEquals("000401", aviso.getProdutoSku());
		assertEquals("Fita Métrica 5 m", aviso.getProdutoNome());
		assertEquals(StatusAviso.ABERTO, aviso.getStatus());
		assertEquals(1, aviso.getQuantidadeAvisos());
		assertFalse(aviso.foiSomado());
		assertSame(valdir, aviso.getUsuario());
		assertEquals("acabou na prateleira", aviso.getObservacao());
	}

	@Test
	void umUnicoPedidoAoBlingSemLerSaldo() {
		fitaAtiva();
		given(avisoFaltaRepository.somarAoAberto(FITA)).willReturn(0);
		given(avisoFaltaRepository.saveAndFlush(any())).willAnswer(chamada -> chamada.getArgument(0));

		avisoFaltaService.registrar(FITA, VALDIR, null, null);

		verify(blingClient).buscarProduto(FITA);
		verifyNoMoreInteractions(blingClient);
	}

	@Test
	void observacaoEmBrancoViraNula() {
		fitaAtiva();
		given(avisoFaltaRepository.somarAoAberto(FITA)).willReturn(0);
		given(avisoFaltaRepository.saveAndFlush(any())).willAnswer(chamada -> chamada.getArgument(0));

		assertNull(avisoFaltaService.registrar(FITA, VALDIR, "   ", null).getObservacao());
	}

	// ---- R4: soma

	@Test
	void segundoAvisoAbertoSomaEMarcaSomado() {
		fitaAtiva();
		AvisoFalta aberto = avisoAberto();
		aberto.somarAviso();
		given(avisoFaltaRepository.somarAoAberto(FITA)).willReturn(1);
		given(avisoFaltaRepository.findByProdutoIdAndStatus(FITA, StatusAviso.ABERTO))
				.willReturn(Optional.of(aberto));

		AvisoFalta aviso = avisoFaltaService.registrar(FITA, 3, null, null);

		assertSame(aberto, aviso);
		assertTrue(aviso.foiSomado());
		assertEquals(2, aviso.getQuantidadeAvisos());
		verify(avisoFaltaRepository, never()).saveAndFlush(any());
	}

	@Test
	void insercaoQuePerdeADisputaViraSomaEmVezDeErro() {
		fitaAtiva();
		AvisoFalta aberto = avisoAberto();
		aberto.somarAviso();
		given(avisoFaltaRepository.somarAoAberto(FITA)).willReturn(0, 1);
		given(avisoFaltaRepository.saveAndFlush(any())).willThrow(new DataIntegrityViolationException("uk"));
		given(avisoFaltaRepository.findByProdutoIdAndStatus(FITA, StatusAviso.ABERTO))
				.willReturn(Optional.of(aberto));

		AvisoFalta aviso = avisoFaltaService.registrar(FITA, 3, null, null);

		assertSame(aberto, aviso);
		assertTrue(aviso.foiSomado());
		verify(avisoFaltaRepository, times(1)).saveAndFlush(any());
		verify(avisoFaltaRepository, times(2)).somarAoAberto(FITA);
	}

	@Test
	void avisoResolvidoEntreASomaEAReleituraAbreUmNovo() {
		fitaAtiva();
		given(avisoFaltaRepository.somarAoAberto(FITA)).willReturn(1);
		given(avisoFaltaRepository.findByProdutoIdAndStatus(FITA, StatusAviso.ABERTO)).willReturn(Optional.empty());
		given(avisoFaltaRepository.saveAndFlush(any())).willAnswer(chamada -> chamada.getArgument(0));

		AvisoFalta aviso = avisoFaltaService.registrar(FITA, VALDIR, null, null);

		assertFalse(aviso.foiSomado());
		assertEquals(StatusAviso.ABERTO, aviso.getStatus());
	}

	@Test
	void disputaQuePersisteNaoGiraParaSempre() {
		fitaAtiva();
		given(avisoFaltaRepository.somarAoAberto(FITA)).willReturn(0);
		given(avisoFaltaRepository.saveAndFlush(any())).willThrow(new DataIntegrityViolationException("uk"));

		assertThrows(DataIntegrityViolationException.class,
				() -> avisoFaltaService.registrar(FITA, VALDIR, null, null));

		verify(avisoFaltaRepository, times(2)).saveAndFlush(any());
	}

	// ---- R6: autor

	@Test
	void cabecalhoDivergenteResponde400AntesDeQualquerConsulta() {
		ValidacaoException erro = assertThrows(ValidacaoException.class,
				() -> avisoFaltaService.registrar(FITA, 3, null, "4"));

		assertEquals("Informe o mesmo usuário do cabeçalho X-Usuario-Id.", erro.getErros().get("usuarioId"));
		verifyNoInteractions(usuarioRepository, blingClient, avisoFaltaRepository);
	}

	@Test
	void cabecalhoNaoNumericoResponde400() {
		ValidacaoException erro = assertThrows(ValidacaoException.class,
				() -> avisoFaltaService.registrar(FITA, 3, null, "abc"));

		assertEquals("Use um identificador numérico no cabeçalho X-Usuario-Id.", erro.getErros().get("usuarioId"));
		verifyNoInteractions(usuarioRepository, blingClient, avisoFaltaRepository);
	}

	@Test
	void cabecalhoIgualAoCorpoRegistra() {
		fitaAtiva();
		given(avisoFaltaRepository.somarAoAberto(FITA)).willReturn(0);
		given(avisoFaltaRepository.saveAndFlush(any())).willAnswer(chamada -> chamada.getArgument(0));

		assertEquals(StatusAviso.ABERTO, avisoFaltaService.registrar(FITA, VALDIR, null, "4").getStatus());
	}

	@Test
	void semCabecalhoValeOUsuarioDoCorpo() {
		fitaAtiva();
		given(avisoFaltaRepository.somarAoAberto(FITA)).willReturn(0);
		given(avisoFaltaRepository.saveAndFlush(any())).willAnswer(chamada -> chamada.getArgument(0));

		assertSame(valdir, avisoFaltaService.registrar(FITA, VALDIR, null, "  ").getUsuario());
	}

	@Test
	void usuarioInexistenteResponde404SemConsultarOBling() {
		given(usuarioRepository.findById(99)).willReturn(Optional.empty());

		assertThrows(UsuarioNaoEncontradoException.class,
				() -> avisoFaltaService.registrar(FITA, 99, null, null));

		verifyNoInteractions(blingClient, avisoFaltaRepository);
	}

	@Test
	void usuarioInativoResponde422SemConsultarOBling() {
		given(usuarioRepository.findById(VALDIR)).willReturn(Optional.of(usuario(VALDIR, "Valdir", false)));

		assertThrows(UsuarioInativoException.class,
				() -> avisoFaltaService.registrar(FITA, VALDIR, null, null));

		verifyNoInteractions(blingClient, avisoFaltaRepository);
	}

	// ---- apoio

	private void fitaAtiva() {
		given(usuarioRepository.findById(anyInt())).willAnswer(chamada -> {
			Integer id = chamada.getArgument(0);
			return Optional.of(id == VALDIR ? valdir : usuario(id, "Ronaldo", true));
		});
		given(blingClient.buscarProduto(FITA)).willReturn(produto(FITA, "000401", "Fita Métrica 5 m", "A"));
	}

	private void nadaGravado() {
		verify(avisoFaltaRepository, never()).somarAoAberto(any());
		verify(avisoFaltaRepository, never()).saveAndFlush(any());
		verify(avisoFaltaRepository, never()).save(any());
	}

	private AvisoFalta avisoAberto() {
		return new AvisoFalta(FITA, "000401", "Fita Métrica 5 m", valdir, "acabou na prateleira");
	}

	private static BlingProduto produto(long id, String codigo, String nome, String situacao) {
		return new BlingProduto(id, codigo, nome, null, situacao, null, null, null, "UN", null);
	}

	private static Usuario usuario(int id, String nome, boolean ativo) {
		Usuario usuario = new Usuario();
		usuario.setId(id);
		usuario.setNome(nome);
		usuario.setAtivo(ativo);
		return usuario;
	}

}
