package br.com.kairoscartaofidelidade.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ClienteCadastroDTORequest(
		
		@NotBlank(message = "Preencha o Nome!! Obrigatório")
		@Size(max = 100, message = "Nome muito grande")
		String nome,
		
		@NotBlank(message = "Preencha o CPF!! Obrigatório")
		@Pattern(regexp = "\\d{11}", message = "O CPF deve ter 11 dígitos e conter apenas número")
		String cpf,
		
		@NotBlank(message = "Preencha o Email!! Obrigatório")
		@Email(message = "Email invalido")
		@Size(max = 150, message = "Email muito longo")
		String email,
		
		@NotBlank(message = "Preencha a Senha!! Obrigatório")
		@Size(min = 6, max = 72, message = "A senha deve ter entre 6 e 72 caracteres")
		String senha
		
		
		) {

}
