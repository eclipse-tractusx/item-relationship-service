/********************************************************************************
 * Copyright (c) 2026 Volkswagen AG
 *
 * See the NOTICE file(s) distributed with this work for additional
 * information regarding copyright ownership.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Apache License, Version 2.0 which is available at
 * https://www.apache.org/licenses/LICENSE-2.0.
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations
 * under the License.
 *
 * SPDX-License-Identifier: Apache-2.0
 ********************************************************************************/
package org.eclipse.tractusx.irs.common.persistence;

import static com.github.tomakehurst.wiremock.client.WireMock.absent;
import static com.github.tomakehurst.wiremock.client.WireMock.any;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.ok;
import static com.github.tomakehurst.wiremock.client.WireMock.requestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;

import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@WireMockTest
class MinioBlobPersistenceCredentialsTest {

    private static final String BUCKET = "test-bucket";
    private static final String LOCATION = """
            <LocationConstraint xmlns="http://s3.amazonaws.com/doc/2006-03-01/">us-east-1</LocationConstraint>""";

    @BeforeEach
    void setUp() {
        stubFor(any(anyUrl()).willReturn(ok(LOCATION)));
    }

    @AfterEach
    void tearDown() {
        System.clearProperty("aws.accessKeyId");
        System.clearProperty("aws.secretAccessKey");
        System.clearProperty("aws.sessionToken");
    }

    @Test
    void shouldSignWithConfiguredKeys(final WireMockRuntimeInfo wireMock) throws BlobPersistenceException {
        new MinioBlobPersistence(wireMock.getHttpBaseUrl(), "configured-key", "configured-secret", BUCKET, 1);

        verify(requestedFor("HEAD", urlPathEqualTo("/" + BUCKET)).withHeader("Authorization",
                containing("Credential=configured-key/")).withHeader("x-amz-security-token", absent()));
    }

    @Test
    void shouldSignWithAwsDefaultCredentials(final WireMockRuntimeInfo wireMock)
            throws BlobPersistenceException {
        System.setProperty("aws.accessKeyId", "aws-key");
        System.setProperty("aws.secretAccessKey", "aws-secret");
        System.setProperty("aws.sessionToken", "aws-session-token");

        MinioBlobPersistence.withAwsDefaultCredentials(wireMock.getHttpBaseUrl(), BUCKET, 1);

        verify(requestedFor("HEAD", urlPathEqualTo("/" + BUCKET)).withHeader("Authorization",
                containing("Credential=aws-key/")).withHeader("x-amz-security-token", equalTo("aws-session-token")));
    }
}
