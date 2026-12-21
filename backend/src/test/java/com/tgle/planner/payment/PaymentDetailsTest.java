package com.tgle.planner.payment;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class PaymentDetailsTest {

    @Test
    void shouldMaskCardNumberAndExcludeCvv() {
        PaymentDetails details = new PaymentDetails(
                "4242424242421234",
                12,
                2030,
                "987",
                "John Doe"
        );

        assertThat(details.toString())
                .isEqualTo("PaymentDetails[****1234]")
                .doesNotContain("4242", "987", "John Doe");
    }

    @Test
    void shouldHandleFormattedCardNumberWithSpaces() {
        PaymentDetails details = new PaymentDetails(
                "2424 2424 2424 4321",
                6,
                2020,
                "1000",
                "Jane Doe"
        );

        assertThat(details.toString())
                .isEqualTo("PaymentDetails[****4321]")
                .doesNotContain("2424", "1000", "Jane Doe");
    }

    @Test
    void shouldHandleFormattedCardNumberWithDashes() {
        PaymentDetails details = new PaymentDetails(
                "2424-2424-2424-4321",
                6,
                2020,
                "1000",
                "Jane Doe"
        );

        assertThat(details.toString())
                .isEqualTo("PaymentDetails[****4321]")
                .doesNotContain("2424", "1000", "Jane Doe");
    }
}
