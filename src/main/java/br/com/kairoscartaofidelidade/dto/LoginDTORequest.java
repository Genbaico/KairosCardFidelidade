package br.com.kairoscartaofidelidade.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginDTORequest(
		
		@NotBlank(message = "Preencha o Email!! Obrigatório")
		String email,
		
		@NotBlank(message = "Preencha a Senha!! Obrigatório")
		String senha
		) {

}
