/********************************************************************************
 * Copyright (c) 2022 ZF Friedrichshafen AG
 * Copyright (c) 2022 ISTOS GmbH
 * Copyright (c) 2022 Bayerische Motoren Werke Aktiengesellschaft (BMW AG)
 * Copyright (c) 2022 BOSCH AG
 * Copyright (c) 2026 Volkswagen AG
 * Copyright (c) 2021 Contributors to the Eclipse Foundation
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
package org.eclipse.tractusx.irs.edc.client.policy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.eclipse.tractusx.irs.edc.client.testutil.TestMother.createAtomicConstraint;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.edc.policy.model.AndConstraint;
import org.eclipse.edc.policy.model.AtomicConstraint;
import org.eclipse.edc.policy.model.LiteralExpression;
import org.eclipse.edc.policy.model.OrConstraint;
import org.eclipse.tractusx.irs.edc.client.testutil.CamelCaseToSpacesDisplayNameGenerator;
import org.eclipse.tractusx.irs.edc.client.testutil.TestConstants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayNameGeneration(CamelCaseToSpacesDisplayNameGenerator.class)
class ConstraintCheckerServiceTest {

    private final ConstraintCheckerService cut = new ConstraintCheckerService();

    @Test
    void shouldAcceptSimpleAtomicConstraint() {
        final Policy acceptedPolicy = createPolicyWithAndConstraint(
                List.of(new Operand(TestConstants.PURPOSE, TestConstants.ID_3_1_TRACE)));
        final AtomicConstraint simpleAtomicConstraint = createAtomicConstraint(TestConstants.PURPOSE,
                TestConstants.ID_3_1_TRACE);

        final boolean result = cut.hasAllConstraint(acceptedPolicy, List.of(simpleAtomicConstraint));

        assertThat(result).isTrue();
    }

    @ParameterizedTest
    @CsvSource({
            "eq, EQ, true",
            "neq, NEQ, true",
            "lt, LT, true",
            "gt, GT, true",
            "in, IN, true",
            "isPartOf, IN, true",
            "lteq, LEQ, true",
            "gteq, GEQ, true",
            "isA, IS_A, true",
            "hasPart, HAS_PART, true",
            "isAllOf, IS_ALL_OF, true",
            "isNoneOf, IS_NONE_OF, true",
            "isAnyOf, IS_ANY_OF, true",
            "isOneOf, IS_ANY_OF, false",
            "eq, NEQ, false"
    })
    void shouldMapOperatorTypes(final String operatorCode, final org.eclipse.edc.policy.model.Operator edcOperator,
            final boolean expectedMatch) {
        final Operator operator = new Operator(OperatorType.fromValue(operatorCode));
        final Constraint constraint = new Constraint(TestConstants.PURPOSE, operator, TestConstants.ID_3_1_TRACE);
        final Policy acceptedPolicy = createPolicyWithConstraint(
                new Constraints(List.of(constraint), new ArrayList<>()));
        final AtomicConstraint atomicConstraint = AtomicConstraint.Builder.newInstance()
                .leftExpression(new LiteralExpression(TestConstants.PURPOSE))
                .rightExpression(new LiteralExpression(TestConstants.ID_3_1_TRACE))
                .operator(edcOperator)
                .build();

        final boolean result = cut.hasAllConstraint(acceptedPolicy, List.of(atomicConstraint));

        assertThat(result).isEqualTo(expectedMatch);
    }

    @Test
    void shouldNotAcceptWrongLeftOperandAtomicConstraint() {
        final Policy acceptedPolicy = createPolicyWithAndConstraint(
                List.of(new Operand(TestConstants.PURPOSE, TestConstants.ID_3_1_TRACE)));
        final String unknownLeftExpression = "wrongLeft";
        final AtomicConstraint simpleAtomicConstraint = createAtomicConstraint(unknownLeftExpression,
                TestConstants.ID_3_1_TRACE);

        final boolean result = cut.hasAllConstraint(acceptedPolicy, List.of(simpleAtomicConstraint));

        assertThat(result).isFalse();
    }

    @Test
    void shouldNotAcceptWrongRightOperandAtomicConstraint() {
        final Policy acceptedPolicy = createPolicyWithAndConstraint(
                List.of(new Operand(TestConstants.PURPOSE, TestConstants.ID_3_1_TRACE)));
        final String unknownRightExpression = "ID 3.1 Trace Wrong";
        final AtomicConstraint simpleAtomicConstraint = createAtomicConstraint(TestConstants.PURPOSE,
                unknownRightExpression);

        final boolean result = cut.hasAllConstraint(acceptedPolicy, List.of(simpleAtomicConstraint));

        assertThat(result).isFalse();
    }

    @Test
    void shouldAcceptAndConstraint() {
        final AndConstraint andConstraint = createAndConstraint(
                List.of(createAtomicConstraint(TestConstants.FRAMEWORK_AGREEMENT_TRACEABILITY,
                                TestConstants.STATUS_ACTIVE),
                        createAtomicConstraint(TestConstants.MEMBERSHIP, TestConstants.STATUS_ACTIVE),
                        createAtomicConstraint(TestConstants.PURPOSE, TestConstants.ID_3_1_TRACE)));

        final Policy acceptedPolicy = createPolicyWithAndConstraint(
                List.of(new Operand(TestConstants.FRAMEWORK_AGREEMENT_TRACEABILITY, TestConstants.STATUS_ACTIVE),
                        new Operand(TestConstants.MEMBERSHIP, TestConstants.STATUS_ACTIVE),
                        new Operand(TestConstants.PURPOSE, TestConstants.ID_3_1_TRACE)));

        final boolean result = cut.hasAllConstraint(acceptedPolicy, List.of(andConstraint));

        assertThat(result).isTrue();
    }

    @Nested
    @DisplayName("Tests asserting that for AND all must match in both ways (no subset match allowed)")
    class SubsetAndTests {
        @Test
        void shouldNotAcceptAndConstraintWithOneMoreElement() {

            final AndConstraint andConstraint = createAndConstraint(
                    List.of(createAtomicConstraint(TestConstants.FRAMEWORK_AGREEMENT_TRACEABILITY,
                                    TestConstants.STATUS_ACTIVE),
                            createAtomicConstraint(TestConstants.PURPOSE, TestConstants.ID_3_1_TRACE)));

            final Policy acceptedPolicy = createPolicyWithAndConstraint(
                    List.of(new Operand(TestConstants.FRAMEWORK_AGREEMENT_TRACEABILITY, TestConstants.STATUS_ACTIVE),
                            new Operand(TestConstants.MEMBERSHIP, TestConstants.STATUS_ACTIVE),
                            new Operand(TestConstants.PURPOSE, TestConstants.ID_3_1_TRACE)));

            final boolean result = cut.hasAllConstraint(acceptedPolicy, List.of(andConstraint));

            assertThat(result).isFalse();
        }

        @Test
        void shouldNotAcceptAndConstraintWithOneLessElement() {

            final AndConstraint andConstraint = createAndConstraint(
                    List.of(createAtomicConstraint(TestConstants.FRAMEWORK_AGREEMENT_TRACEABILITY,
                                    TestConstants.STATUS_ACTIVE),
                            createAtomicConstraint(TestConstants.MEMBERSHIP, TestConstants.STATUS_ACTIVE),
                            createAtomicConstraint(TestConstants.PURPOSE, TestConstants.ID_3_1_TRACE)));

            final Policy acceptedPolicy = createPolicyWithAndConstraint(
                    List.of(new Operand(TestConstants.FRAMEWORK_AGREEMENT_TRACEABILITY, TestConstants.STATUS_ACTIVE),
                            new Operand(TestConstants.PURPOSE, TestConstants.ID_3_1_TRACE)));

            final boolean result = cut.hasAllConstraint(acceptedPolicy, List.of(andConstraint));

            assertThat(result).isFalse();
        }
    }

    @Test
    void shouldRejectAndConstraintWhenOneIsDifferent() {
        final AndConstraint andConstraint = createAndConstraint(
                List.of(createAtomicConstraint(TestConstants.FRAMEWORK_AGREEMENT_TRACEABILITY,
                                TestConstants.STATUS_ACTIVE),
                        createAtomicConstraint(TestConstants.MEMBERSHIP, TestConstants.STATUS_ACTIVE),
                        createAtomicConstraint(TestConstants.PURPOSE, TestConstants.ID_3_1_TRACE)));

        final String unknownLeftExpression = "Ship";
        final Policy acceptedPolicy = createPolicyWithAndConstraint(
                List.of(new Operand(TestConstants.FRAMEWORK_AGREEMENT_TRACEABILITY, TestConstants.STATUS_ACTIVE),
                        new Operand(unknownLeftExpression, TestConstants.STATUS_ACTIVE),
                        new Operand(TestConstants.PURPOSE, TestConstants.ID_3_1_TRACE)));

        final boolean result = cut.hasAllConstraint(acceptedPolicy, List.of(andConstraint));

        assertThat(result).isFalse();
    }

    @Test
    void shouldAcceptOrConstraint() {
        final OrConstraint orConstraint = createOrConstraint(
                List.of(createAtomicConstraint(TestConstants.FRAMEWORK_AGREEMENT_TRACEABILITY,
                                TestConstants.STATUS_ACTIVE),
                        createAtomicConstraint(TestConstants.MEMBERSHIP, TestConstants.STATUS_ACTIVE)));

        final Policy acceptedPolicy = createPolicyWithOrConstraint(
                List.of(new Operand(TestConstants.FRAMEWORK_AGREEMENT_TRACEABILITY, TestConstants.STATUS_ACTIVE),
                        new Operand(TestConstants.MEMBERSHIP, TestConstants.STATUS_ACTIVE),
                        new Operand(TestConstants.PURPOSE, TestConstants.ID_3_1_TRACE)));

        final boolean result = cut.hasAllConstraint(acceptedPolicy, List.of(orConstraint));

        assertThat(result).isTrue();
    }

    @Test
    void shouldRejectOrConstraintIfAnyMatch() {
        final OrConstraint orConstraint = createOrConstraint(
                List.of(createAtomicConstraint(TestConstants.FRAMEWORK_AGREEMENT_TRACEABILITY,
                                TestConstants.STATUS_ACTIVE),
                        createAtomicConstraint(TestConstants.MEMBERSHIP, TestConstants.STATUS_ACTIVE)));

        final String unknownLeftExpression = "Ship";
        final Policy acceptedPolicy = createPolicyWithOrConstraint(
                List.of(new Operand(unknownLeftExpression, TestConstants.STATUS_ACTIVE),
                        new Operand(TestConstants.PURPOSE, TestConstants.ID_3_1_TRACE)));

        final boolean result = cut.hasAllConstraint(acceptedPolicy, List.of(orConstraint));

        assertThat(result).isFalse();
    }

    @Test
    void shouldBeNullsafeOnNoAnd() {
        final OrConstraint orConstraint = createOrConstraint(
                List.of(createAtomicConstraint(TestConstants.PURPOSE, TestConstants.ID_3_1_TRACE)));
        final AndConstraint andConstraint = createAndConstraint(
                List.of(createAtomicConstraint(TestConstants.PURPOSE, TestConstants.ID_3_1_TRACE)));

        final List<Operand> operands = List.of(new Operand(TestConstants.PURPOSE, TestConstants.ID_3_1_TRACE));
        final List<Constraint> constraints = operands.stream()
                                                     .map(operand -> new Constraint(operand.left(),
                                                             new Operator(OperatorType.EQ), operand.right()))
                                                     .toList();

        final Policy acceptedOrPolicy = createPolicyWithConstraint(new Constraints(null, constraints));
        final boolean result = cut.hasAllConstraint(acceptedOrPolicy, List.of(orConstraint, andConstraint));

        assertThat(result).isFalse();
    }

    @Test
    void shouldBeNullsafeOnNoOr() {

        final OrConstraint orConstraint = createOrConstraint(
                List.of(createAtomicConstraint(TestConstants.PURPOSE, TestConstants.ID_3_1_TRACE)));
        final AndConstraint andConstraint = createAndConstraint(
                List.of(createAtomicConstraint(TestConstants.PURPOSE, TestConstants.ID_3_1_TRACE)));

        final List<Operand> operands = List.of(new Operand(TestConstants.PURPOSE, TestConstants.ID_3_1_TRACE));
        final List<Constraint> constraints = operands.stream()
                                                     .map(operand -> new Constraint(operand.left(),
                                                             new Operator(OperatorType.EQ), operand.right()))
                                                     .toList();
        final Policy acceptedAndPolicy = createPolicyWithConstraint(new Constraints(constraints, null));

        final boolean result = cut.hasAllConstraint(acceptedAndPolicy, List.of(orConstraint, andConstraint));

        assertThat(result).isFalse();
    }

    private Policy createPolicyWithAndConstraint(List<Operand> operands) {
        final List<Constraint> and = operands.stream()
                                             .map(operand -> new Constraint(operand.left, new Operator(OperatorType.EQ),
                                                     operand.right))
                                             .toList();
        final Constraints constraints = new Constraints(and, new ArrayList<>());
        return createPolicyWithConstraint(constraints);
    }

    private Policy createPolicyWithOrConstraint(List<Operand> operands) {
        final List<Constraint> or = operands.stream()
                                            .map(operand -> new Constraint(operand.left, new Operator(OperatorType.EQ),
                                                    operand.right))
                                            .toList();
        final Constraints constraints = new Constraints(new ArrayList<>(), or);
        return createPolicyWithConstraint(constraints);
    }

    private Policy createPolicyWithConstraint(Constraints constraints) {
        final Permission permission = new Permission(PolicyType.ACCESS, constraints);
        final List<Permission> permissions = List.of(permission);
        final String policyId = "policyId";
        return org.eclipse.tractusx.irs.edc.client.policy.Policy.builder()
                                                                .policyId(policyId)
                                                                .validUntil(OffsetDateTime.now().plusYears(1))
                                                                .createdOn(OffsetDateTime.now())
                                                                .permissions(permissions)
                                                                .build();
    }

    public AndConstraint createAndConstraint(final List<org.eclipse.edc.policy.model.Constraint> constraints) {
        return AndConstraint.Builder.newInstance().constraints(constraints).build();
    }

    public OrConstraint createOrConstraint(final List<org.eclipse.edc.policy.model.Constraint> constraints) {
        return OrConstraint.Builder.newInstance().constraints(constraints).build();
    }

    private record Operand(String left, String right) {
    }

}
