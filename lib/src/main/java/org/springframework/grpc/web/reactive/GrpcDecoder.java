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

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;
import org.springframework.core.ResolvableType;
import org.springframework.core.codec.Decoder;
import org.springframework.core.codec.DecodingException;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.codec.protobuf.ProtobufDecoder;
import org.springframework.util.MimeType;

import com.google.protobuf.ExtensionRegistry;
import com.google.protobuf.Message;

/**
 * WebFlux decoder for gRPC protocol buffer messages.
 * <p>
 * This decoder extends {@link GrpcCodecSupport} and implements {@link Decoder}
 * to provide
 * decoding capabilities for gRPC messages in Spring WebFlux reactive streams,
 * converting
 * byte streams to protocol buffer {@link Message} objects.
 *
 * @author Dave Syer
 * @since 1.1.1
 */
public class GrpcDecoder extends ProtobufDecoder {

	private GrpcCodecSupport support = new GrpcCodecSupport();

	/**
	 * Construct a new {@code ProtobufDecoder}.
	 */
	public GrpcDecoder() {
		this(ExtensionRegistry.newInstance());
	}

	/**
	 * Construct a new {@code ProtobufDecoder} with an initializer that allows the
	 * registration of message extensions.
	 * 
	 * @param extensionRegistry a message extension registry
	 */
	public GrpcDecoder(ExtensionRegistry extensionRegistry) {
		super(extensionRegistry);
	}

	@Override
	public boolean canDecode(ResolvableType elementType, @Nullable MimeType mimeType) {
		return Message.class.isAssignableFrom(elementType.toClass()) && support.supportsMimeType(mimeType);
	}

	@Override
	public List<MimeType> getDecodableMimeTypes() {
		return support.getMimeTypes();
	}

	@Override
	protected MessageSizeReader initMessageSizeReader() {
		return new GrpcMessageSizeReader();
	}

	@Override
	public Message decode(DataBuffer dataBuffer, ResolvableType targetType, @Nullable MimeType mimeType,
			@Nullable Map<String, Object> hints) throws DecodingException {
		initMessageSizeReader().readMessageSize(dataBuffer);
		return super.decode(dataBuffer, targetType, mimeType, hints);
	}

	static class GrpcMessageSizeReader implements MessageSizeReader {

		@Override
		public @Nullable Integer readMessageSize(DataBuffer input) {
			if (input.readableByteCount() < 5) {
				return 0;
			}
			byte[] header = new byte[5];
			input.read(header);
			ByteBuffer byteBuffer = ByteBuffer.wrap(header);
			byteBuffer.order(ByteOrder.BIG_ENDIAN);
			byteBuffer.get(); // Skip the first byte (gRPC header)
			return byteBuffer.getInt(); // Read the message size (4 bytes)
		}
	}

}
