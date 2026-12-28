/*
 * Copyright 2002-2021 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.springframework.web.server.handler;

import java.lang.reflect.Field;
import java.time.Duration;

import org.apache.commons.logging.Log;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.testfixture.server.handler.AbstractResponseStatusExceptionHandlerTests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * Unit tests for {@link ResponseStatusExceptionHandler}.
 *
 * @author Rossen Stoyanchev
 * @author Juergen Hoeller
 */
public class ResponseStatusExceptionHandlerTests extends AbstractResponseStatusExceptionHandlerTests {

	// all other tests in super class

	@Test
	public void warnLogMessageNeutralizesNewlinesAndOmitsStackTrace() throws Exception {
		Log warnLogger = mock(Log.class);
		given(warnLogger.isWarnEnabled()).willReturn(true);
		Field field = ResponseStatusExceptionHandler.class.getDeclaredField("warnLogger");
		field.setAccessible(true);
		field.set(this.handler, warnLogger);

		Throwable ex = new ResponseStatusException(HttpStatus.BAD_REQUEST,
				"Bad\r\n2021-10-01 INFO forged log entry\n\u001Bvalue");
		this.handler.handle(this.exchange, ex).block(Duration.ofSeconds(5));
		assertThat(this.exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

		ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
		verify(warnLogger).warn(captor.capture());
		verify(warnLogger, never()).warn(any(), any(Throwable.class));

		String message = captor.getValue().toString();
		assertThat(message).doesNotContain("\n", "\r");
		assertThat(message).contains("Resolved [ResponseStatusException: \"" +
				"400 BAD_REQUEST \"Bad<EOL><EOL>2021-10-01 INFO forged log entry<EOL>?value\"\"] for HTTP GET /");
	}

}
