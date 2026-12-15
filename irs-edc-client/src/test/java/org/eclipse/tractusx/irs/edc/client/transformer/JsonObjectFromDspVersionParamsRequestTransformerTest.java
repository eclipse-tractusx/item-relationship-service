/********************************************************************************
 * Copyright (c) 2026 Contributors to the Eclipse Foundation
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
package org.eclipse.tractusx.irs.edc.client.transformer;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.json.JsonObject;
import org.eclipse.tractusx.irs.edc.client.model.DSPVersionParamsRequest;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link JsonObjectFromDspVersionParamsRequestTransformer}.
 */
class JsonObjectFromDspVersionParamsRequestTransformerTest {

    @Test
    void shouldTransformRequestToExpectedJsonLd() {
        // Arrange
        final String bpnl = "BPNL00000003AXS1";
        final String edcUrl = "https://provider.example.com/api/v1/dsp";
        final DSPVersionParamsRequest dto = new DSPVersionParamsRequest(edcUrl, bpnl);

        // Act
        final JsonObject result = JsonObjectFromDspVersionParamsRequestTransformer.transform(dto);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getJsonObject("@context")).isNotNull();
        assertThat(result.getJsonObject("@context").getString("tx"))
                .isEqualTo("https://w3id.org/tractusx/v0.0.1/ns/");
        assertThat(result.getJsonObject("@context").getString("edc"))
                .isEqualTo("https://w3id.org/edc/v0.0.1/ns/");

        assertThat(result.getString("tx:bpnl")).isEqualTo(bpnl);
        assertThat(result.getString("edc:counterPartyAddress")).isEqualTo(edcUrl);
    }
}
