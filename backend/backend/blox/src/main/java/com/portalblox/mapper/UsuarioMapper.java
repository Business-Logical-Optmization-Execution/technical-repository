package com.portalblox.mapper;

import com.portalblox.dto.AlterarSenhaRequestDto;
import com.portalblox.dto.UsuarioAtualizacaoRequestDto;
import com.portalblox.dto.UsuarioCriacaoRequestDto;
import com.portalblox.dto.UsuarioResponseDto;
import com.portalblox.entity.PerfilAcesso;
import com.portalblox.entity.Usuario;
import com.portalblox.service.usuario.AlteracaoUsuario;
import com.portalblox.service.usuario.NovoUsuario;
import com.portalblox.service.usuario.TrocaDeSenha;
import java.util.List;

public class UsuarioMapper {

	public static Usuario toEntity(UsuarioCriacaoRequestDto dto) {
		if (dto == null) {
			return null;
		}
		Usuario usuario = new Usuario();
		usuario.setNome(dto.getNome());
		usuario.setEmail(dto.getEmail());
		usuario.setSenha(dto.getSenha());
		return usuario;
	}

	public static Usuario toEntity(UsuarioAtualizacaoRequestDto dto) {
		if (dto == null) {
			return null;
		}
		Usuario usuario = new Usuario();
		usuario.setNome(dto.getNome());
		usuario.setEmail(dto.getEmail());
		return usuario;
	}

	public static NovoUsuario toNovoUsuario(UsuarioCriacaoRequestDto dto) {
		return new NovoUsuario(toEntity(dto), dto.getPerfilAcessoId());
	}

	public static AlteracaoUsuario toAlteracao(Integer id, UsuarioAtualizacaoRequestDto dto) {
		return new AlteracaoUsuario(id, toEntity(dto), dto.getPerfilAcessoId());
	}

	public static TrocaDeSenha toTrocaDeSenha(Integer id, AlterarSenhaRequestDto dto) {
		return new TrocaDeSenha(id, dto.getSenhaAtual(), dto.getNovaSenha());
	}

	public static UsuarioResponseDto toResponseDto(Usuario entity) {
		if (entity == null) {
			return null;
		}
		UsuarioResponseDto dto = new UsuarioResponseDto();
		dto.setId(entity.getId());
		dto.setNome(entity.getNome());
		dto.setEmail(entity.getEmail());
		dto.setAtivo(entity.getAtivo());
		dto.setPerfilAcesso(toPerfilResponseDto(entity.getPerfilAcesso()));
		return dto;
	}

	public static UsuarioResponseDto.PerfilAcessoResponseDto toPerfilResponseDto(PerfilAcesso entity) {
		UsuarioResponseDto.PerfilAcessoResponseDto dto = new UsuarioResponseDto.PerfilAcessoResponseDto();
		dto.setId(entity.getId());
		dto.setNome(entity.getNome());
		return dto;
	}

	public static List<UsuarioResponseDto> toResponseDto(List<Usuario> entities) {
		return entities.stream()
				.map(UsuarioMapper::toResponseDto)
				.toList();
	}

}
