package com.vgnit.medical.service;

import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Service;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Service
public class CustomSuccessHandler implements AuthenticationSuccessHandler {
	@Override
	public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
			Authentication authentication) throws IOException, ServletException {
		// TODO Auto-generated method stub
		var authourities = authentication.getAuthorities();
		var roles = authourities.stream().map(r -> r.getAuthority()).findFirst();

		if (roles.orElse("").equals("ADMIN")) {
			response.sendRedirect(request.getContextPath() + "/admin/admin-page");
		} else if (roles.orElse("").equals("USER")) {
			response.sendRedirect(request.getContextPath() + "/user/user-page");
		} else {
			response.sendRedirect(request.getContextPath() + "/error");
			// response.sendRedirect(request.getContextPath() + "/user/user-page");
		}
	}
}
