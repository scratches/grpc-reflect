package org.springframework.grpc.web.reactive;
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

import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;

import org.jspecify.annotations.Nullable;

import org.springframework.core.ResolvableType;
import org.springframework.core.codec.Encoder;
import org.springframework.http.codec.protobuf.ProtobufEncoder;
import org.springframework.util.MimeType;

import com.google.protobuf.Message;

/**
 * WebFlux encoder for gRPC protocol buffer messages.
 * <p>
 * This encoder extends {@link GrpcCodecSupport} and implements {@link Encoder}
 * to provide
 * encoding capabilities for protocol buffer {@link Message} objects in Spring
 * WebFlux
 * reactive streams, converting messages to byte streams.
 *
 * @author Dave Syer
 * @since 1.1.1
 */
public class GrpcEncoder extends ProtobufEncoder {

	private GrpcCodecSupport support = new GrpcCodecSupport();

	@Override
	public boolean canEncode(ResolvableType elementType, @Nullable MimeType mimeType) {
		return Message.class.isAssignableFrom(elementType.toClass()) && support.supportsMimeType(mimeType);
	}

	@Override
	protected void writeMessage(Message message, boolean delimited, OutputStream outputStream) throws IOException {
		try {
			outputStream.write(0);
			ByteBuffer buffer = ByteBuffer.allocate(4);
			buffer.order(ByteOrder.BIG_ENDIAN);
			buffer.putInt(message.getSerializedSize());
			outputStream.write(buffer.array());
			message.writeTo(outputStream);
		} catch (IOException ex) {
			throw new IllegalStateException("Unexpected I/O error while writing to data buffer", ex);
		}
	}

	@Override
	public List<MimeType> getEncodableMimeTypes() {
		return support.getMimeTypes();
	}

}
