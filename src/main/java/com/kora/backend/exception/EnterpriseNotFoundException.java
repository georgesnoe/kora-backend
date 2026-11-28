package com.kora.backend.exception;

import org.springframework.http.HttpStatus;

public class EnterpriseNotFoundException extends ApiException {

	public EnterpriseNotFoundException(String id) {
		super(HttpStatus.NOT_FOUND, "ENTERPRISE_NOT_FOUND", "Enterprise '" + id + "' was not found");
	}

}
