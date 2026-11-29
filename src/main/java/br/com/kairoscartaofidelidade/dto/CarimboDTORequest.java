package br.com.kairoscartaofidelidade.dto;

import jakarta.validation.constraints.NotBlank;

public record CarimboDTORequest(
		
		@NotBlank(message = "Token do Qr é obrigatorio")
		String token
		
		
		
		) {

}
