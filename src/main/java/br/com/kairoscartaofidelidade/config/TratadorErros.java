package br.com.kairoscartaofidelidade.config;

import java.util.Map;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class TratadorErros {
	
	@ExceptionHandler(OptimisticLockingFailureException.class)
	public ResponseEntity<Map<String, Object>> conflitoSimultaneo(){
		return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
				"status", 409,
				"message", "Esta operação acabou de ser feita, atualize a pagina e tente novamente"
				));
	}
}
