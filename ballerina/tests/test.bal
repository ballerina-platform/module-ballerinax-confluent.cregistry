// Copyright (c) 2024, WSO2 LLC. (http://www.wso2.com)
//
// WSO2 LLC. licenses this file to you under the Apache License,
// Version 2.0 (the "License"); you may not use this file except
// in compliance with the License.
// You may obtain a copy of the License at
//
// http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing,
// software distributed under the License is distributed on an
// "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
// KIND, either express or implied.  See the License for the
// specific language governing permissions and limitations
// under the License.

import ballerina/test;

configurable string subject = ?;
configurable string baseUrl = ?;
configurable int identityMapCapacity = ?;
configurable map<anydata> originals = ?;
configurable map<string> headers = ?;

Client schemaRegistryClient = check new ({
    baseUrl,
    identityMapCapacity,
    originals,
    headers
});

@test:Config {}
public function testRegister() returns error? {
    string subject = "test-topic";
    string schema = string `
        {
            "namespace": "example.avro",
            "type": "record",
            "name": "Student",
            "fields": [
                {"name": "name", "type": "string"},
                {"name": "favorite_color", "type": ["string", "null"]}
            ]
        }`;

    _ = check schemaRegistryClient->register(subject, schema);
}

@test:Config {}
public function testInvalidSchemaRegister() returns error? {
    string schema = string `
        {
            "type": "record",
            "namespace": "data"
        }`;

    int|Error register = schemaRegistryClient->register(subject, schema);
    test:assertTrue(register is error<ErrorDetails>);
    if register !is int {
        test:assertEquals(register.detail().status, ());
        test:assertEquals(register.detail().errorCode, ());
    }
}

@test:Config {}
public function testGetSchemaById() returns error? {
    string schema = string `{"type":"record","name":"Student","namespace":"example.avro","fields":[{"name":"name","type":"string"},{"name":"favorite_color","type":["string","null"]}]}`;

    int registerResult = check schemaRegistryClient->register(subject, schema);
    string getSchema = check schemaRegistryClient->getSchemaById(registerResult);
    test:assertEquals(getSchema.toJson(), schema.toJson());
}

@test:Config {}
public function testGetInvalidSchemaById() returns error? {

    string schema = string `{"type":"record","name":"Student","namespace":"example.avro","fields":[{"name":"name","type":"string"},{"name":"favorite_color","type":["string","null"]}]}`;

    int registerResult = check schemaRegistryClient->register(subject, schema);
    string|error<ErrorDetails> getSchema = schemaRegistryClient->getSchemaById(registerResult * registerResult);
    test:assertTrue(getSchema is error<ErrorDetails>);
    if getSchema !is string {
        test:assertEquals(getSchema.detail().status, 404);
        test:assertEquals(getSchema.detail().errorCode, 40403);
    }
}

@test:Config {
    dataProvider: invalidInitConfigs
}
public function testInvalidClientInitiation(ConnectionConfig config, string expectedMessage) returns error? {
    Client|Error schemaRegistryClient = new (config);
    if schemaRegistryClient !is Error {
        test:assertFail("Expected an error when initializing the client");
    }
    test:assertEquals(schemaRegistryClient.message(), expectedMessage);
}

function invalidInitConfigs() returns map<[ConnectionConfig, string]> => {
    "emptyUrl": [{baseUrl: ""}, urlError("")],
    "malformedUrl": [{baseUrl: "not a url ::"}, urlError("not a url ::")],
    "unsupportedSchemeWithCredentials": [{baseUrl: "ftp://user:p@ss@localhost:8081"}, urlError("ftp://***@localhost:8081")],
    "invalidUrlInList": [{baseUrl: "http://localhost:8081, bad"}, urlError("bad")],
    "zeroCapacity": [{baseUrl, identityMapCapacity: 0}, capacityError(0)],
    "capacityAboveIntRange": [{baseUrl, identityMapCapacity: 2147483648}, capacityError(2147483648)]
};

isolated function urlError(string url) returns string =>
    string `Invalid 'baseUrl' '${url}': each URL must be an absolute http or https URL with a host`;

isolated function capacityError(int capacity) returns string =>
    string `Invalid 'identityMapCapacity' ${capacity}: must be between 1 and 2147483647`;

@test:Config {}
public function testValidClientInitiation() returns error? {
    _ = check new Client({baseUrl: "http://localhost:9090/registry, https://localhost:9091/registry"});
    _ = check new Client({baseUrl, identityMapCapacity: 1});
}
