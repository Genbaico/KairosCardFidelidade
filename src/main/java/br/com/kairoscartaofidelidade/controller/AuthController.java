
package br.com.kairoscartaofidelidade.controller;
 
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
 
import br.com.kairoscartaofidelidade.dto.LoginDTORequest;
import br.com.kairoscartaofidelidade.dto.LoginDTOResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
	
	private final AuthenticationManager authenticationManager;
	private final SecurityContextRepository securityContextRepository;
	public AuthController(AuthenticationManager authenticationManager,
			              SecurityContextRepository securityContextRepository) {
		this.authenticationManager = authenticationManager;
		this.securityContextRepository = securityContextRepository;
	}
	
	@PostMapping("/login")
	public LoginDTOResponse login(@Valid @RequestBody LoginDTORequest req,
			                      HttpServletRequest request,
			                      HttpServletResponse response) {
		Authentication auth;
		try {
			auth = authenticationManager.authenticate(UsernamePasswordAuthenticationToken
					.unauthenticated(req.email().trim().toLowerCase(), req.senha()));
		} catch (AuthenticationException e) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email ou senha invalidos");
		}
		
		HttpSession antiga = request.getSession(false);
		if (antiga != null) {
			antiga.invalidate();
		}
		
		SecurityContext contexto = SecurityContextHolder.createEmptyContext();
		contexto.setAuthentication(auth);
		SecurityContextHolder.setContext(contexto);
		securityContextRepository.saveContext(contexto, request, response);
		
		String perfil = auth.getAuthorities().stream()
				.map(GrantedAuthority::getAuthority).findFirst().orElse("").replace("ROLE_","");
		
		return new LoginDTOResponse(auth.getName(), perfil);
	}
	
}
