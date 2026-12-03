/*
 * Copyright 2024-2024 the original author or authors.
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
package org.springframework.grpc.web.reactive;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.http.codec.EncoderHttpMessageWriter;
import org.springframework.http.codec.ServerCodecConfigurer;
import org.springframework.http.codec.protobuf.ProtobufJsonEncoder;
import org.springframework.web.reactive.config.WebFluxConfigurer;

/**
 * Auto-configuration for gRPC integration with Spring WebFlux.
 * <p>
 * This configuration class implements {@link WebFluxConfigurer} to
 * automatically
 * configure the necessary components for gRPC support in Spring WebFlux
 * applications,
 * including codecs, handlers, and other integration components.
 *
 * @author Dave Syer
 * @since 1.0.0
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
public class GrpcWebfluxAutoConfiguration implements WebFluxConfigurer {

	@Override
	public void configureHttpMessageCodecs(ServerCodecConfigurer configurer) {
		// Maybe ProtobufJsonDecoder should work, but it explicitly does not allow
		// bi-directionsl streaming.
		configurer.customCodecs().register(new GrpcJsonDecoder());
		configurer.customCodecs().register(new GrpcDecoder());
		configurer.customCodecs().register(new ProtobufJsonEncoder());
		configurer.customCodecs().register(new GrpcHttpMessageWriter());
	}

	@Bean
	public GrpcExceptionHandler grpcExceptionHandler() {
		return new GrpcExceptionHandler();
	}

}
