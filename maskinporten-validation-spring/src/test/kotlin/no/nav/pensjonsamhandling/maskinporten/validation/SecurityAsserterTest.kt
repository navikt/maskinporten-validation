package no.nav.pensjonsamhandling.maskinporten.validation

import no.nav.pensjonsamhandling.maskinporten.validation.SecurityAsserter.Companion.MISSING_ANNOTATION_MESSAGE
import no.nav.pensjonsamhandling.maskinporten.validation.interceptor.TestController
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.BeanCreationException
import org.springframework.boot.test.context.runner.ApplicationContextRunner

internal class SecurityAsserterTest {

    @Test
    fun `Aborts boot on missing interceptor`() {
        ApplicationContextRunner().withUserConfiguration(TestController::class.java).run { context ->
            assertThatThrownBy { throw context.startupFailure }
                .isInstanceOf(BeanCreationException::class.java)
                .cause()
                .isInstanceOf(IllegalStateException::class.java)
                .hasMessage(MISSING_ANNOTATION_MESSAGE)
        }
    }
}
