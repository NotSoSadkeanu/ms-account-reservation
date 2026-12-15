package org.example.msaccountreservation.config.jackson;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.JsonMappingException;

import org.example.msaccountreservation.dto.UpdateClientRequest;

import java.io.IOException;

public class UpdateClientRequestDeserializer extends JsonDeserializer<UpdateClientRequest> {

    @Override
    public UpdateClientRequest deserialize(JsonParser parser, DeserializationContext context)
            throws IOException {
        JsonNode node = parser.getCodec().readTree(parser);
        if (!node.has("middleName")) {
            throw JsonMappingException.from(parser, "middleName is required");
        }
        if (node.hasNonNull("middleName") && !node.get("middleName").isTextual()) {
            throw JsonMappingException.from(parser, "middleName must be a string or null");
        }
        if (node.hasNonNull("firstName") && !node.get("firstName").isTextual()) {
            throw JsonMappingException.from(parser, "firstName must be a string");
        }
        if (node.hasNonNull("lastName") && !node.get("lastName").isTextual()) {
            throw JsonMappingException.from(parser, "lastName must be a string");
        }

        String firstName = node.hasNonNull("firstName") ? node.get("firstName").asText() : null;
        String lastName = node.hasNonNull("lastName") ? node.get("lastName").asText() : null;
        String middleName = node.get("middleName").isNull() ? null : node.get("middleName").asText();

        return new UpdateClientRequest(firstName, lastName, middleName);
    }
}
