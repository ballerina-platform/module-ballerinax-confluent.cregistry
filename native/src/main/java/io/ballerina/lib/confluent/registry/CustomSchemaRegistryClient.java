/*
 * Copyright (c) 2024, WSO2 LLC. (http://www.wso2.com)
 *
 * WSO2 LLC. licenses this file to you under the Apache License,
 * Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied. See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */

package io.ballerina.lib.confluent.registry;

import io.ballerina.runtime.api.utils.StringUtils;
import io.ballerina.runtime.api.values.BMap;
import io.ballerina.runtime.api.values.BObject;
import io.ballerina.runtime.api.values.BString;
import io.confluent.kafka.schemaregistry.ParsedSchema;
import io.confluent.kafka.schemaregistry.client.CachedSchemaRegistryClient;
import io.confluent.kafka.schemaregistry.client.SchemaRegistryClient;
import io.confluent.kafka.schemaregistry.client.rest.exceptions.RestClientException;
import org.apache.avro.Schema;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static io.ballerina.lib.confluent.registry.ModuleUtils.NATIVE_CLIENT;
import static io.ballerina.lib.confluent.registry.Utils.CLIENT_INIT_ERROR;
import static io.ballerina.lib.confluent.registry.Utils.CLIENT_INVOCATION_ERROR;

public final class CustomSchemaRegistryClient {

    public static final String AVRO = "AVRO";

    private CustomSchemaRegistryClient() {}

    public static Object generateSchemaRegistryClient(BObject registryClient, BMap<BString, Object> config) {
        BString baseUrl = (BString) config.get(ModuleUtils.BASE_URL);
        String invalidUrl = findInvalidUrl(baseUrl.getValue());
        if (invalidUrl != null) {
            return Utils.createError(String.format("Invalid 'baseUrl' '%s': each URL must be an absolute " +
                    "http or https URL with a host", redactUserInfo(invalidUrl)));
        }
        long identityMapCapacity = config.getIntValue(ModuleUtils.IDENTITY_MAP_CAPACITY);
        BMap<BString, Object> originals = (BMap<BString, Object>) config.getMapValue(ModuleUtils.ORIGINALS);
        BMap<BString, Object> httpHeaders = (BMap<BString, Object>) config.getMapValue(ModuleUtils.HEADERS);
        Map<String, String> configurations = new HashMap<>();
        if (originals != null) {
            for (BString key: originals.getKeys()) {
                configurations.put(key.getValue().replaceAll("^\"|\"$", ""),
                                   originals.get(key).toString());
            }
        }
        Map<String, String> headers = new HashMap<>();
        if (httpHeaders != null) {
            for (BString header : httpHeaders.getKeys()) {
                headers.put(header.getValue(), httpHeaders.get(header).toString());
            }
        }
        try {
            SchemaRegistryClient registry = new CachedSchemaRegistryClient(baseUrl.getValue(),
                    (int) identityMapCapacity, configurations, headers);
            registryClient.addNativeData(NATIVE_CLIENT, registry);
        } catch (RuntimeException e) {
            return Utils.createError(CLIENT_INIT_ERROR, e);
        }
        return null;
    }

    private static String redactUserInfo(String url) {
        int at = url.lastIndexOf('@');
        if (at < 0) {
            return url;
        }
        int schemeEnd = url.indexOf("://");
        int start = schemeEnd >= 0 && schemeEnd < at ? schemeEnd + 3 : 0;
        return url.substring(0, start) + "***" + url.substring(at);
    }

    private static String findInvalidUrl(String baseUrl) {
        for (String url : baseUrl.split(",", -1)) {
            String trimmed = url.trim();
            try {
                URI uri = new URI(trimmed);
                String scheme = uri.getScheme();
                if (scheme == null || uri.getHost() == null
                        || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) {
                    return trimmed;
                }
            } catch (URISyntaxException e) {
                return trimmed;
            }
        }
        return null;
    }

    public static Object register(BObject registryClient, BString subject, BString schema) {
        SchemaRegistryClient schemaRegistryClient = (SchemaRegistryClient) registryClient.getNativeData(NATIVE_CLIENT);
        try {
            Schema.Parser parser = new Schema.Parser();
            Schema avroSchema = parser.parse(schema.getValue());
            ParsedSchema parsedSchema = getParsedSchema(schemaRegistryClient, avroSchema);
            return schemaRegistryClient.register(subject.getValue(), parsedSchema);
        } catch (Exception e) {
            return Utils.createError(CLIENT_INVOCATION_ERROR, e);
        }
    }

    public static Object getSchemaById(BObject registryClient, int i) {
        SchemaRegistryClient schemaRegistryClient = (SchemaRegistryClient) registryClient.getNativeData(NATIVE_CLIENT);
        try {
            return StringUtils.fromString(schemaRegistryClient.getSchemaById(i).canonicalString());
        } catch (IOException | RestClientException e) {
            return Utils.createError(CLIENT_INVOCATION_ERROR, e);
        }
    }

    private static ParsedSchema getParsedSchema(SchemaRegistryClient schemaRegistryClient,
                                                          Schema avroSchema) {
        Optional<ParsedSchema> parsedSchema = schemaRegistryClient.parseSchema(AVRO,
                avroSchema.toString(), null);
        if (parsedSchema.isEmpty()) {
            throw Utils.createError(CLIENT_INVOCATION_ERROR, new Throwable("Error occurred while parsing the schema"));
        }
        return parsedSchema.get();
    }
}
