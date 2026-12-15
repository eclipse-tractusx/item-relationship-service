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

import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.ListUtils;
import org.eclipse.edc.policy.model.AndConstraint;
import org.eclipse.edc.policy.model.AtomicConstraint;
import org.eclipse.edc.policy.model.Constraint;
import org.eclipse.edc.policy.model.Operator;
import org.eclipse.edc.policy.model.OrConstraint;
import org.springframework.stereotype.Service;

/**
 * Check and validate Constraint from Policy in Catalog
 * fetch from EDC providers against accepted Policies.
 */
@Slf4j
@Service
public class ConstraintCheckerService {

    // The EDC policy model has no equivalent for isOneOf.
    private static final Map<OperatorType, Operator> EDC_OPERATOR_MAPPING = Map.ofEntries(
            Map.entry(OperatorType.EQ, Operator.EQ),
            Map.entry(OperatorType.NEQ, Operator.NEQ),
            Map.entry(OperatorType.LT, Operator.LT),
            Map.entry(OperatorType.GT, Operator.GT),
            Map.entry(OperatorType.IN, Operator.IN),
            Map.entry(OperatorType.ISPARTOF, Operator.IN),
            Map.entry(OperatorType.LTEQ, Operator.LEQ),
            Map.entry(OperatorType.GTEQ, Operator.GEQ),
            Map.entry(OperatorType.ISA, Operator.IS_A),
            Map.entry(OperatorType.HASPART, Operator.HAS_PART),
            Map.entry(OperatorType.ISALLOF, Operator.IS_ALL_OF),
            Map.entry(OperatorType.ISNONEOF, Operator.IS_NONE_OF),
            Map.entry(OperatorType.ISANYOF, Operator.IS_ANY_OF));

    public boolean hasAllConstraint(final Policy acceptedPolicy, final List<Constraint> constraints) {
        final List<Constraints> acceptedConstraintsList = acceptedPolicy.getPermissions()
                                                                        .stream()
                                                                        .map(Permission::getConstraint)
                                                                        .toList();

        return constraints.stream().allMatch(constraint -> isValidOnList(constraint, acceptedConstraintsList));
    }

    private boolean isValidOnList(final Constraint constraint, final List<Constraints> acceptedConstraintsList) {
        return acceptedConstraintsList.stream()
                                      .allMatch(acceptedConstraints -> isSameAs(constraint, acceptedConstraints));
    }

    private boolean isSameAs(final Constraint constraint, final Constraints acceptedConstraints) {

        if (constraint instanceof AtomicConstraint atomicConstraint) {
            return ListUtils.emptyIfNull(acceptedConstraints.getOr()).stream().anyMatch(p -> isSameAs(atomicConstraint, p))
                    || ListUtils.emptyIfNull(acceptedConstraints.getAnd()).stream().anyMatch(p -> isSameAs(atomicConstraint, p));
        }

        if (constraint instanceof AndConstraint andConstraint) {

            // AND means the number of constraints must be the same
            if (acceptedConstraints.getAnd() != null
                    && acceptedConstraints.getAnd().size() != andConstraint.getConstraints().size()) {
                return false;
            }

            return andConstraint.getConstraints()
                                .stream()
                                .allMatch(constr -> isInList(constr,
                                        ListUtils.emptyIfNull(acceptedConstraints.getAnd())));
        }

        if (constraint instanceof OrConstraint orConstraint) {
            return orConstraint.getConstraints()
                               .stream()
                               .anyMatch(constr -> isInList(constr,
                                       ListUtils.emptyIfNull(acceptedConstraints.getOr())));
        }

        return false;
    }

    private boolean isInList(final Constraint constraint,
            final List<org.eclipse.tractusx.irs.edc.client.policy.Constraint> acceptedConstraints) {
        if (constraint instanceof AtomicConstraint atomicConstraint) {
            return acceptedConstraints.stream().anyMatch(ac -> isSameAs(atomicConstraint, ac));
        } else {
            return false;
        }
    }

    private boolean isSameAs(final AtomicConstraint atomicConstraint,
            final org.eclipse.tractusx.irs.edc.client.policy.Constraint acceptedConstraint) {
        final OperatorType operatorType = acceptedConstraint.getOperator().getOperatorType();
        final Operator expectedOperator = EDC_OPERATOR_MAPPING.get(operatorType);
        if (expectedOperator == null) {
            return false;
        }
        return AtomicConstraintValidator.builder()
                                        .atomicConstraint(atomicConstraint)
                                        .leftExpressionValue(acceptedConstraint.getLeftOperand())
                                        .rightExpressionValue(acceptedConstraint.getRightOperand())
                                        .expectedOperator(expectedOperator)
                                        .build()
                                        .isValid();
    }
}
