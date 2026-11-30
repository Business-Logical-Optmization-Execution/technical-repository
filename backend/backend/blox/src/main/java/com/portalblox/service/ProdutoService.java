package com.portalblox.service;

import com.portalblox.dto.ProdutoAtualizacaoRequestDto;
import com.portalblox.dto.ProdutoQuantidadeRequestDto;
import com.portalblox.dto.ProdutoRequestDto;
import com.portalblox.dto.ProdutoResponseDto;
import com.portalblox.exception.FuncionalidadePendenteException;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Na V1 o produto vive no Bling. Enquanto B4 e B5 nao refazem estas operacoes
 * sobre o Bling, todas respondem 501.
 */
@Service
public class ProdutoService {

	public List<ProdutoResponseDto> listar(boolean incluirInativos) {
		// Refeito em B4
		throw new FuncionalidadePendenteException("B4");
	}

	public ProdutoResponseDto buscarPorId(Long id) {
		// Refeito em B4
		throw new FuncionalidadePendenteException("B4");
	}

	public ProdutoResponseDto cadastrar(ProdutoRequestDto dto) {
		// Refeito em B5
		throw new FuncionalidadePendenteException("B5");
	}

	public ProdutoResponseDto atualizar(Long id, ProdutoAtualizacaoRequestDto dto) {
		// Refeito em B5
		throw new FuncionalidadePendenteException("B5");
	}

	public ProdutoResponseDto ajustarQuantidade(Long id, ProdutoQuantidadeRequestDto dto) {
		// Refeito em B5 (a rota PATCH /produtos/{id}/quantidade sai no B5)
		throw new FuncionalidadePendenteException("B5");
	}

	public void inativar(Long id) {
		// Refeito em B5 (a rota DELETE /produtos/{id} sai no B5; a inativacao passa a ser POST /produtos/{id}/inativar)
		throw new FuncionalidadePendenteException("B5");
	}

}
