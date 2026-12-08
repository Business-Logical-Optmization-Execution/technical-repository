package com.portalblox.service.movimentacao;

import com.portalblox.entity.MotivoMovimentacao;
import com.portalblox.entity.TipoMovimentacao;
import com.portalblox.exception.ValidacaoException;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Valida um pedido de movimentacao campo a campo (A.6) e reune todos os erros
 * numa unica resposta 400. Nao consulta nem grava nada.
 */
@Component
public class ValidadorMovimentacao {

	private static final Set<TipoMovimentacao> TIPOS_ACEITOS =
			EnumSet.of(TipoMovimentacao.ENTRADA, TipoMovimentacao.SAIDA, TipoMovimentacao.AJUSTE);

	public PedidoValidado validar(PedidoMovimentacao pedido) {
		Verificacao verificacao = new Verificacao(pedido);
		verificacao.verificarTudo();
		return verificacao.resultado();
	}

	private static TipoMovimentacao converterTipo(String texto) {
		try {
			TipoMovimentacao tipo = TipoMovimentacao.valueOf(texto.toUpperCase(Locale.ROOT));
			return TIPOS_ACEITOS.contains(tipo) ? tipo : null;
		} catch (IllegalArgumentException excecao) {
			return null;
		}
	}

	private static MotivoMovimentacao converterMotivo(String texto) {
		try {
			return MotivoMovimentacao.valueOf(texto.toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException excecao) {
			return null;
		}
	}

	private static Integer converterIdentificador(String texto) {
		if (!texto.matches("\\d+")) {
			return null;
		}
		try {
			int numero = Integer.parseInt(texto);
			return numero > 0 ? numero : null;
		} catch (NumberFormatException excecao) {
			return null;
		}
	}

	private static String textoOuNulo(String valor) {
		if (valor == null) {
			return null;
		}
		String normalizado = valor.trim();
		return normalizado.isEmpty() ? null : normalizado;
	}

	/**
	 * Estado de uma validacao: cada regra le o pedido e registra o que encontrou,
	 * sem passar argumentos entre si.
	 */
	private static final class Verificacao {

		private final PedidoMovimentacao pedido;

		private final Map<String, String> erros = new LinkedHashMap<>();

		private TipoMovimentacao tipo;

		private MotivoMovimentacao motivo;

		Verificacao(PedidoMovimentacao pedido) {
			this.pedido = pedido;
		}

		void verificarTudo() {
			verificarProduto();
			verificarUsuario();
			verificarCabecalho();
			verificarTipo();
			verificarQuantidade();
			verificarMotivo();
			verificarObservacao();
			verificarDocumento();
			if (!erros.isEmpty()) {
				throw new ValidacaoException("Confira os campos destacados.", erros);
			}
		}

		PedidoValidado resultado() {
			return new PedidoValidado(pedido.produtoId(), pedido.usuarioId(), tipo, pedido.quantidade(),
					motivo, textoOuNulo(pedido.observacao()), pedido.documento());
		}

		private void verificarProduto() {
			if (pedido.produtoId() == null) {
				adicionar("produtoId", "Informe o produto.");
			}
		}

		private void verificarUsuario() {
			if (pedido.usuarioId() == null) {
				adicionar("usuarioId", "Informe o usuário.");
			}
		}

		private void verificarCabecalho() {
			String cabecalho = textoOuNulo(pedido.usuarioCabecalho());
			if (cabecalho == null) {
				return;
			}
			Integer usuarioCabecalho = converterIdentificador(cabecalho);
			if (usuarioCabecalho == null) {
				adicionar("usuarioId", "Use um identificador numérico no cabeçalho X-Usuario-Id.");
				return;
			}
			if (pedido.usuarioId() != null && !usuarioCabecalho.equals(pedido.usuarioId())) {
				adicionar("usuarioId", "Informe o mesmo usuário do cabeçalho X-Usuario-Id.");
			}
		}

		private void verificarTipo() {
			String texto = textoOuNulo(pedido.tipo());
			if (texto == null) {
				adicionar("tipo", "Informe o tipo da movimentação.");
				return;
			}
			tipo = converterTipo(texto);
			if (tipo == null) {
				adicionar("tipo", "Use ENTRADA, SAIDA ou AJUSTE.");
			}
		}

		private void verificarQuantidade() {
			Integer quantidade = pedido.quantidade();
			if (quantidade == null) {
				adicionar("quantidade", "Informe a quantidade.");
				return;
			}
			if (tipo == TipoMovimentacao.AJUSTE && quantidade < 0) {
				adicionar("quantidade", "Use um inteiro igual ou maior que zero.");
			}
			else if (ehEntradaOuSaida() && quantidade <= 0) {
				adicionar("quantidade", "Use um inteiro maior que zero.");
			}
		}

		private void verificarMotivo() {
			String texto = textoOuNulo(pedido.motivo());
			if (texto == null && tipo == TipoMovimentacao.SAIDA) {
				adicionar("motivo", "Escolha o motivo da saída.");
			}
			if (texto == null) {
				return;
			}
			motivo = converterMotivo(texto);
			if (motivo == null) {
				adicionar("motivo", "Escolha um motivo válido.");
			}
		}

		private void verificarObservacao() {
			String bruta = pedido.observacao();
			if (bruta != null && bruta.length() > 255) {
				adicionar("observacao", "A observação deve ter no máximo 255 caracteres.");
			}
			String observacao = textoOuNulo(bruta);
			if (motivo == MotivoMovimentacao.OUTRO && observacao == null) {
				adicionar("observacao", "Descreva o motivo na observação.");
			}
			if (tipo == TipoMovimentacao.AJUSTE && (observacao == null || observacao.length() < 10)) {
				adicionar("observacao", "Escreva uma justificativa com pelo menos 10 caracteres.");
			}
		}

		private void verificarDocumento() {
			if (pedido.documento() != null && pedido.documento().length() > 120) {
				adicionar("documento", "O documento deve ter no máximo 120 caracteres.");
			}
		}

		private boolean ehEntradaOuSaida() {
			return tipo == TipoMovimentacao.ENTRADA || tipo == TipoMovimentacao.SAIDA;
		}

		private void adicionar(String campo, String mensagem) {
			erros.putIfAbsent(campo, mensagem);
		}

	}

}
